package pl.visualsy;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class Features {
    public static final List<Feature> ALL = new ArrayList<>();

    // Aura
    public static final Setting AURA_TARGET = Setting.check("target", "Wokół celu", true);
    public static final Setting AURA_SELF = Setting.check("self", "Wokół mnie", false);
    public static final Setting AURA_COUNT = Setting.slider("count", "Liczba kresek", 2, 10, 5, 0, "");
    public static final Setting AURA_SPEED = Setting.slider("speed", "Prędkość", 0.2, 4, 1.2, 1, "x");
    public static final Setting AURA_RADIUS = Setting.slider("radius", "Promień", 0.4, 1.6, 0.85, 2, "");

    // Trail
    public static final Setting TRAIL_LEN = Setting.slider("len", "Długość", 0.5, 4, 1.6, 1, " s");

    // Chain hat
    public static final Setting HAT_OTHERS = Setting.check("others", "Na innych graczach", true);
    public static final Setting HAT_SIZE = Setting.slider("size", "Rozmiar", 0.6, 1.6, 1.0, 2, "x");

    // Zoom
    public static final Setting ZOOM_LEVEL = Setting.slider("level", "Przybliżenie", 1.5, 10, 4, 1, "x");

    public static Feature AURA, TRAIL, HAT, ZOOM;

    private Features() {}

    public static void init() {
        if (!ALL.isEmpty()) return;
        AURA = new Feature("aura", "Kręcące się kreski", "Obracające się linie wokół gracza.", -1, false)
                .slider(AURA_TARGET).slider(AURA_SELF).slider(AURA_COUNT).slider(AURA_SPEED).slider(AURA_RADIUS);
        TRAIL = new Feature("trail", "Trail", "Świecąca wstęga za Tobą.", -1, false)
                .slider(TRAIL_LEN);
        HAT = new Feature("chainhat", "Chain Hat", "Czapka z łańcuchów nad głową.", -1, false)
                .slider(HAT_OTHERS).slider(HAT_SIZE);
        ZOOM = new Feature("zoom", "Zoom", "Przytrzymaj klawisz, aby przybliżyć.", GLFW.GLFW_KEY_C, true)
                .slider(ZOOM_LEVEL);
        ALL.add(AURA);
        ALL.add(TRAIL);
        ALL.add(HAT);
        ALL.add(ZOOM);
    }
}
