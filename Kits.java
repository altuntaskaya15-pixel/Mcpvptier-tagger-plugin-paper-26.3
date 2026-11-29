package dev.mcpvptiers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

public final class Kits {
    private final Map<String, Kit> kits = new LinkedHashMap<>();

    public Kits(ConfigurationSection section) {
        if (section == null) {
            return;
        }
        for (String rawId : section.getKeys(false)) {
            ConfigurationSection k = section.getConfigurationSection(rawId);
            if (k == null) {
                continue;
            }
            String id = rawId.toLowerCase(Locale.ROOT);
            String name = k.getString("name", rawId);
            String icon = k.getString("icon", "?");
            String sprite = k.getString("sprite");
            Material material = Material.matchMaterial(k.getString("material", "PAPER"));
            if (material == null) {
                material = Material.PAPER;
            }
            List<String> siteKeys = new ArrayList<>();
            for (String s : k.getStringList("site-keys")) {
                siteKeys.add(s.toLowerCase(Locale.ROOT));
            }
            if (siteKeys.isEmpty()) {
                siteKeys.add(id);
            }
            kits.put(id, new Kit(id, name, icon, sprite, material, siteKeys));
        }
    }

    public Collection<Kit> all() {
        return kits.values();
    }

    public Kit get(String id) {
        return id == null ? null : kits.get(id.toLowerCase(Locale.ROOT));
    }
}
