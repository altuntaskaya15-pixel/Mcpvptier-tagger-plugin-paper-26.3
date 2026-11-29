package dev.mcpvptiers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Menu where each player picks which kit tier is shown for them. */
public final class SettingsGui implements Listener {
    private static final class Holder implements InventoryHolder {
        final Map<Integer, String> slots = new HashMap<>();
        Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final McpvpTiersPlugin plugin;

    public SettingsGui(McpvpTiersPlugin plugin) {
        this.plugin = plugin;
    }

    private Component line(String raw) {
        return plugin.text(raw).decoration(TextDecoration.ITALIC, false);
    }

    public void open(Player player) {
        List<Kit> kits = new ArrayList<>(plugin.kits().all());
        int size = Math.max(9, Math.min(54, ((kits.size() + 1 + 8) / 9) * 9));
        Holder holder = new Holder();
        Inventory inv = Bukkit.createInventory(holder, size, plugin.text(plugin.msg("gui-title")));
        holder.inventory = inv;

        TierService.Result result = plugin.service().get(player);
        String selected = plugin.tags().selectedId(player.getUniqueId());

        int slot = 0;
        for (Kit kit : kits) {
            if (slot >= size) {
                break;
            }
            ItemStack item = new ItemStack(kit.material());
            ItemMeta meta = item.getItemMeta();
            meta.displayName(line("&f" + kit.icon() + " " + kit.displayName()));
            List<Component> lore = new ArrayList<>();
            String tier = result == null ? null : result.byKit().get(kit.id());
            if (result == null) {
                lore.add(line(plugin.msg("gui-loading")));
            } else if (tier == null) {
                lore.add(line(plugin.msg("gui-unranked")));
            } else {
                lore.add(line(plugin.msg("gui-tier").replace("{tier}", plugin.tags().tierAmp(tier))));
            }
            if (selected.equals(kit.id())) {
                lore.add(line(plugin.msg("gui-selected")));
                meta.setEnchantmentGlintOverride(true);
            } else {
                lore.add(line(plugin.msg("gui-click")));
            }
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slot, item);
            holder.slots.put(slot, kit.id());
            slot++;
        }

        if (slot < size) {
            ItemStack star = new ItemStack(Material.NETHER_STAR);
            ItemMeta meta = star.getItemMeta();
            meta.displayName(line(plugin.msg("gui-highest-name")));
            List<Component> lore = new ArrayList<>();
            lore.add(line(plugin.msg("gui-highest-lore")));
            if (selected.equals(Prefs.HIGHEST)) {
                lore.add(line(plugin.msg("gui-selected")));
                meta.setEnchantmentGlintOverride(true);
            } else {
                lore.add(line(plugin.msg("gui-click")));
            }
            meta.lore(lore);
            star.setItemMeta(meta);
            inv.setItem(slot, star);
            holder.slots.put(slot, Prefs.HIGHEST);
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (e.getClickedInventory() != e.getInventory()) {
            return;
        }
        String choice = holder.slots.get(e.getSlot());
        if (choice == null) {
            return;
        }
        plugin.prefs().set(player.getUniqueId(), choice);
        if (choice.equals(Prefs.HIGHEST)) {
            player.sendMessage(plugin.message("selected-highest"));
        } else {
            Kit kit = plugin.kits().get(choice);
            player.sendMessage(plugin.message("selected", "kit", kit == null ? choice : kit.displayName()));
        }
        plugin.nametags().update(player);
        Bukkit.getScheduler().runTask(plugin, () -> open(player));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) {
            e.setCancelled(true);
        }
    }
}
