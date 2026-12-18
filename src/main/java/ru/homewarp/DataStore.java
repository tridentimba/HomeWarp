package ru.homewarp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

public final class DataStore {

    private final HomeWarpPlugin plugin;
    private final File homesFile;
    private final File warpsFile;
    private final File playersFile;
    private YamlConfiguration homes;
    private YamlConfiguration warps;
    private YamlConfiguration players;

    public DataStore(HomeWarpPlugin plugin) {
        this.plugin = plugin;
        File dir = plugin.getDataFolder();
        dir.mkdirs();
        homesFile = new File(dir, "homes.yml");
        warpsFile = new File(dir, "warps.yml");
        playersFile = new File(dir, "players.yml");
        reload();
    }

    public void reload() {
        homes = YamlConfiguration.loadConfiguration(homesFile);
        warps = YamlConfiguration.loadConfiguration(warpsFile);
        players = YamlConfiguration.loadConfiguration(playersFile);
    }

    // ---------- Дома ----------

    public Set<String> homeNames(UUID id) {
        ConfigurationSection s = homes.getConfigurationSection("homes." + id);
        return s == null ? new TreeSet<>() : new TreeSet<>(s.getKeys(false));
    }

    public boolean hasHome(UUID id, String name) {
        return homes.isConfigurationSection("homes." + id + "." + name);
    }

    public Location getHome(UUID id, String name) {
        return read(homes.getConfigurationSection("homes." + id + "." + name));
    }

    public void setHome(UUID id, String name, Location loc) {
        write(homes, "homes." + id + "." + name, loc);
        save(homes, homesFile);
    }

    public boolean delHome(UUID id, String name) {
        if (!hasHome(id, name)) return false;
        homes.set("homes." + id + "." + name, null);
        save(homes, homesFile);
        return true;
    }

    // ---------- Варпы ----------

    public Set<String> warpNames() {
        ConfigurationSection s = warps.getConfigurationSection("warps");
        return s == null ? new TreeSet<>() : new TreeSet<>(s.getKeys(false));
    }

    public boolean hasWarp(String name) {
        return warps.isConfigurationSection("warps." + name);
    }

    public Location getWarp(String name) {
        return read(warps.getConfigurationSection("warps." + name));
    }

    public void setWarp(String name, Location loc) {
        write(warps, "warps." + name, loc);
        save(warps, warpsFile);
    }

    public boolean delWarp(String name) {
        if (!hasWarp(name)) return false;
        warps.set("warps." + name, null);
        save(warps, warpsFile);
        return true;
    }

    // ---------- Автопринятие /tpauto ----------

    public boolean isAuto(UUID id) {
        return players.getBoolean("auto." + id, false);
    }

    public void setAuto(UUID id, boolean on) {
        players.set("auto." + id, on ? true : null);
        save(players, playersFile);
    }

    // ---------- Внутреннее ----------

    private void write(YamlConfiguration cfg, String path, Location l) {
        cfg.set(path + ".world", l.getWorld().getName());
        cfg.set(path + ".x", l.getX());
        cfg.set(path + ".y", l.getY());
        cfg.set(path + ".z", l.getZ());
        cfg.set(path + ".yaw", (double) l.getYaw());
        cfg.set(path + ".pitch", (double) l.getPitch());
    }

    private Location read(ConfigurationSection s) {
        if (s == null) return null;
        World w = Bukkit.getWorld(s.getString("world", ""));
        if (w == null) return null;
        return new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                (float) s.getDouble("yaw"), (float) s.getDouble("pitch"));
    }

    private void save(YamlConfiguration cfg, File file) {
        try {
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить " + file.getName() + ": " + e.getMessage());
        }
    }
}
