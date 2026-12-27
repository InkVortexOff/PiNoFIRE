package ru.f1xal.pinofire;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.atomic.AtomicInteger;

public final class PiNoFIRE extends JavaPlugin {

    private ConfigManager configManager;
    private MessageManager messageManager;
    private CleanupLogger cleanupLogger;
    private FireCleaner fireCleaner;

    private int autoTaskId = -1;

                                                                 
    private final AtomicInteger totalRemoved = new AtomicInteger();
                                        
    private final AtomicInteger lastAutoRemoved = new AtomicInteger();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.configManager  = new ConfigManager(this);
        this.messageManager = new MessageManager(this);
        this.cleanupLogger  = new CleanupLogger(this);
        this.fireCleaner    = new FireCleaner(this, configManager);

        PluginCommand cmd = getCommand("pinofire");
        if (cmd == null) {
            getLogger().severe("Команда /pinofire не найдена в plugin.yml! Отключаюсь.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        PiNoFIRECommand handler = new PiNoFIRECommand(this, configManager, messageManager, fireCleaner, cleanupLogger);
        cmd.setExecutor(handler);
        cmd.setTabCompleter(handler);

        if (configManager.isPlaceholdersEnabled() && Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PiNoFIREPlaceholders(this).register();
            getLogger().info("PlaceholderAPI найден, плейсхолдеры зарегистрированы.");
        }

        startAutoCleaner();
        pi6.f1xal.lib.Startup.printManaged(this, "PiNoFIRE", new String[]{
                "interval-ticks"});
    }

    @Override
    public void onDisable() {
        stopAutoCleaner();
        if (cleanupLogger != null) cleanupLogger.close();
        pi6.f1xal.lib.Startup.printDisable("PiNoFIRE");
    }

    public void startAutoCleaner() {
        stopAutoCleaner();

        final long interval = configManager.getIntervalTicks();
        this.autoTaskId = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (fireCleaner.isBusy()) {
                getLogger().warning("Автоочистка пропущена: предыдущая ещё выполняется.");
                return;
            }
            fireCleaner.clearAsync(
                    FireCleaner.Mode.AUTO,
                    null,
                    result -> {
                        if (configManager.isLogConsole()) {
                            getLogger().info("Автоочистка: удалено=" + result.removed
                                    + ", пропущено(незеррак)=" + result.skippedNetherrack);
                        }
                        cleanupLogger.log("AUTO", result);

                        if (result.removed > 0) {
                            totalRemoved.addAndGet(result.removed);
                            lastAutoRemoved.set(result.removed);

                            if (configManager.isNotifyChatOnAutoclean()) {
                                String msg = messageManager.get("auto-done",
                                        "&aАвтоочистка огня завершена. Удалено блоков: &e%count%",
                                        "%count%", String.valueOf(result.removed));
                                Bukkit.getOnlinePlayers().forEach(p -> p.sendMessage(msg));
                            }
                        }
                    }
            );
        }, interval, interval).getTaskId();

        getLogger().info("Автоочистка запланирована каждые " + interval + " тиков ("
                + (interval / 20) + " сек).");
    }

    public void stopAutoCleaner() {
        if (autoTaskId != -1) {
            Bukkit.getScheduler().cancelTask(autoTaskId);
            autoTaskId = -1;
        }
    }

    public void reload() {
        reloadConfig();
        configManager.reload();
        messageManager.reload();
        stopAutoCleaner();
        startAutoCleaner();
    }

    public ConfigManager  getConfigManager()  { return configManager;  }
    public MessageManager getMessageManager() { return messageManager; }
    public CleanupLogger  getCleanupLogger()  { return cleanupLogger;  }
    public FireCleaner    getFireCleaner()    { return fireCleaner;    }
    public int getTotalRemoved()    { return totalRemoved.get(); }
    public int getLastAutoRemoved() { return lastAutoRemoved.get(); }
    public void addRemoved(int count) {
        if (count > 0) {
            totalRemoved.addAndGet(count);
        }
    }
}