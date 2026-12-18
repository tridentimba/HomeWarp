package ru.homewarp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class TeleportService implements Listener {

    private final HomeWarpPlugin plugin;
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();
    private final Map<UUID, Location> origins = new HashMap<>();

    public TeleportService(HomeWarpPlugin plugin) {
        this.plugin = plugin;
    }

    /** Телепорт с задержкой. dest вызывается в момент телепорта, null = отмена. */
    public void teleport(Player p, Supplier<Location> dest, String doneKey, String... kv) {
        UUID id = p.getUniqueId();
        cancel(id);

        int delay = plugin.getConfig().getInt("teleport-delay", 3);
        if (delay <= 0 || p.hasPermission("homewarp.nodelay")) {
            go(p, dest, doneKey, kv);
            return;
        }

        plugin.msg(p, "teleport-wait", "seconds", String.valueOf(delay));
        origins.put(id, p.getLocation());
        tasks.put(id, Bukkit.getScheduler().runTaskLater(plugin, () -> {
            tasks.remove(id);
            origins.remove(id);
            if (p.isOnline()) go(p, dest, doneKey, kv);
        }, delay * 20L));
    }

    private void go(Player p, Supplier<Location> dest, String doneKey, String[] kv) {
        Location loc = dest.get();
        if (loc == null || loc.getWorld() == null) {
            plugin.msg(p, "teleport-failed");
            return;
        }
        p.teleport(loc);
        plugin.msg(p, doneKey, kv);
    }

    private boolean cancel(UUID id) {
        origins.remove(id);
        BukkitTask t = tasks.remove(id);
        if (t != null) {
            t.cancel();
            return true;
        }
        return false;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        Location origin = origins.get(e.getPlayer().getUniqueId());
        if (origin == null || e.getTo() == null) return;
        Location to = e.getTo();
        if (to.getBlockX() != origin.getBlockX() || to.getBlockY() != origin.getBlockY()
                || to.getBlockZ() != origin.getBlockZ() || !to.getWorld().equals(origin.getWorld())) {
            cancel(e.getPlayer().getUniqueId());
            plugin.msg(e.getPlayer(), "teleport-cancelled");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        cancel(e.getPlayer().getUniqueId());
    }
}
