package dev.mcpvptiers;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;

/** Picks which kit to show for a player and builds the text. */
public final class Tags {
    public record Choice(Kit kit, String tier) {
    }

    private static final Pattern STRIP = Pattern.compile("&[0-9A-Fa-fK-Ok-oRrXx]");

    private final McpvpTiersPlugin plugin;

    public Tags(McpvpTiersPlugin plugin) {
        this.plugin = plugin;
    }

    public String selectedId(UUID id) {
        String pref = plugin.prefs().get(id);
        if (pref == null) {
            pref = plugin.getConfig().getString("default-kit", Prefs.HIGHEST);
        }
        return pref.toLowerCase(Locale.ROOT);
    }

    public Choice highest(Map<String, String> byKit) {
        Choice best = null;
        int bestRank = -1;
        for (Kit k : plugin.kits().all()) {
            String t = byKit.get(k.id());
            int r = Tiers.rank(t);
            if (r > bestRank) {
                bestRank = r;
                best = new Choice(k, t);
            }
        }
        return best;
    }

    public Choice choose(UUID id, Map<String, String> byKit) {
        String sel = selectedId(id);
        if (!sel.equals(Prefs.HIGHEST)) {
            Kit kit = plugin.kits().get(sel);
            if (kit != null && byKit.get(kit.id()) != null) {
                return new Choice(kit, byKit.get(kit.id()));
            }
            if (!plugin.getConfig().getBoolean("fallback-to-highest", true)) {
                return null;
            }
        }
        return highest(byKit);
    }

    /** Colour code (with & codes) for a tier. */
    public String colorCode(String tier) {
        FileConfiguration cfg = plugin.getConfig();
        String raw = cfg.getString("colors." + tier);
        if (raw == null) {
            raw = cfg.getString("colors." + tier.charAt(2), "&f");
        }
        if (raw.matches("#[0-9a-fA-F]{6}")) {
            StringBuilder sb = new StringBuilder("&x");
            for (char c : raw.substring(1).toCharArray()) {
                sb.append('&').append(c);
            }
            return sb.toString();
        }
        return raw;
    }

    /** Tier text with & colour code, for menus. */
    public String tierAmp(String tier) {
        return colorCode(tier) + tier;
    }

    /** Final output for placeholders: section signs by default. */
    public String legacy(String s) {
        if (plugin.getConfig().getBoolean("output.use-ampersand", false)) {
            return s;
        }
        return s.replace('&', '\u00a7');
    }

    public String coloredTier(String tier) {
        return legacy(tierAmp(tier));
    }

    public String tag(Kit kit, String tier, boolean colored) {
        String fmt = plugin.getConfig().getString("format.tag", "{color}{icon} {tier}");
        String raw = fmt.replace("{color}", colorCode(tier))
                .replace("{icon}", kit.icon())
                .replace("{tier}", tier)
                .replace("{kit}", kit.displayName());
        return colored ? legacy(raw) : STRIP.matcher(raw).replaceAll("");
    }

    /** Nametag / tab prefix: item icon (or glyph) + bold coloured tier. */
    public Component nametag(Choice c) {
        FileConfiguration cfg = plugin.getConfig();
        String fmt = cfg.getString("nametag.format", "{icon} {color}&l{tier} ");
        int idx = fmt.indexOf("{icon}");
        String before = idx < 0 ? fmt : fmt.substring(0, idx);
        String after = idx < 0 ? "" : fmt.substring(idx + "{icon}".length());

        Component icon = null;
        boolean spriteMode = cfg.getString("nametag.icon-mode", "sprite").equalsIgnoreCase("sprite");
        if (spriteMode && c.kit().sprite() != null) {
            try {
                icon = Sprites.icon(cfg.getString("nametag.atlas", "minecraft:items"), c.kit().sprite());
            } catch (Throwable t) {
                icon = null; // server/client API without sprite support: use the glyph
            }
        }
        if (icon == null) {
            icon = plugin.text(colorCode(c.tier()) + c.kit().icon());
        }
        return plugin.text(fill(before, c)).append(icon).append(plugin.text(fill(after, c)));
    }

    private String fill(String s, Choice c) {
        return s.replace("{color}", colorCode(c.tier()))
                .replace("{tier}", c.tier())
                .replace("{kit}", c.kit().displayName());
    }

    public String tag(Choice c, boolean colored) {
        return tag(c.kit(), c.tier(), colored);
    }
}
