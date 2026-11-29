package dev.mcpvptiers;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class McpvpTiersPlugin extends JavaPlugin implements Listener {
    private static final LegacyComponentSerializer LEGACY =
            LegacyComponentSerializer.builder().character('&').hexColors().useUnusualXRepeatedCharacterHexFormat().build();

    private volatile Kits kits;
    private Prefs prefs;
    private TierService service;
    private Tags tags;
    private SettingsGui gui;
    private Nametags nametags;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        kits = new Kits(getConfig().getConfigurationSection("kits"));
        prefs = new Prefs(getDataFolder());
        service = new TierService(this);
        tags = new Tags(this);
        gui = new SettingsGui(this);
        nametags = new Nametags(this);

        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(gui, this);

        TierCommand command = new TierCommand(this);
        PluginCommand pc = getCommand("mcpvptier");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new McpvpExpansion(this).register();
        } else {
            getLogger().warning("PlaceholderAPI not found: placeholders will not work.");
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            service.ensure(p.getUniqueId(), p.getName());
        }
    }

    @Override
    public void onDisable() {
        if (nametags != null) {
            nametags.removeAll();
        }
        if (service != null) {
            service.shutdown();
        }
        if (prefs != null) {
            prefs.save();
        }
    }

    public void reloadAll() {
        reloadConfig();
        kits = new Kits(getConfig().getConfigurationSection("kits"));
        service.clear();
        nametags.removeAll();
        for (Player p : Bukkit.getOnlinePlayers()) {
            service.ensure(p.getUniqueId(), p.getName());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        service.ensure(e.getPlayer().getUniqueId(), e.getPlayer().getName());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        nametags.remove(e.getPlayer());
        service.forget(e.getPlayer().getUniqueId());
    }

    public Kits kits() {
        return kits;
    }

    public Prefs prefs() {
        return prefs;
    }

    public TierService service() {
        return service;
    }

    public Tags tags() {
        return tags;
    }

    public Nametags nametags() {
        return nametags;
    }

    public SettingsGui gui() {
        return gui;
    }

    public String msg(String key) {
        return getConfig().getString("messages." + key, key);
    }

    public Component text(String raw) {
        return LEGACY.deserialize(raw);
    }

    /** Message from config with {prefix} and {key} replacements (pairs: key, value, ...). */
    public Component message(String key, String... pairs) {
        String s = msg(key).replace("{prefix}", msg("prefix"));
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            s = s.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        return text(s);
    }
}
