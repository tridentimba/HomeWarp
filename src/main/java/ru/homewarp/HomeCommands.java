package ru.homewarp;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public final class HomeCommands implements CommandExecutor, TabCompleter {

    static final Pattern NAME = Pattern.compile("^[\\p{L}\\p{N}_-]{1,16}$");

    private final HomeWarpPlugin plugin;

    public HomeCommands(HomeWarpPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "only-player");
            return true;
        }
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "sethome" -> setHome(p, args);
            case "home" -> home(p, args);
            case "delhome" -> delHome(p, args);
            default -> { }
        }
        return true;
    }

    private void setHome(Player p, String[] args) {
        UUID id = p.getUniqueId();
        String name = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "home";
        if (!NAME.matcher(name).matches() || name.equals("list")) {
            plugin.msg(p, "invalid-name");
            return;
        }
        DataStore data = plugin.data();
        RankService.Rank rank = plugin.ranks().get(p);
        int count = data.homeNames(id).size();
        boolean exists = data.hasHome(id, name);

        if (!exists && count >= rank.limit()) {
            plugin.msg(p, "home-limit", "limit", rank.limitText(), "rank", rank.name());
            return;
        }
        data.setHome(id, name, p.getLocation());
        plugin.msg(p, "home-set", "name", name,
                "count", String.valueOf(exists ? count : count + 1), "limit", rank.limitText());
    }

    private void home(Player p, String[] args) {
        UUID id = p.getUniqueId();
        DataStore data = plugin.data();

        if (args.length > 0 && args[0].equalsIgnoreCase("list")) {
            list(p);
            return;
        }

        String name;
        if (args.length > 0) {
            name = args[0].toLowerCase(Locale.ROOT);
        } else {
            Set<String> names = data.homeNames(id);
            if (names.contains("home")) {
                name = "home";
            } else if (names.size() == 1) {
                name = names.iterator().next();
            } else if (names.isEmpty()) {
                plugin.msg(p, "home-list-empty", "limit", plugin.ranks().get(p).limitText());
                return;
            } else {
                plugin.msg(p, "home-pick");
                return;
            }
        }

        final String homeName = name;
        if (!data.hasHome(id, homeName)) {
            plugin.msg(p, "home-not-found", "name", homeName);
            return;
        }
        Location loc = data.getHome(id, homeName);
        if (loc == null) {
            plugin.msg(p, "world-missing");
            return;
        }
        plugin.teleports().teleport(p, () -> loc, "teleport-home", "name", homeName);
    }

    private void list(Player p) {
        Set<String> names = plugin.data().homeNames(p.getUniqueId());
        RankService.Rank rank = plugin.ranks().get(p);
        if (names.isEmpty()) {
            plugin.msg(p, "home-list-empty", "limit", rank.limitText());
            return;
        }
        plugin.msg(p, "home-list",
                "count", String.valueOf(names.size()),
                "limit", rank.limitText(),
                "rank", rank.name(),
                "homes", String.join("&7, &f", names));
    }

    private void delHome(Player p, String[] args) {
        String name = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "home";
        if (plugin.data().delHome(p.getUniqueId(), name)) {
            plugin.msg(p, "home-deleted", "name", name);
        } else {
            plugin.msg(p, "home-not-found", "name", name);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!(sender instanceof Player p) || args.length != 1) return List.of();
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        if (n.equals("sethome")) return List.of();
        List<String> options = new ArrayList<>(plugin.data().homeNames(p.getUniqueId()));
        if (n.equals("home")) options.add("list");
        return HomeWarpPlugin.filter(options, args[0]);
    }
}
