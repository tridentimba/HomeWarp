package ru.homewarp;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class RankService {

    public record Rank(String name, int limit) {
        public String limitText() {
            return limit == Integer.MAX_VALUE ? "∞" : String.valueOf(limit);
        }
    }

    private final HomeWarpPlugin plugin;

    public RankService(HomeWarpPlugin plugin) {
        this.plugin = plugin;
    }

    public Rank get(Player p) {
        if (p.hasPermission("homewarp.home.unlimited")) {
            return new Rank("unlimited", Integer.MAX_VALUE);
        }
        String prefix = plugin.getConfig().getString("group-permission-prefix", "group.");
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("home-limits");
        int limit = plugin.getConfig().getInt("default-limit", 1);
        String name = "igrok";
        if (sec != null) {
            for (String group : sec.getKeys(false)) {
                // Список идёт от низшей привилегии к высшей — последняя подходящая побеждает
                if (p.hasPermission(prefix + group)) {
                    name = group;
                    limit = sec.getInt(group);
                }
            }
        }
        return new Rank(name, limit);
    }
}
