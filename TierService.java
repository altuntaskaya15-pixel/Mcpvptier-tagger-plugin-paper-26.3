package dev.mcpvptiers;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;

/** Fetches and caches tiers. Never blocks the main thread: callers get cached data or null. */
public final class TierService {
    public record Result(Map<String, String> byKit, long expiresAt, boolean found) {
        public boolean expired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }

    private final McpvpTiersPlugin plugin;
    private final Map<UUID, Result> cache = new ConcurrentHashMap<>();
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "McpvpTiers-Fetch");
        t.setDaemon(true);
        return t;
    });
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public TierService(McpvpTiersPlugin plugin) {
        this.plugin = plugin;
    }

    /** Cached result (possibly stale or null). Starts a background refresh when needed. */
    public Result get(OfflinePlayer player) {
        UUID id = player.getUniqueId();
        Result r = cache.get(id);
        if (r == null || r.expired()) {
            ensure(id, player.getName());
        }
        return r;
    }

    /** Cached result without triggering a fetch. */
    public Result peek(UUID id) {
        return cache.get(id);
    }

    public void ensure(UUID id, String name) {
        if (name == null) {
            return;
        }
        Result r = cache.get(id);
        if (r != null && !r.expired()) {
            return;
        }
        if (!inFlight.add(id)) {
            return;
        }
        try {
            executor.execute(() -> {
                try {
                    cache.put(id, fetch(name));
                    refreshNametag(id);
                } finally {
                    inFlight.remove(id);
                }
                pause();
            });
        } catch (RejectedExecutionException e) {
            inFlight.remove(id);
        }
    }

    /** Fetches by name right now (used by /mcpvptier check). Not cached. */
    public CompletableFuture<Result> fetchNow(String name) {
        return CompletableFuture.supplyAsync(() -> {
            Result r = fetch(name);
            pause();
            return r;
        }, executor);
    }

    public void forget(UUID id) {
        cache.remove(id);
    }

    public void clear() {
        cache.clear();
    }

    public void shutdown() {
        executor.shutdownNow();
    }

    private void refreshNametag(UUID id) {
        try {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                org.bukkit.entity.Player p = plugin.getServer().getPlayer(id);
                if (p != null) {
                    plugin.nametags().update(p);
                }
            });
        } catch (Exception ignored) {
            // plugin is shutting down
        }
    }

    private void pause() {
        long ms = plugin.getConfig().getLong("api.request-delay-ms", 300);
        try {
            Thread.sleep(Math.max(0, ms));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private Result fetch(String name) {
        long now = System.currentTimeMillis();
        FileConfiguration cfg = plugin.getConfig();
        long okTtl = cfg.getLong("cache.minutes", 60) * 60_000L;
        long negTtl = cfg.getLong("cache.unranked-minutes", 30) * 60_000L;
        long errTtl = cfg.getLong("cache.error-minutes", 3) * 60_000L;
        boolean debug = cfg.getBoolean("debug", false);
        try {
            String url = cfg.getString("api.url", "https://www.mcpvp.com/profile/{name}")
                    .replace("{name}", URLEncoder.encode(name, StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(cfg.getLong("api.timeout-seconds", 10)))
                    .header("User-Agent", "McpvpTiers-PaperPlugin/1.0")
                    .header("Accept", "text/html,application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status == 404) {
                return new Result(Map.of(), now + negTtl, false);
            }
            if (status != 200) {
                plugin.getLogger().warning("mcpvp.com returned HTTP " + status + " for " + name);
                return new Result(Map.of(), now + errTtl, false);
            }
            Map<String, String> site = TierParser.parse(response.body());
            Map<String, String> byKit = new LinkedHashMap<>();
            for (Kit kit : plugin.kits().all()) {
                for (String key : kit.siteKeys()) {
                    String tier = site.get(key);
                    if (tier != null) {
                        byKit.put(kit.id(), tier);
                        break;
                    }
                }
            }
            if (debug) {
                plugin.getLogger().info("[debug] " + name + " site=" + site + " kits=" + byKit);
            }
            if (byKit.isEmpty()) {
                return new Result(Map.of(), now + negTtl, false);
            }
            return new Result(byKit, now + okTtl, true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Result(Map.of(), now + errTtl, false);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not fetch tiers for " + name + ": " + e);
            return new Result(Map.of(), now + errTtl, false);
        }
    }
}
