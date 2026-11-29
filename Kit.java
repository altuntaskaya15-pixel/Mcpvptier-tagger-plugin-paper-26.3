package dev.mcpvptiers;

import java.util.List;
import org.bukkit.Material;

public record Kit(String id, String displayName, String icon, String sprite, Material material, List<String> siteKeys) {
}
