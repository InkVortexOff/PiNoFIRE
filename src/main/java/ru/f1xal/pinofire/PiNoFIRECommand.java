package ru.f1xal.pinofire;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PiNoFIRECommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "clear", "status");
    private static final List<String> MODES      = List.of("fire", "all");

    private final PiNoFIRE plugin;            
    private final ConfigManager config;
    private final MessageManager messages;
    private final FireCleaner cleaner;
    private final CleanupLogger cleanupLogger;

    public PiNoFIRECommand(PiNoFIRE plugin, ConfigManager config,
                           MessageManager messages, FireCleaner cleaner,
                           CleanupLogger cleanupLogger) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.cleaner = cleaner;
        this.cleanupLogger = cleanupLogger;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) { sendUsage(sender); return true; }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> handleReload(sender);
            case "clear"  -> handleClear(sender, args);
            case "status" -> handleStatus(sender);
            default       -> sendUsage(sender);
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!has(sender, "pinofire.reload")) return;
        try {
            plugin.reload();
            messages.send(sender, "reload-success");
        } catch (Exception e) {
            sender.sendMessage("§cОшибка при перезагрузке: " + e.getMessage());
            plugin.getLogger().severe("reload exception: " + e.getMessage());
        }
    }

    private void handleClear(CommandSender sender, String[] args) {
        if (!has(sender, "pinofire.clear")) return;

        FireCleaner.Mode mode = FireCleaner.Mode.CLEAR_FIRE;
        if (args.length >= 2) {
            String m = args[1].toLowerCase(Locale.ROOT);
            if (m.equals("fire"))      mode = FireCleaner.Mode.CLEAR_FIRE;
            else if (m.equals("all"))  mode = FireCleaner.Mode.CLEAR_ALL;
            else { messages.send(sender, "clear-invalid-mode"); return; }
        }

        World targetWorld = null;
        if (args.length >= 3) {
            targetWorld = Bukkit.getWorld(args[2]);
            if (targetWorld == null) {
                messages.send(sender, "clear-invalid-world", "world", args[2]);
                return;
            }
        }

        if (cleaner.isBusy()) { messages.send(sender, "clear-already-running"); return; }

        messages.send(sender, "clear-starting");
        final FireCleaner.Mode fMode = mode;
        final World fWorld = targetWorld;

        try {
            cleaner.clearAsync(fMode, fWorld, result -> {
                plugin.addRemoved(result.removed);
                messages.send(sender, "clear-done",
                        "count", String.valueOf(result.removed),
                        "skipped", String.valueOf(result.skippedNetherrack));
                if (config.isLogConsole()) {
                    plugin.getLogger().info("Ручная очистка (" + sender.getName() + "): "
                            + "mode=" + fMode
                            + " world=" + (fWorld == null ? "all" : fWorld.getName())
                            + " removed=" + result.removed
                            + " skipped_netherrack=" + result.skippedNetherrack);
                }
                cleanupLogger.log(fMode.name(), result);  
            });
        } catch (IllegalStateException e) {
            messages.send(sender, "clear-already-running");
        }
    }

    private void handleStatus(CommandSender sender) {
        if (!has(sender, "pinofire.use")) return;

        messages.send(sender, "status-header");
        line(sender, "Версия", plugin.getDescription().getVersion());
        line(sender, "Интервал (тиков)", String.valueOf(config.getIntervalTicks()));
        line(sender, "Интервал (сек)", String.valueOf(config.getIntervalTicks() / 20));
        line(sender, "clear fire", String.valueOf(config.isTypeAllowed(Material.FIRE)));
        line(sender, "clear soul-fire", String.valueOf(config.isTypeAllowed(Material.SOUL_FIRE)));
        line(sender, "skip netherrack", String.valueOf(config.isSkipNetherrack()));
        line(sender, "skip spawn chunks", String.valueOf(config.isSkipSpawnChunks()));
        line(sender, "Y-range", config.getMinY() + ".." + config.getMaxY());
        line(sender, "worlds whitelist", config.getWorldWhitelist().isEmpty() ? "[]" : config.getWorldWhitelist().toString());
        line(sender, "worlds blacklist", config.getWorldBlacklist().toString());
        line(sender, "log to file", String.valueOf(config.isLogToFile()));
        line(sender, "busy", String.valueOf(cleaner.isBusy()));
    }

    private void line(CommandSender sender, String key, String value) {
        messages.send(sender, "status-line", "key", key, "value", value);
    }

    private boolean has(CommandSender sender, String perm) {
        if (!sender.hasPermission(perm) && !sender.hasPermission("pinofire.admin")) {
            messages.send(sender, "no-permission");
            return false;
        }
        return true;
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage("§e/pinofire reload");
        sender.sendMessage("§e/pinofire clear [fire|all] [world]");
        sender.sendMessage("§e/pinofire status");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBCOMMANDS) {
                if (s.startsWith(args[0].toLowerCase(Locale.ROOT))
                        && sender.hasPermission("pinofire." + s)) out.add(s);
            }
            return out;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("clear")) {
            for (String m : MODES) {
                if (m.startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(m);
            }
            return out;
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("clear")) {
            String pref = args[2].toLowerCase(Locale.ROOT);
            for (World w : Bukkit.getWorlds()) {
                if (w.getName().toLowerCase(Locale.ROOT).startsWith(pref)) out.add(w.getName());
            }
            return out;
        }
        return out;
    }
}