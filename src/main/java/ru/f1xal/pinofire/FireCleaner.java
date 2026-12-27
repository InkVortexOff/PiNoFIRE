package ru.f1xal.pinofire;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class FireCleaner {

    public enum Mode { AUTO, CLEAR_FIRE, CLEAR_ALL }

    public static final class Result {
        public int removed;
        public int skippedNetherrack;
        public int skippedOther;
        public int worldsProcessed;
    }

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final AtomicBoolean busy = new AtomicBoolean(false);

    public FireCleaner(JavaPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    public boolean isBusy() { return busy.get(); }

    public void clearAsync(Mode mode, World onlyWorld, Consumer<Result> onComplete) {
        if (!busy.compareAndSet(false, true)) {
            throw new IllegalStateException("Очистка уже выполняется");
        }

        
        SnapshotBundle bundle = takeSnapshots(mode, onlyWorld);

        
        CompletableFuture
                .supplyAsync(() -> scanAsync(mode, bundle))
                .whenComplete((locations, ex) -> {
                    if (ex != null) {
                        plugin.getLogger().severe("Ошибка сканирования огня: " + ex.getMessage());
                        busy.set(false);
                        if (onComplete != null) Bukkit.getScheduler().runTask(plugin,
                                () -> onComplete.accept(new Result()));
                        return;
                    }

                    
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        Result result = new Result();
                        result.skippedNetherrack = locations.skippedNetherrack;
                        result.skippedOther      = locations.skippedOther;
                        result.worldsProcessed   = bundle.worldsProcessed;

                        for (Location loc : locations.toRemove) {
                            Block b = loc.getBlock();
                            Material t = b.getType();
                            if (t == Material.FIRE || t == Material.SOUL_FIRE) {
                                b.setType(Material.AIR, false);
                                result.removed++;
                            }
                        }

                        busy.set(false);
                        if (onComplete != null) onComplete.accept(result);
                    });
                });
    }

    

    private static final class WorldSnap {
        final World world;
        final int minY;
        final int maxY;
        final List<ChunkSnapshot> snapshots;
        WorldSnap(World world, int minY, int maxY, List<ChunkSnapshot> snapshots) {
            this.world = world; this.minY = minY; this.maxY = maxY; this.snapshots = snapshots;
        }
    }

    private static final class SnapshotBundle {
        final List<WorldSnap> worlds = new ArrayList<>();
        int worldsProcessed;
    }

    private static final class ScanResult {
        final List<Location> toRemove = new ArrayList<>();
        int skippedNetherrack;
        int skippedOther;
    }

    

    private SnapshotBundle takeSnapshots(Mode mode, World onlyWorld) {
        SnapshotBundle bundle = new SnapshotBundle();

        for (World world : Bukkit.getWorlds()) {
            if (onlyWorld != null && !world.equals(onlyWorld)) continue;
            if (!config.isWorldAllowed(world.getName())) continue;

            bundle.worldsProcessed++;

            int worldMinY = world.getMinHeight();
            int worldMaxY = world.getMaxHeight();
            int scanMinY = Math.max(worldMinY, config.getMinY());
            int scanMaxY = Math.min(worldMaxY, config.getMaxY());

            Chunk spawnChunk = (mode == Mode.AUTO && config.isSkipSpawnChunks())
                    ? world.getSpawnLocation().getChunk() : null;

            List<ChunkSnapshot> snaps = new ArrayList<>();
            for (Chunk chunk : world.getLoadedChunks()) {
                if (spawnChunk != null
                        && chunk.getX() == spawnChunk.getX()
                        && chunk.getZ() == spawnChunk.getZ()) continue;
                snaps.add(chunk.getChunkSnapshot(false, false, false));
            }

            bundle.worlds.add(new WorldSnap(world, scanMinY, scanMaxY, snaps));
        }
        return bundle;
    }

    

    private ScanResult scanAsync(Mode mode, SnapshotBundle bundle) {
        ScanResult out = new ScanResult();

        for (WorldSnap ws : bundle.worlds) {
            World world = ws.world;
            int baseX = 0, baseZ = 0;

            for (ChunkSnapshot snap : ws.snapshots) {
                baseX = snap.getX() << 4;
                baseZ = snap.getZ() << 4;

                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = ws.minY; y < ws.maxY; y++) {
                            Material m = snap.getBlockType(x, y, z);
                            if (m != Material.FIRE && m != Material.SOUL_FIRE) continue;

                            
                            if (mode == Mode.AUTO || mode == Mode.CLEAR_FIRE) {
                                if (!config.isTypeAllowed(m)) { out.skippedOther++; continue; }
                            }

                            
                            if (config.isInExcludeRegion(world.getName(), baseX + x, baseZ + z)) {
                                out.skippedOther++;
                                continue;
                            }

                            
                            if (mode != Mode.CLEAR_ALL && config.isSkipNetherrack()
                                    && y > world.getMinHeight()) {
                                if (snap.getBlockType(x, y - 1, z) == Material.NETHERRACK) {
                                    out.skippedNetherrack++;
                                    continue;
                                }
                            }

                            out.toRemove.add(new Location(world, baseX + x, y, baseZ + z));
                        }
                    }
                }
            }
        }
        return out;
    }
}