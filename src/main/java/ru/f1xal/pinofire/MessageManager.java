package ru.f1xal.pinofire;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

 
                                                                    
 
public final class MessageManager {

    private final JavaPlugin plugin;
    private String prefix = "";

    public MessageManager(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        FileConfiguration cfg = plugin.getConfig();
        this.prefix = color(cfg.getString("messages.prefix", "&8[&ePiNoFIRE&8] "));
    }

    public void send(CommandSender to, String key, String... placeholders) {
        String raw = plugin.getConfig().getString("messages." + key);
        if (raw == null || raw.isEmpty()) {
            raw = "&c<сообщение '" + key + "' не найдено>";
        }
        String msg = color(raw);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        if (!prefix.isEmpty()) msg = prefix + msg;
        to.sendMessage(msg);
    }

                                                                              
    public String get(String key, String def, String... placeholders) {
        String raw = plugin.getConfig().getString("messages." + key, def);
        String msg = color(raw);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            msg = msg.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        if (!prefix.isEmpty()) msg = prefix + msg;
        return msg;
    }

    private String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }
}