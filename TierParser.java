package dev.mcpvptiers;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads kit tiers out of a mcpvp.com response. Returns siteKey -> tier (e.g. "sword" -> "HT3").
 * Two strategies are tried: JSON (embedded or direct) and a text scan of the HTML.
 * Written against the page structure described publicly; if the site changes, adjust here.
 */
final class TierParser {
    private static final Pattern TIER = Pattern.compile("\\b([SLMH]T[1-6])\\b");
    private static final Pattern IMG =
            Pattern.compile("rankings(?:/|%2[Ff]|\\\\/)([a-z0-9_]+)\\.(?:png|webp|svg)", Pattern.CASE_INSENSITIVE);
    private static final Pattern NEXT =
            Pattern.compile("<script[^>]*id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", Pattern.DOTALL);

    private TierParser() {
    }

    static Map<String, String> parse(String body) {
        Map<String, String> out = new LinkedHashMap<>();
        if (body == null || body.isEmpty()) {
            return out;
        }
        String trimmed = body.trim();
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            json(trimmed, out);
        }
        Matcher n = NEXT.matcher(body);
        if (n.find()) {
            json(n.group(1), out);
        }
        fromHtml(body, out);
        return out;
    }

    private static void fromHtml(String body, Map<String, String> out) {
        Matcher m = IMG.matcher(body);
        List<String> keys = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        List<Integer> ends = new ArrayList<>();
        while (m.find()) {
            keys.add(m.group(1).toLowerCase(Locale.ROOT));
            starts.add(m.start());
            ends.add(m.end());
        }
        for (int i = 0; i < keys.size(); i++) {
            int from = ends.get(i);
            int to = Math.min(body.length(), from + 250);
            if (i + 1 < keys.size()) {
                to = Math.min(to, starts.get(i + 1));
            }
            if (from >= to) {
                continue;
            }
            Matcher t = TIER.matcher(body.substring(from, to));
            if (t.find()) {
                out.putIfAbsent(keys.get(i), t.group(1));
            }
        }
    }

    private static void json(String text, Map<String, String> out) {
        try {
            walk(JsonParser.parseString(text), out);
        } catch (Exception ignored) {
            // not valid JSON; the HTML scan will still run
        }
    }

    private static void walk(JsonElement e, Map<String, String> out) {
        if (e == null) {
            return;
        }
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            String tier = Tiers.normalize(str(o, "tier"));
            String kit = firstStr(o, "kit", "gamemode", "kitName", "mode", "id");
            if (tier != null && kit != null) {
                out.putIfAbsent(kit.toLowerCase(Locale.ROOT), tier);
            }
            for (Map.Entry<String, JsonElement> en : o.entrySet()) {
                String key = en.getKey().toLowerCase(Locale.ROOT);
                JsonElement v = en.getValue();
                if (key.equals("kitranks") && v.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> k : v.getAsJsonObject().entrySet()) {
                        if (k.getValue().isJsonPrimitive()) {
                            String t = Tiers.normalize(k.getValue().getAsString());
                            if (t != null) {
                                out.putIfAbsent(k.getKey().toLowerCase(Locale.ROOT), t);
                            }
                        }
                    }
                } else if (key.equals("rankings") && v.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> k : v.getAsJsonObject().entrySet()) {
                        if (k.getValue().isJsonObject()) {
                            String t = Tiers.normalize(str(k.getValue().getAsJsonObject(), "tier"));
                            if (t != null) {
                                out.putIfAbsent(k.getKey().toLowerCase(Locale.ROOT), t);
                            }
                        }
                    }
                }
                walk(v, out);
            }
        } else if (e.isJsonArray()) {
            for (JsonElement x : e.getAsJsonArray()) {
                walk(x, out);
            }
        }
    }

    private static String str(JsonObject o, String key) {
        JsonElement v = o.get(key);
        return v != null && v.isJsonPrimitive() ? v.getAsString() : null;
    }

    private static String firstStr(JsonObject o, String... keys) {
        for (String k : keys) {
            String s = str(o, k);
            if (s != null) {
                return s;
            }
        }
        return null;
    }
}
