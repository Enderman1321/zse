package pl.visualsy;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** Wlasne rysowanie: zaokraglone prostokaty, kolory motywu. */
public final class Gfx {
    private Gfx() {}

    public static int accent() {
        return accentAt(0f);
    }

    public static int accentAt(float offset) {
        float h;
        if (Config.rainbow) {
            h = ((System.currentTimeMillis() % 6000L) / 6000f + offset) % 1f;
        } else {
            h = Config.accentHue;
        }
        return MathHelper.hsvToRgb(h, 0.6f, 1f) | 0xFF000000;
    }

    public static int alpha(int rgb, float a) {
        int al = Math.max(0, Math.min(255, (int) (a * 255f)));
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = (a >> 24) & 255, rr = (a >> 16) & 255, gr = (a >> 8) & 255, br = a & 255;
        int ab = (b >> 24) & 255, rb = (b >> 16) & 255, gb = (b >> 8) & 255, bb = b & 255;
        int oa = (int) (ar + (ab - ar) * t);
        int or = (int) (rr + (rb - rr) * t);
        int og = (int) (gr + (gb - gr) * t);
        int ob = (int) (br + (bb - br) * t);
        return (oa << 24) | (or << 16) | (og << 8) | ob;
    }

    public static void roundRect(DrawContext c, int x, int y, int w, int h, int rad, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.min(rad, Math.min(w, h) / 2);
        if (r <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        c.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Tlo modulu HUD: polprzezroczysty panel + cienka linia akcentu u gory. */
    public static void panel(DrawContext c, int w, int h) {
        roundRect(c, 0, 0, w, h, Config.radius, alpha(0x0E0E18, Config.bgAlpha));
        int r = Math.min(Config.radius, Math.min(w, h) / 2);
        c.fill(r, 0, Math.max(r, w - r), 1, accent());
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y, x + 1, y + h, color);
        c.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Cienka ramka zaokraglonego prostokata (bez rogow, wystarczy dla szklanego wygladu). */
    public static void roundBorder(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        c.fill(x + r, y, x + w - r, y + 1, color);
        c.fill(x + r, y + h - 1, x + w - r, y + h, color);
        c.fill(x, y + r, x + 1, y + h - r, color);
        c.fill(x + w - 1, y + r, x + w, y + h - r, color);
    }
}
