package pl.visualsy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.util.HashMap;
import java.util.Map;

/** Wlasne klawisze modulow i efektow (chip w menu: klik, potem klawisz). */
public final class Keybinds {
    private static final Map<Object, Boolean> PREV = new HashMap<>();

    private Keybinds() {}

    public static void tick(MinecraftClient mc) {
        boolean free = mc.currentScreen == null && mc.player != null;
        long win = mc.getWindow().getHandle();
        Zoom.holding = false;
        for (Feature f : Features.ALL) {
            boolean down = free && f.s.key >= 0 && InputUtil.isKeyPressed(win, f.s.key);
            boolean was = PREV.getOrDefault(f, false);
            PREV.put(f, down);
            if (f.hold) {
                if (f == Features.ZOOM) Zoom.holding = down;
            } else if (down && !was) {
                f.s.enabled = !f.s.enabled;
            }
        }
        for (HudModule m : Modules.ALL) {
            boolean down = free && m.s.key >= 0 && InputUtil.isKeyPressed(win, m.s.key);
            boolean was = PREV.getOrDefault(m, false);
            PREV.put(m, down);
            if (down && !was) m.s.enabled = !m.s.enabled;
        }
    }

    public static String name(int key) {
        if (key < 0) return "-";
        if ((key >= 'A' && key <= 'Z') || (key >= '0' && key <= '9')) return String.valueOf((char) key);
        if (key >= 290 && key <= 301) return "F" + (key - 289);
        return switch (key) {
            case 32 -> "Spc";
            case 256 -> "Esc";
            case 257 -> "Ent";
            case 258 -> "Tab";
            case 259 -> "Bsp";
            case 262 -> "→";
            case 263 -> "←";
            case 264 -> "↓";
            case 265 -> "↑";
            case 340 -> "LSh";
            case 344 -> "RSh";
            case 341 -> "LCt";
            case 345 -> "RCt";
            case 342 -> "LAl";
            case 346 -> "RAl";
            case 96 -> "`";
            case 45 -> "-";
            case 61 -> "=";
            case 91 -> "[";
            case 93 -> "]";
            case 59 -> ";";
            case 39 -> "'";
            case 44 -> ",";
            case 46 -> ".";
            case 47 -> "/";
            case 92 -> "\\";
            default -> "K" + key;
        };
    }
}
