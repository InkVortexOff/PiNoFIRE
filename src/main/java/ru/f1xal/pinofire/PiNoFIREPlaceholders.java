package ru.f1xal.pinofire;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

 
                                            
  
                                                                
                                                              
 
public final class PiNoFIREPlaceholders extends PlaceholderExpansion {

    private final PiNoFIRE plugin;

    public PiNoFIREPlaceholders(PiNoFIRE plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "pinofire";
    }

    @Override
    public @NotNull String getAuthor() {
        return "f1xal";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.2.0";
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (params.equalsIgnoreCase("total_removed")) {
            return String.valueOf(plugin.getTotalRemoved());
        }
        if (params.equalsIgnoreCase("last_removed")) {
            return String.valueOf(plugin.getLastAutoRemoved());
        }
        return null;
    }
}