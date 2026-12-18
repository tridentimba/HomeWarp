package ru.homewarp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class HomeWarpPlugin extends JavaPlugin implements Listener, CommandExecutor {

    private static final List<String> OWN_COMMANDS = List.of(
            "sethome", "home", "delhome", "setwarp", "warp", "delwarp",
            "tpa", "tpyes", "tpno", "tpauto", "tpautono");

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private DataStore data;
    private RankService ranks;
    private TeleportService teleports;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        data = new DataStore(this);
        ranks = new RankService(this);
        teleports = new TeleportService(this);

        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(teleports, this);

        HomeCommands homes = new HomeCommands(this);
        WarpCommands warps = new WarpCommands(this);
        TpaCommands tpa = new TpaCommands(this);

        for (String n : List.of("sethome", "home", "delhome")) bind(n, homes);
        for (String n : List.of("setwarp", "warp", "delwarp")) bind(n, warps);
        for (String n : List.of("tpa", "tpyes", "tpno", "tpauto", "tpautono")) bind(n, tpa);
        bind("homewarp", this);

        takeOverCommands();
    }

    private void bind(String name, CommandExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd == null) {
            getLogger().severe("Команда " + name + " не найдена в plugin.yml");
            return;
        }
        cmd.setExecutor(executor);
        if (executor instanceof TabCompleter tc) cmd.setTabCompleter(tc);
    }

    /**
     * Перехватываем команды у других плагинов (Essentials и т.п.), чтобы наши имели приоритет.
     * loadbefore в plugin.yml уже помогает, а здесь мы принудительно забираем и алиасы.
     */
    private void takeOverCommands() {
        Map<String, Command> known = Bukkit.getCommandMap().getKnownCommands();
        for (String name : OWN_COMMANDS) {
            PluginCommand mine = getCommand(name);
            if (mine == null) continue;
            List<String> labels = new ArrayList<>();
            labels.add(name);
            labels.addAll(mine.getAliases());
            for (String label : labels) {
                Command existing = known.get(label.toLowerCase(Locale.ROOT));
                if (existing == mine) continue;
                known.put(label.toLowerCase(Locale.ROOT), mine);
                if (existing != null) {
                    String owner = existing instanceof PluginCommand pc ? pc.getPlugin().getName() : existing.getClass().getSimpleName();
                    getLogger().info("Команда /" + label + " перехвачена у " + owner);
                }
            }
        }
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        // Срабатывает после включения всех плагинов — страховка на случай, если кто-то зарегистрировался позже нас
        takeOverCommands();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            data.reload();
            msg(sender, "reloaded");
        } else {
            sender.sendMessage(text("&6HomeWarp &7v" + getPluginMeta().getVersion() + " &8— &f/homewarp reload"));
        }
        return true;
    }

    // ---------- Сообщения ----------

    public String raw(String key, String... kv) {
        String t = getConfig().getString("messages." + key, "&cНет сообщения: " + key);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            t = t.replace("{" + kv[i] + "}", kv[i + 1]);
        }
        return t;
    }

    public Component text(String legacy) {
        return LEGACY.deserialize(legacy);
    }

    public void msg(CommandSender to, String key, String... kv) {
        to.sendMessage(text(raw("prefix") + raw(key, kv)));
    }

    public static List<String> filter(Collection<String> source, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String s : source) {
            if (s.toLowerCase(Locale.ROOT).startsWith(p)) out.add(s);
        }
        return out;
    }

    public DataStore data() { return data; }
    public RankService ranks() { return ranks; }
    public TeleportService teleports() { return teleports; }
}
