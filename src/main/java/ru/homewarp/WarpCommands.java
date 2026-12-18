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

public final class WarpCommands implements CommandExecutor, TabCompleter {

    private final HomeWarpPlugin plugin;

    public WarpCommands(HomeWarpPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String name = cmd.getName().toLowerCase(Locale.ROOT);

        // /warp list и /warp без аргументов можно выполнять и из консоли
        if (name.equals("warp") && (args.length == 0 || args[0].equalsIgnoreCase("list"))) {
            list(sender);
            return true;
        }
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "only-player");
            return true;
        }
        switch (name) {
            case "warp" -> warp(p, args[0].toLowerCase(Locale.ROOT));
            case "setwarp" -> setWarp(p, args);
            case "delwarp" -> delWarp(p, args);
            default -> { }
        }
        return true;
    }

    private void warp(Player p, String name) {
        if (!plugin.data().hasWarp(name)) {
            plugin.msg(p, "warp-not-found", "name", name);
            return;
        }
        Location loc = plugin.data().getWarp(name);
        if (loc == null) {
            plugin.msg(p, "world-missing");
            return;
        }
        plugin.teleports().teleport(p, () -> loc, "teleport-warp", "name", name);
    }

    private void setWarp(Player p, String[] args) {
        if (args.length == 0) {
            plugin.msg(p, "usage-setwarp");
            return;
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        if (!HomeCommands.NAME.matcher(name).matches() || name.equals("list")) {
            plugin.msg(p, "invalid-name");
            return;
        }
        plugin.data().setWarp(name, p.getLocation());
        plugin.msg(p, "warp-set", "name", name);
    }

    private void delWarp(Player p, String[] args) {
        if (args.length == 0) {
            plugin.msg(p, "usage-delwarp");
            return;
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        if (plugin.data().delWarp(name)) {
            plugin.msg(p, "warp-deleted", "name", name);
        } else {
            plugin.msg(p, "warp-not-found", "name", name);
        }
    }

    private void list(CommandSender to) {
        Set<String> names = plugin.data().warpNames();
        if (names.isEmpty()) {
            plugin.msg(to, "warp-list-empty");
            return;
        }
        plugin.msg(to, "warp-list",
                "count", String.valueOf(names.size()),
                "warps", String.join("&7, &f", names));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length != 1) return List.of();
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        if (n.equals("setwarp")) return List.of();
        List<String> options = new ArrayList<>(plugin.data().warpNames());
        if (n.equals("warp")) options.add("list");
        return HomeWarpPlugin.filter(options, args[0]);
    }
}
