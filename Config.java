package pl.visualsy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ustawienia zapisywane w config/visualsy.json */
public final class Config {
    /** Wspolne pola modulu HUD i efektu. */
    public static class Base {
        public boolean enabled = false;
        public int key = -1;
        public Map<String, Double> v = new LinkedHashMap<>();

        public double num(Setting s) {
            Double d = v.get(s.id);
            return d == null ? s.def : d;
        }

        public boolean flag(Setting s) {
            return num(s) != 0;
        }

        public void put(Setting s, double val) {
            v.put(s.id, val);
        }
    }

    public static final class ModuleState extends Base {
        public int x;
        public int y;
        public float scale = 1f;

        public ModuleState() {
            enabled = true;
        }
    }

    public static final class FeatureState extends Base {
    }

    static final class Data {
        boolean hudEnabled = true;
        float accentHue = 0.75f;
        boolean rainbow = false;
        float bgAlpha = 0.55f;
        int radius = 3;
        Map<String, ModuleState> modules = new LinkedHashMap<>();
        Map<String, FeatureState> features = new LinkedHashMap<>();
    }

    public static boolean hudEnabled = true;
    public static float accentHue = 0.75f;
    public static boolean rainbow = false;
    public static float bgAlpha = 0.55f;
    public static int radius = 3;
    public static Map<String, ModuleState> modules = new LinkedHashMap<>();
    public static Map<String, FeatureState> features = new LinkedHashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Config() {}

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("visualsy.json");
    }

    public static void load() {
        try {
            Path p = path();
            if (!Files.exists(p)) return;
            try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                Data d = GSON.fromJson(r, Data.class);
                if (d == null) return;
                hudEnabled = d.hudEnabled;
                accentHue = d.accentHue;
                rainbow = d.rainbow;
                bgAlpha = d.bgAlpha;
                radius = d.radius;
                if (d.modules != null) modules = d.modules;
                if (d.features != null) features = d.features;
            }
        } catch (Exception e) {
            System.err.println("[Visualsy] Nie udalo sie wczytac configu: " + e);
        }
    }

    public static void save() {
        try {
            Data d = new Data();
            d.hudEnabled = hudEnabled;
            d.accentHue = accentHue;
            d.rainbow = rainbow;
            d.bgAlpha = bgAlpha;
            d.radius = radius;
            d.modules = modules;
            d.features = features;
            try (Writer w = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
                GSON.toJson(d, w);
            }
        } catch (Exception e) {
            System.err.println("[Visualsy] Nie udalo sie zapisac configu: " + e);
        }
    }

    public static ModuleState state(String id, int defX, int defY) {
        return modules.computeIfAbsent(id, k -> {
            ModuleState s = new ModuleState();
            s.x = defX;
            s.y = defY;
            return s;
        });
    }

    public static FeatureState feature(String id, int defKey) {
        return features.computeIfAbsent(id, k -> {
            FeatureState s = new FeatureState();
            s.key = defKey;
            return s;
        });
    }
}
