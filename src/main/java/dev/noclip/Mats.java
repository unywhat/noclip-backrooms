package dev.noclip;

import com.google.gson.*;
import java.io.*;
import java.util.*;

/** The materials, read from the list that tools/make_materials.py writes. The number of a material is its place in the list + 1. */
public final class Mats {
    public record Mat(int id, String name, float tile, float bump, float gloss, float wet, float[] avg, float rough, float[] skirt, float[] light, String sound) {}
    public static final List<Mat> ALL = new ArrayList<>();
    private static final Map<String, Mat> BY = new HashMap<>();
    static JsonArray json(String file) { try (Reader r = new InputStreamReader(Mats.class.getResourceAsStream("/" + file))) { return JsonParser.parseReader(r).getAsJsonArray(); } catch (IOException e) { throw new UncheckedIOException(e); } }
    static float[] floats(JsonElement e) { JsonArray a = e.getAsJsonArray(); float[] f = new float[a.size()]; for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat(); return f; }
    static float num(JsonObject o, String k, float d) { return o.has(k) ? o.get(k).getAsFloat() : d; }
    static {
        for (JsonElement e : json("noclip_materials.json")) {
            JsonObject o = e.getAsJsonObject(); String sk = o.has("skirt") ? o.get("skirt").getAsString() : ""; float[] s = null; if (sk.length() == 6) { int c = Integer.parseInt(sk, 16); s = new float[]{(c >> 16) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F}; }
            Mat m = new Mat(ALL.size() + 1, o.get("id").getAsString(), num(o, "tile", 2), num(o, "nrm", 1), num(o, "gloss", 0), num(o, "wet", 0), floats(o.get("avg")), num(o, "rough", .8F), s, o.has("light") ? floats(o.get("light")) : null, o.get("sound").getAsString());
            ALL.add(m); BY.put(m.name, m);
        }
    }
    public static Mat get(String n) { Mat m = BY.get(n); if (m == null) throw new IllegalArgumentException("no material " + n); return m; }
}
