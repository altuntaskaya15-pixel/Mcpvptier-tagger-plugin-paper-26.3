package dev.mcpvptiers;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Shows one tier in front of a player's name (above head, in F5 and in the tab list)
 * using a scoreboard team prefix. Skips players who are already in another team.
 */
public final class Nametags {
    private final McpvpTiersPlugin plugin;

    public Nametags(McpvpTiersPlugin plugin) {
        this.plugin = plugin;
    }

    private String teamName(Player p) {
        return "mt" + p.getUniqueId().toString().replace("-", "").substring(0, 12);
    }

    private Scoreboard board() {
        return Bukkit.getScoreboardManager().getMainScoreboard();
    }

    /** Main thread only. */
    public void update(Player p) {
        if (!plugin.getConfig().getBoolean("nametag.enabled", true)) {
            remove(p);
            return;
        }
        TierService.Result r = plugin.service().peek(p.getUniqueId());
        Tags.Choice c = r == null ? null : plugin.tags().choose(p.getUniqueId(), r.byKit());
        if (c == null) {
            remove(p);
            return;
        }
        Scoreboard sb = board();
        String name = teamName(p);
        Team existing = sb.getEntryTeam(p.getName());
        if (existing != null && !existing.getName().equals(name)) {
            return; // another plugin manages this player's team
        }
        Team team = sb.getTeam(name);
        if (team == null) {
            team = sb.registerNewTeam(name);
        }
        if (!team.hasEntry(p.getName())) {
            team.addEntry(p.getName());
        }
        team.prefix(plugin.tags().nametag(c));
    }

    public void remove(Player p) {
        try {
            Team t = board().getTeam(teamName(p));
            if (t != null) {
                t.unregister();
            }
        } catch (IllegalStateException ignored) {
            // already unregistered
        }
    }

    public void removeAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            remove(p);
        }
    }
}
