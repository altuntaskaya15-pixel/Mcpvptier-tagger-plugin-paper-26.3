package dev.mcpvptiers;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.object.ObjectContents;

/** Kept in its own class so servers without object-component support (before 1.21.9) can still load the plugin. */
final class Sprites {
    private Sprites() {
    }

    static Component icon(String atlas, String sprite) {
        return Component.object(ObjectContents.sprite(Key.key(atlas), Key.key(sprite))).color(NamedTextColor.WHITE);
    }
}
