package ru.f1xal.pinofire;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

 
                                          
 
public final class ConfigManager {

                                                            
    public static final class ExcludeRegion {
        public final String world;
        public final int x1, z1, x2, z2;
        ExcludeRegion(String world, int x1, int z1, int x2, int z2) {
            this.world = world;
            this.x1 = Math.min(x1, x2);
            this.z1 = Math.min(z1, z2);
            this.x2 = Math.max(x1, x2);
            this.z2 = Math.max(z1, z2);
        }
        public boolean contains(String worldName, int x, int z) {
            return worldName.equalsIgnoreCase(world)
                    && x >= x1 && x <= x2 && z >= z1 && z <= z2;
        }
    }

    private final JavaPlugin plugin;

    private long intervalTicks;
    private boolean clearFire;
    private boolean clearSoulFire;
    private boolean skipNetherrack;
    private boolean skipSpawnChunks;
    private int minY;
    private int maxY;
    private Set<String> worldWhitelist;
    private Set<String> worldBlacklist;
    private boolean logToFile;
    private boolean logConsole;
    private List<ExcludeRegion> excludeRegions = new ArrayList<>();
    private boolean notifyChatOnAutoclean;
    private boolean placeholdersEnabled;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfig();

        
        long raw = cfg.getLong("interval-ticks", 72000L);
        if (raw < 20L) {
            plugin.getLogger().warning("interval-ticks=" + raw + " слишком мал, установлен минимум 20 (1 сек).");
            raw = 20L;
        } else if (raw > 20L * 60 * 60 * 24) {
            plugin.getLogger().warning("interval-ticks=" + raw + " больше суток, это, вероятно, ошибка.");
        }
        this.intervalTicks = raw;

        
        this.clearFire     = cfg.getBoolean("clear-types.fire", true);
        this.clearSoulFire = cfg.getBoolean("clear-types.soul-fire", false);
        if (!clearFire && !clearSoulFire) {
            plugin.getLogger().warning("clear-types: и fire, и soul-fire отключены — автоочистка фактически ничего не делает.");
        }

        
        this.skipNetherrack  = cfg.getBoolean("skip-netherrack", true);
        this.skipSpawnChunks = cfg.getBoolean("skip-spawn-chunks", true);

        
        int yMin = cfg.getInt("min-y", -64);
        int yMax = cfg.getInt("max-y", 320);
        if (yMin >= yMax) {
            plugin.getLogger().warning("min-y >= max-y, значения сброшены в -64 / 320.");
            yMin = -64;
            yMax = 320;
        }
        this.minY = yMin;
        this.maxY = yMax;

        
        this.worldWhitelist = normalizeWorlds(cfg.getStringList("worlds.whitelist"));
        this.worldBlacklist = normalizeWorlds(cfg.getStringList("worlds.blacklist"));

        
        this.excludeRegions = parseRegions(cfg.getStringList("exclude-regions"));

        
        this.notifyChatOnAutoclean = cfg.getBoolean("notify-chat-on-autoclean", true);
        this.placeholdersEnabled = cfg.getBoolean("placeholders.enabled", true);

        
        this.logToFile = cfg.getBoolean("log.to-file", true);
        this.logConsole = cfg.getBoolean("log.console", true);

        
        checkUnknownKeys(cfg);
    }

    private List<ExcludeRegion> parseRegions(List<String> list) {
        List<ExcludeRegion> out = new ArrayList<>();
        if (list == null) {
            return out;
        }
        for (String line : list) {
            if (line == null || line.isBlank()) continue;
            String[] parts = line.split(",");
            if (parts.length < 5) {
                plugin.getLogger().warning("exclude-regions: неверная строка '" + line
                        + "'. Формат: world, x1, z1, x2, z2");
                continue;
            }
            try {
                String world = parts[0].trim();
                int x1 = Integer.parseInt(parts[1].trim());
                int z1 = Integer.parseInt(parts[2].trim());
                int x2 = Integer.parseInt(parts[3].trim());
                int z2 = Integer.parseInt(parts[4].trim());
                out.add(new ExcludeRegion(world, x1, z1, x2, z2));
            } catch (NumberFormatException ex) {
                plugin.getLogger().warning("exclude-regions: неверное число в строке '" + line + "'");
            }
        }
        return out;
    }

    private Set<String> normalizeWorlds(List<String> list) {
        Set<String> set = new HashSet<>();
        if (list != null) {
            for (String s : list) {
                if (s != null && !s.isBlank()) set.add(s.toLowerCase());
            }
        }
        return set;
    }

    private void checkUnknownKeys(FileConfiguration cfg) {
        Set<String> known = Set.of(
                "interval-ticks", "clear-types.fire", "clear-types.soul-fire",
                "skip-netherrack", "skip-spawn-chunks", "min-y", "max-y",
                "worlds.whitelist", "worlds.blacklist", "log.to-file", "log.console",
                "exclude-regions", "notify-chat-on-autoclean", "placeholders.enabled",
                "messages"
        );
        
        for (String key : cfg.getKeys(true)) {
            if (key.startsWith("messages.")) continue;
            if (cfg.isConfigurationSection(key)) continue;
            if (!known.contains(key)) {
                plugin.getLogger().warning("Неизвестный ключ конфига: " + key);
            }
        }
    }

                                                
    public boolean isWorldAllowed(String worldName) {
        String w = worldName.toLowerCase();
        if (worldBlacklist.contains(w)) return false;
        if (!worldWhitelist.isEmpty() && !worldWhitelist.contains(w)) return false;
        return true;
    }

                                        
    public boolean isTypeAllowed(Material material) {
        if (material == Material.FIRE)      return clearFire;
        if (material == Material.SOUL_FIRE) return clearSoulFire;
        return false;
    }

    public long getIntervalTicks()    { return intervalTicks; }
    public boolean isSkipNetherrack() { return skipNetherrack; }
    public boolean isSkipSpawnChunks(){ return skipSpawnChunks; }
    public int getMinY()              { return minY; }
    public int getMaxY()              { return maxY; }
    public boolean isLogToFile()      { return logToFile; }
    public boolean isLogConsole()     { return logConsole; }
    public Set<String> getWorldWhitelist() { return worldWhitelist; }
    public Set<String> getWorldBlacklist() { return worldBlacklist; }
    public List<ExcludeRegion> getExcludeRegions() { return excludeRegions; }
    public boolean isNotifyChatOnAutoclean() { return notifyChatOnAutoclean; }
    public boolean isPlaceholdersEnabled() { return placeholdersEnabled; }

                                                       
    public boolean isInExcludeRegion(String worldName, int x, int z) {
        for (ExcludeRegion region : excludeRegions) {
            if (region.contains(worldName, x, z)) {
                return true;
            }
        }
        return false;
    }
}