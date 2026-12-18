package ru.homewarp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class TpaCommands implements CommandExecutor, TabCompleter {

    private final HomeWarpPlugin plugin;
    /** получатель -> (отправитель -> время истечения). Порядок вставки = порядок запросов. */
    private final Map<UUID, LinkedHashMap<UUID, Long>> requests = new HashMap<>();

    public TpaCommands(HomeWarpPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.msg(sender, "only-player");
            return true;
        }
        switch (cmd.getName().toLowerCase(Locale.ROOT)) {
            case "tpa" -> tpa(p, args);
            case "tpyes" -> answer(p, args, true);
            case "tpno" -> answer(p, args, false);
            case "tpauto" -> auto(p, true);
            case "tpautono" -> auto(p, false);
            default -> { }
        }
        return true;
    }

    private void tpa(Player p, String[] args) {
        if (args.length == 0) {
            plugin.msg(p, "usage-tpa");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            plugin.msg(p, "player-not-found");
            return;
        }
        if (target.equals(p)) {
            plugin.msg(p, "tpa-self");
            return;
        }

        if (plugin.data().isAuto(target.getUniqueId())) {
            plugin.msg(p, "tpa-auto-sent", "player", target.getName());
            plugin.msg(target, "tpa-auto-target", "player", p.getName());
            teleportTo(p, target);
            return;
        }

        int timeout = plugin.getConfig().getInt("tpa-timeout", 60);
        LinkedHashMap<UUID, Long> map = requests.computeIfAbsent(target.getUniqueId(), k -> new LinkedHashMap<>());
        map.remove(p.getUniqueId()); // повторный запрос становится самым свежим
        map.put(p.getUniqueId(), System.currentTimeMillis() + timeout * 1000L);

        plugin.msg(p, "tpa-sent", "player", target.getName(), "seconds", String.valueOf(timeout));
        plugin.msg(target, "tpa-received", "player", p.getName());

        Component accept = plugin.text("&a&l[Принять]").clickEvent(ClickEvent.runCommand("/tpyes " + p.getName()));
        Component deny = plugin.text("&c&l[Отклонить]").clickEvent(ClickEvent.runCommand("/tpno " + p.getName()));
        target.sendMessage(accept.append(Component.text("  ")).append(deny));
    }

    private void answer(Player target, String[] args, boolean accept) {
        UUID requesterId = pick(target, args);
        if (requesterId == null) {
            plugin.msg(target, "tpa-none");
            return;
        }
        requests.get(target.getUniqueId()).remove(requesterId);
        Player requester = Bukkit.getPlayer(requesterId);
        if (requester == null) {
            plugin.msg(target, "tpa-requester-offline");
            return;
        }

        if (accept) {
            plugin.msg(target, "tpa-accepted-target", "player", requester.getName());
            plugin.msg(requester, "tpa-accepted-sender", "player", target.getName());
            teleportTo(requester, target);
        } else {
            plugin.msg(target, "tpa-denied-target", "player", requester.getName());
            plugin.msg(requester, "tpa-denied-sender", "player", target.getName());
        }
    }

    private void teleportTo(Player who, Player target) {
        plugin.teleports().teleport(who,
                () -> target.isOnline() ? target.getLocation() : null,
                "teleport-player", "player", target.getName());
    }

    private void auto(Player p, boolean on) {
        plugin.data().setAuto(p.getUniqueId(), on);
        plugin.msg(p, on ? "auto-on" : "auto-off");
    }

    /** Выбирает отправителя: указанного по нику или самого свежего. Просроченные запросы чистятся. */
    private UUID pick(Player target, String[] args) {
        LinkedHashMap<UUID, Long> map = requests.get(target.getUniqueId());
        if (map == null) return null;
        long now = System.currentTimeMillis();
        map.values().removeIf(expires -> expires < now);
        if (map.isEmpty()) {
            requests.remove(target.getUniqueId());
            return null;
        }
        if (args.length > 0) {
            Player named = Bukkit.getPlayerExact(args[0]);
            return named != null && map.containsKey(named.getUniqueId()) ? named.getUniqueId() : null;
        }
        UUID last = null;
        for (UUID id : map.keySet()) last = id;
        return last;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (!(sender instanceof Player p) || args.length != 1) return List.of();
        List<String> names = new ArrayList<>();
        String n = cmd.getName().toLowerCase(Locale.ROOT);
        if (n.equals("tpa")) {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (!o.equals(p)) names.add(o.getName());
            }
        } else if (n.equals("tpyes") || n.equals("tpno")) {
            LinkedHashMap<UUID, Long> map = requests.get(p.getUniqueId());
            if (map != null) {
                for (UUID id : map.keySet()) {
                    Player o = Bukkit.getPlayer(id);
                    if (o != null) names.add(o.getName());
                }
            }
        }
        return HomeWarpPlugin.filter(names, args[0]);
    }
}
