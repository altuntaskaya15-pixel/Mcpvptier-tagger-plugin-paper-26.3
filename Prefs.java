package dev.mcpvptiers;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;

/** Stores which kit each player wants to show (players.yml). */
public final class Prefs {
    public static final String HIGHEST = "highest";

    private final File file;
    private final YamlConfiguration yml;

    public Prefs(File dataFolder) {
        dataFolder.mkdirs();
        this.file = new File(dataFolder, "players.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized String get(UUID id) {
        return yml.getString("players." + id);
    }

    public synchronized void set(UUID id, String kit) {
        yml.set("players." + id, kit);
        save();
    }

    public synchronized void save() {
        try {
            yml.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
