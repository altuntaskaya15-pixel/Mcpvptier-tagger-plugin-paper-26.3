package dev.mcpvptiers;

import java.util.Locale;
import java.util.Map;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/**
 * Placeholders (identifier "mcpvp"):
 *  %mcpvp_tag%            selected kit: coloured icon + tier
 *  %mcpvp_tag_plain%      same, no colours
 *  %mcpvp_tier%           selected kit tier text (HT3)
 *  %mcpvp_tier_colored%   tier text with colour
 *  %mcpvp_icon%           selected kit icon
 *  %mcpvp_kit%            selected kit name
 *  %mcpvp_highest%        highest tier text
 *  %mcpvp_highest_tag%    highest tier with icon
 *  %mcpvp_sword%          tier of a specific kit (any kit id)
 *  %mcpvp_sword_tag%      coloured icon + tier of a specific kit
 */
public final class McpvpExpansion extends PlaceholderExpansion {
    private final McpvpTiersPlugin plugin;

    public McpvpExpansion(McpvpTiersPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "mcpvp";
    }

    @Override
    public String getAuthor() {
        return "McpvpTiers";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null) {
            return "";
        }
        String p = params.toLowerCase(Locale.ROOT);
        TierService.Result r = plugin.service().get(player);
        Map<String, String> byKit = r == null ? Map.of() : r.byKit();
        Tags tags = plugin.tags();
        String none = plugin.getConfig().getString("placeholders.unranked", "");

        boolean tagSuffix = p.endsWith("_tag");
        String base = tagSuffix ? p.substring(0, p.length() - 4) : p;
        Kit direct = plugin.kits().get(base);
        if (direct != null) {
            String tier = byKit.get(direct.id());
            if (tier == null) {
                return none;
            }
            return tagSuffix ? tags.tag(direct, tier, true) : tier;
        }

        if (p.equals("highest") || p.equals("highest_tag")) {
            Tags.Choice h = tags.highest(byKit);
            if (h == null) {
                return none;
            }
            return p.equals("highest") ? h.tier() : tags.tag(h, true);
        }

        Tags.Choice c = tags.choose(player.getUniqueId(), byKit);
        if (c == null) {
            return none;
        }
        switch (p) {
            case "tag":
                return tags.tag(c, true);
            case "tag_plain":
                return tags.tag(c, false);
            case "tier":
                return c.tier();
            case "tier_colored":
                return tags.coloredTier(c.tier());
            case "icon":
                return c.kit().icon();
            case "kit":
                return c.kit().displayName();
            default:
                return null;
        }
    }
}
