package dev.mcpvptiers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class TierCommand implements CommandExecutor, TabCompleter {
    private final McpvpTiersPlugin plugin;

    public TierCommand(McpvpTiersPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player p) {
                if (!p.hasPermission("mcpvptiers.use")) {
                    p.sendMessage(plugin.message("no-permission"));
                    return true;
                }
                plugin.gui().open(p);
            } else {
                sender.sendMessage(plugin.message("players-only"));
            }
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(plugin.message("players-only"));
                    return true;
                }
                if (!p.hasPermission("mcpvptiers.use")) {
                    p.sendMessage(plugin.message("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(plugin.message("usage"));
                    return true;
                }
                String kitId = args[1].toLowerCase(Locale.ROOT);
                if (kitId.equals(Prefs.HIGHEST)) {
                    plugin.prefs().set(p.getUniqueId(), Prefs.HIGHEST);
                    plugin.nametags().update(p);
                    p.sendMessage(plugin.message("selected-highest"));
                } else {
                    Kit kit = plugin.kits().get(kitId);
                    if (kit == null) {
                        p.sendMessage(plugin.message("unknown-kit", "kit", args[1]));
                    } else {
                        plugin.prefs().set(p.getUniqueId(), kit.id());
                        plugin.nametags().update(p);
                        p.sendMessage(plugin.message("selected", "kit", kit.displayName()));
                    }
                }
            }
            case "check" -> {
                if (!sender.hasPermission("mcpvptiers.admin")) {
                    sender.sendMessage(plugin.message("no-permission"));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(plugin.message("usage"));
                    return true;
                }
                String name = args[1];
                sender.sendMessage(plugin.message("check-start", "player", name));
                plugin.service().fetchNow(name).thenAccept(r ->
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (!r.found()) {
                                sender.sendMessage(plugin.message("check-empty", "player", name));
                                return;
                            }
                            StringBuilder sb = new StringBuilder();
                            r.byKit().forEach((k, t) -> sb.append(k).append("=").append(t).append("  "));
                            sender.sendMessage(plugin.message("check-result", "player", name, "tiers", sb.toString().trim()));
                        }));
            }
            case "reload" -> {
                if (!sender.hasPermission("mcpvptiers.admin")) {
                    sender.sendMessage(plugin.message("no-permission"));
                    return true;
                }
                plugin.reloadAll();
                sender.sendMessage(plugin.message("reloaded"));
            }
            default -> sender.sendMessage(plugin.message("usage"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.add("set");
            if (sender.hasPermission("mcpvptiers.admin")) {
                out.add("check");
                out.add("reload");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            out.add(Prefs.HIGHEST);
            for (Kit k : plugin.kits().all()) {
                out.add(k.id());
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("check")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                out.add(p.getName());
            }
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }
}
