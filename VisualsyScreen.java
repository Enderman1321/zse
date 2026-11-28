package pl.visualsy.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.visualsy.Config;
import pl.visualsy.Feature;
import pl.visualsy.Features;
import pl.visualsy.Gfx;
import pl.visualsy.HudModule;
import pl.visualsy.Keybinds;
import pl.visualsy.Modules;
import pl.visualsy.Setting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

/** Menu Visualsy w stylu "szklanego" panelu: pasek ikon, siatka kart, wyszukiwarka, ustawienia po kliknieciu. */
public class VisualsyScreen extends Screen {
    private enum Tab { EFFECTS, HUD, LOOK }

    private static final int PANEL = 0xD0121713;
    private static final int SIDEBAR = 0x55000000;
    private static final int CARD = 0x22FFFFFF;
    private static final int CARD_HOVER = 0x36FFFFFF;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int DIM = 0xFF9AA39C;
    private static final int CARD_H = 30, PITCH = 34;

    // ------------------------------------------------------------ wpisy (efekty + moduly HUD)
    private interface Entry {
        String name();

        String desc();

        Config.Base st();

        List<Setting> settings();

        HudModule module();
    }

    private static Entry entryOf(Feature f) {
        return new Entry() {
            public String name() { return f.name; }
            public String desc() { return f.desc; }
            public Config.Base st() { return f.s; }
            public List<Setting> settings() { return f.settings; }
            public HudModule module() { return null; }
        };
    }

    private static Entry entryOf(HudModule m) {
        return new Entry() {
            public String name() { return m.name; }
            public String desc() { return m.desc; }
            public Config.Base st() { return m.s; }
            public List<Setting> settings() { return m.settings; }
            public HudModule module() { return m; }
        };
    }

    private final List<Entry> effects = new ArrayList<>();
    private final List<Entry> huds = new ArrayList<>();

    private Tab tab = Tab.EFFECTS;
    private Entry open;
    private Entry listening;
    private String query = "";
    private boolean searchFocus;
    private boolean onlyOn;
    private float scrollCur, scrollTarget;
    private int px, py, pw, ph, cx, cy, cw, ch;
    private final Map<Object, Float> anims = new HashMap<>();
    private final List<Row> rows = new ArrayList<>();
    private Row activeRow;
    private int activeX, activeW;

    public VisualsyScreen() {
        super(Text.literal("Visualsy"));
        for (Feature f : Features.ALL) effects.add(entryOf(f));
        for (HudModule m : Modules.ALL) huds.add(entryOf(m));
    }

    // ------------------------------------------------------------ wiersze strony ustawien
    private abstract class Row {
        final int h;

        Row(int h) {
            this.h = h;
        }

        abstract void render(DrawContext c, TextRenderer tr, int x, int y, int w, int mx, int my);

        boolean click(int x, int y, int w, double mx, double my, int b) {
            return false;
        }

        void drag(int x, int w, double mx) {}
    }

    private final class ToggleRow extends Row {
        final String label;
        final BooleanSupplier get;
        final Consumer<Boolean> set;

        ToggleRow(String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(22);
            this.label = label;
            this.get = get;
            this.set = set;
        }

        @Override
        void render(DrawContext c, TextRenderer tr, int x, int y, int w, int mx, int my) {
            c.drawText(tr, label, x + 8, y + (h - 8) / 2, TEXT, false);
            drawToggle(c, this, x + w - 30, y + 5, get.getAsBoolean());
        }

        @Override
        boolean click(int x, int y, int w, double mx, double my, int b) {
            if (b != 0) return false;
            set.accept(!get.getAsBoolean());
            return true;
        }
    }

    private final class SliderRow extends Row {
        final String label;
        final double min, max;
        final DoubleSupplier get;
        final DoubleConsumer set;
        final Function<Double, String> fmt;

        SliderRow(String label, double min, double max, DoubleSupplier get, DoubleConsumer set,
                  Function<Double, String> fmt) {
            super(30);
            this.label = label;
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.fmt = fmt;
        }

        @Override
        void render(DrawContext c, TextRenderer tr, int x, int y, int w, int mx, int my) {
            double v = get.getAsDouble();
            float f = (float) Math.max(0, Math.min(1, (v - min) / (max - min)));
            c.drawText(tr, label, x + 8, y + 4, TEXT, false);
            String t = fmt.apply(v);
            c.drawText(tr, t, x + w - 8 - tr.getWidth(t), y + 4, DIM, false);
            int bx = x + 8, bw = w - 16, by = y + 18;
            Gfx.roundRect(c, bx, by, bw, 4, 2, 0xFF2A302C);
            Gfx.roundRect(c, bx, by, Math.max(4, (int) (bw * f)), 4, 2, Gfx.accent());
            Gfx.roundRect(c, bx + (int) ((bw - 6) * f), by - 2, 6, 8, 3, 0xFFFFFFFF);
        }

        private void setFrom(int x, int w, double mx) {
            int bx = x + 8, bw = w - 16;
            double f = Math.max(0, Math.min(1, (mx - bx) / bw));
            set.accept(min + f * (max - min));
        }

        @Override
        boolean click(int x, int y, int w, double mx, double my, int b) {
            if (b != 0) return false;
            setFrom(x, w, mx);
            return true;
        }

        @Override
        void drag(int x, int w, double mx) {
            setFrom(x, w, mx);
        }
    }

    private final class ButtonRow extends Row {
        final String label;
        final Runnable action;

        ButtonRow(String label, Runnable action) {
            super(22);
            this.label = label;
            this.action = action;
        }

        @Override
        void render(DrawContext c, TextRenderer tr, int x, int y, int w, int mx, int my) {
            c.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, Gfx.accent(), false);
        }

        @Override
        boolean click(int x, int y, int w, double mx, double my, int b) {
            if (b != 0) return false;
            action.run();
            return true;
        }
    }

    private final class KeyRow extends Row {
        final Entry e;

        KeyRow(Entry e) {
            super(22);
            this.e = e;
        }

        private String label() {
            return listening == e ? "..." : Keybinds.name(e.st().key);
        }

        @Override
        void render(DrawContext c, TextRenderer tr, int x, int y, int w, int mx, int my) {
            c.drawText(tr, "Klawisz", x + 8, y + (h - 8) / 2, TEXT, false);
            String l = label();
            int cwid = Math.max(18, tr.getWidth(l) + 10);
            int chx = x + w - 8 - cwid;
            Gfx.roundRect(c, chx, y + 5, cwid, 12, 5, listening == e ? Gfx.alpha(Gfx.accent() & 0xFFFFFF, 0.45f) : 0x40000000);
            c.drawText(tr, l, chx + (cwid - tr.getWidth(l)) / 2, y + 7, TEXT, false);
        }

        @Override
        boolean click(int x, int y, int w, double mx, double my, int b) {
            if (b != 0) return false;
            listening = listening == e ? null : e;
            return true;
        }
    }

    private void rebuild() {
        rows.clear();
        activeRow = null;
        scrollCur = scrollTarget = 0;
        if (open != null) {
            Entry e = open;
            Config.Base st = e.st();
            rows.add(new ToggleRow("Włączony", () -> st.enabled, v -> st.enabled = v));
            rows.add(new KeyRow(e));
            HudModule m = e.module();
            if (m != null) {
                rows.add(new SliderRow("Rozmiar", 0.5, 2.5, () -> m.s.scale,
                        v -> m.s.scale = Math.round(v * 20.0) / 20f,
                        v -> String.format(Locale.ROOT, "%.2fx", v)));
                rows.add(new ButtonRow("Zresetuj pozycję i rozmiar", m::resetPos));
            }
            for (Setting s : e.settings()) {
                if (s.check) {
                    rows.add(new ToggleRow(s.label, () -> st.flag(s), v -> st.put(s, v ? 1 : 0)));
                } else {
                    double pow = Math.pow(10, s.dec);
                    rows.add(new SliderRow(s.label, s.min, s.max, () -> st.num(s),
                            v -> st.put(s, Math.round(v * pow) / pow), s::fmt));
                }
            }
        } else if (tab == Tab.LOOK) {
            rows.add(new SliderRow("Kolor akcentu", 0, 1, () -> Config.accentHue,
                    v -> Config.accentHue = (float) v, v -> ((int) (v * 360)) + "°"));
            rows.add(new ToggleRow("Tęczowy kolor", () -> Config.rainbow, v -> Config.rainbow = v));
            rows.add(new SliderRow("Przezroczystość tła HUD", 0, 1, () -> Config.bgAlpha,
                    v -> Config.bgAlpha = (float) v, v -> ((int) Math.round(v * 100)) + "%"));
            rows.add(new SliderRow("Zaokrąglenie rogów HUD", 0, 8, () -> Config.radius,
                    v -> Config.radius = (int) Math.round(v), v -> String.valueOf((int) Math.round(v))));
            rows.add(new ToggleRow("HUD włączony", () -> Config.hudEnabled, v -> Config.hudEnabled = v));
            rows.add(new ButtonRow("Edytuj układ HUD", () -> client.setScreen(new HudEditorScreen(this))));
        }
    }

    // ------------------------------------------------------------ lista kart
    private List<Entry> visibleEntries() {
        List<Entry> src = new ArrayList<>();
        boolean searching = !query.isEmpty();
        if (searching || tab == Tab.EFFECTS) src.addAll(effects);
        if (searching || tab == Tab.HUD) src.addAll(huds);
        String q = query.toLowerCase(Locale.ROOT);
        List<Entry> out = new ArrayList<>();
        for (Entry e : src) {
            if (onlyOn && !e.st().enabled) continue;
            if (searching && !e.name().toLowerCase(Locale.ROOT).contains(q)
                    && !e.desc().toLowerCase(Locale.ROOT).contains(q)) continue;
            out.add(e);
        }
        return out;
    }

    private boolean showingCards() {
        return open == null && (tab != Tab.LOOK || !query.isEmpty());
    }

    private int colW() {
        return (cw - 10) / 2;
    }

    private int cardX(int idx) {
        return cx + (idx % 2) * (colW() + 4);
    }

    private int cardY(int idx) {
        return cy + 2 + (idx / 2) * PITCH - Math.round(scrollCur);
    }

    private int rowsWidth() {
        return Math.min(cw - 12, 360);
    }

    // ------------------------------------------------------------ uklad
    @Override
    protected void init() {
        pw = Math.min(480, width - 16);
        ph = Math.min(270, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx = px + 38;
        cy = py + 36;
        cw = pw - 46;
        ch = ph - 44;
        rebuild();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta); // rozmycie tla + przyciemnienie
    }

    // ------------------------------------------------------------ rysowanie elementow
    private float anim(Object key, boolean on) {
        float target = on ? 1f : 0f;
        float a = anims.getOrDefault(key, target);
        a += (target - a) * 0.3f;
        if (Math.abs(target - a) < 0.02f) a = target;
        anims.put(key, a);
        return a;
    }

    private void drawToggle(DrawContext c, Object key, int x, int y, boolean on) {
        float a = anim(key, on);
        int tw = 22, th = 12;
        Gfx.roundRect(c, x, y, tw, th, 6, Gfx.lerp(0xFF3A403C, 0xFFF2F2F2, a));
        int kx = x + 2 + Math.round(a * (tw - th));
        Gfx.roundRect(c, kx, y + 2, th - 4, th - 4, 4, Gfx.lerp(0xFFB9BFBB, 0xFF151816, a));
    }

    private static void chevron(DrawContext c, int x, int y, int color) {
        int[] dx = {0, 1, 2, 1, 0};
        for (int i = 0; i < 5; i++) c.fill(x + dx[i], y + i, x + dx[i] + 1, y + i + 1, color);
    }

    private static void cardIcon(DrawContext c, int x, int y, int color) {
        Gfx.roundRect(c, x + 4, y, 4, 4, 2, color);
        Gfx.roundRect(c, x + 4, y + 8, 4, 4, 2, color);
        Gfx.roundRect(c, x, y + 4, 4, 4, 2, color);
        Gfx.roundRect(c, x + 8, y + 4, 4, 4, 2, color);
    }

    private static void tabIcon(DrawContext c, int kind, int x, int y, int color) {
        switch (kind) {
            case 0 -> { // iskra
                c.fill(x + 5, y, x + 7, y + 12, color);
                c.fill(x, y + 5, x + 12, y + 7, color);
                c.fill(x + 2, y + 2, x + 4, y + 4, color);
                c.fill(x + 8, y + 2, x + 10, y + 4, color);
                c.fill(x + 2, y + 8, x + 4, y + 10, color);
                c.fill(x + 8, y + 8, x + 10, y + 10, color);
            }
            case 1 -> { // uklad HUD
                Gfx.outline(c, x, y + 1, 12, 10, color);
                c.fill(x + 2, y + 3, x + 10, y + 4, color);
                c.fill(x + 2, y + 6, x + 6, y + 9, color);
            }
            case 2 -> { // paleta
                Gfx.roundRect(c, x, y + 1, 5, 5, 2, color);
                Gfx.roundRect(c, x + 7, y + 1, 5, 5, 2, color);
                Gfx.roundRect(c, x + 3, y + 7, 6, 5, 2, color);
            }
            default -> { // zebatka
                Gfx.roundRect(c, x + 1, y + 1, 10, 10, 5, color);
                Gfx.roundRect(c, x + 4, y + 4, 4, 4, 2, 0xFF151816);
                c.fill(x + 5, y, x + 7, y + 2, color);
                c.fill(x + 5, y + 10, x + 7, y + 12, color);
                c.fill(x, y + 5, x + 2, y + 7, color);
                c.fill(x + 10, y + 5, x + 12, y + 7, color);
            }
        }
    }

    private int[] tabRect(int i) {
        return new int[]{px + 4, py + 38 + i * 26, 26, 24};
    }

    private int[] editorRect() {
        return new int[]{px + 4, py + ph - 30, 26, 24};
    }

    private int[] closeRect() {
        return new int[]{px + pw - 26, py + 8, 18, 18};
    }

    private int[] starRect() {
        return new int[]{px + pw - 48, py + 8, 18, 18};
    }

    private int[] searchRect() {
        return new int[]{px + pw - 48 - 6 - 118, py + 8, 118, 18};
    }

    private int[] backRect() {
        return new int[]{cx, py + 8, 70, 18};
    }

    private int[] toggleRect(int x, int y) {
        return new int[]{x + colW() - 30, y + 9, 22, 12};
    }

    private int[] chevRect(int x, int y) {
        return new int[]{x + colW() - 48, y + 8, 14, 14};
    }

    private int[] chipRect(int x, int y, String label) {
        int w = Math.max(16, textRenderer.getWidth(label) + 8);
        return new int[]{x + colW() - 54 - w, y + 9, w, 12};
    }

    private static boolean in(int[] r, double mx, double my) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    // ------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        TextRenderer tr = textRenderer;

        scrollCur += (scrollTarget - scrollCur) * 0.35f;
        if (Math.abs(scrollTarget - scrollCur) < 0.4f) scrollCur = scrollTarget;

        // szklany panel
        Gfx.roundRect(ctx, px, py, pw, ph, 10, PANEL);
        Gfx.roundBorder(ctx, px, py, pw, ph, 10, 0x30FFFFFF);
        Gfx.roundRect(ctx, px + 4, py + 4, 26, ph - 8, 8, SIDEBAR);

        // logo + zakladki
        ctx.drawText(tr, "V", px + 14, py + 12, Gfx.accent(), false);
        ctx.drawText(tr, "V", px + 15, py + 12, Gfx.accent(), false);
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            int[] r = tabRect(i);
            boolean sel = tab == tabs[i] && query.isEmpty();
            boolean hov = in(r, mx, my);
            if (sel) Gfx.roundRect(ctx, r[0] + 2, r[1], r[2] - 4, r[3], 6, 0x30FFFFFF);
            else if (hov) Gfx.roundRect(ctx, r[0] + 2, r[1], r[2] - 4, r[3], 6, 0x18FFFFFF);
            tabIcon(ctx, i, r[0] + 7, r[1] + 6, sel ? 0xFFFFFFFF : 0xFF9AA39C);
        }
        int[] er = editorRect();
        if (in(er, mx, my)) Gfx.roundRect(ctx, er[0] + 2, er[1], er[2] - 4, er[3], 6, 0x18FFFFFF);
        tabIcon(ctx, 3, er[0] + 7, er[1] + 6, 0xFF9AA39C);

        // naglowek
        List<Entry> list = visibleEntries();
        if (open != null) {
            int[] br = backRect();
            boolean hov = in(br, mx, my);
            chevronLeft(ctx, cx + 2, py + 13, hov ? 0xFFFFFFFF : DIM);
            ctx.drawText(tr, open.name(), cx + 12, py + 14, TEXT, false);
        } else {
            String title = !query.isEmpty() ? "Wyniki" : switch (tab) {
                case EFFECTS -> "Efekty";
                case HUD -> "HUD";
                case LOOK -> "Wygląd";
            };
            ctx.drawText(tr, title, cx + 2, py + 14, TEXT, true);
            if (showingCards()) {
                int on = 0;
                for (Entry e : list) if (e.st().enabled) on++;
                String cnt = on + "/" + list.size();
                int tw = tr.getWidth(cnt) + 10;
                int tx = cx + 2 + tr.getWidth(title) + 8;
                Gfx.roundRect(ctx, tx, py + 11, tw, 13, 6, 0x30FFFFFF);
                ctx.drawText(tr, cnt, tx + 5, py + 14, DIM, false);
            }
        }

        // wyszukiwarka
        int[] sr = searchRect();
        Gfx.roundRect(ctx, sr[0], sr[1], sr[2], sr[3], 9, searchFocus ? 0x55000000 : 0x40000000);
        if (searchFocus) Gfx.roundBorder(ctx, sr[0], sr[1], sr[2], sr[3], 9, Gfx.alpha(Gfx.accent() & 0xFFFFFF, 0.6f));
        if (query.isEmpty()) {
            ctx.drawText(tr, "Szukaj", sr[0] + 8, sr[1] + 5, DIM, false);
        } else {
            boolean caret = searchFocus && (System.currentTimeMillis() / 500) % 2 == 0;
            ctx.drawText(tr, query + (caret ? "_" : ""), sr[0] + 8, sr[1] + 5, TEXT, false);
        }
        Gfx.roundRect(ctx, sr[0] + sr[2] - 24, sr[1] + 4, 20, 10, 4, 0x30FFFFFF);
        ctx.drawText(tr, "Tab", sr[0] + sr[2] - 21, sr[1] + 5, DIM, false);

        int[] st = starRect();
        Gfx.roundRect(ctx, st[0], st[1], st[2], st[3], 9, onlyOn ? Gfx.alpha(Gfx.accent() & 0xFFFFFF, 0.55f) : in(st, mx, my) ? 0x50000000 : 0x40000000);
        ctx.drawText(tr, "★", st[0] + 5, st[1] + 5, onlyOn ? 0xFFFFFFFF : DIM, false);
        int[] cr = closeRect();
        Gfx.roundRect(ctx, cr[0], cr[1], cr[2], cr[3], 9, in(cr, mx, my) ? 0x60FF5555 : 0x40000000);
        ctx.drawText(tr, "×", cr[0] + 6, cr[1] + 5, TEXT, false);

        // tresc
        ctx.enableScissor(cx - 2, cy, cx + cw + 2, cy + ch);
        if (showingCards()) renderCards(ctx, tr, mx, my, list);
        else renderRows(ctx, tr, mx, my);
        ctx.disableScissor();

        String hint = listening != null ? "Wciśnij klawisz (Esc = usuń)" : "Prawy Shift – zamknij";
        ctx.drawText(tr, hint, px + pw - 10 - tr.getWidth(hint), py + ph - 11, 0xFF6C746E, false);
    }

    private static void chevronLeft(DrawContext c, int x, int y, int color) {
        int[] dx = {2, 1, 0, 1, 2};
        for (int i = 0; i < 5; i++) c.fill(x + dx[i], y + i, x + dx[i] + 1, y + i + 1, color);
    }

    private void renderCards(DrawContext ctx, TextRenderer tr, int mx, int my, List<Entry> list) {
        int total = (list.size() + 1) / 2 * PITCH;
        float maxScroll = Math.max(0, total - ch + 2);
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
        scrollCur = Math.max(0, Math.min(scrollCur, maxScroll));

        if (list.isEmpty()) {
            String t = onlyOn ? "Nic nie jest włączone." : "Brak wyników.";
            ctx.drawText(tr, t, cx + (cw - tr.getWidth(t)) / 2, cy + 40, DIM, false);
        }
        for (int i = 0; i < list.size(); i++) {
            Entry e = list.get(i);
            int x = cardX(i), y = cardY(i);
            if (y + CARD_H < cy || y > cy + ch) continue;
            boolean hov = mx >= x && mx < x + colW() && my >= y && my < y + CARD_H && my >= cy && my < cy + ch;
            Gfx.roundRect(ctx, x, y, colW(), CARD_H, 7, hov ? CARD_HOVER : CARD);
            boolean on = e.st().enabled;
            cardIcon(ctx, x + 9, y + 9, on ? 0xFFFFFFFF : 0xFFC9CFCB);
            ctx.drawText(tr, tr.trimToWidth(e.name(), colW() - 104), x + 28, y + 7, TEXT, false);
            ctx.drawText(tr, tr.trimToWidth(e.desc(), colW() - 104), x + 28, y + 18, DIM, false);

            String kl = listening == e ? "..." : Keybinds.name(e.st().key);
            int[] chip = chipRect(x, y, kl);
            Gfx.roundRect(ctx, chip[0], chip[1], chip[2], chip[3], 5,
                    listening == e ? Gfx.alpha(Gfx.accent() & 0xFFFFFF, 0.45f) : 0x40000000);
            ctx.drawText(tr, kl, chip[0] + (chip[2] - tr.getWidth(kl)) / 2, chip[1] + 2, TEXT, false);

            int[] cv = chevRect(x, y);
            chevron(ctx, cv[0] + 5, cv[1] + 4, hov ? 0xFFFFFFFF : DIM);
            int[] tg = toggleRect(x, y);
            drawToggle(ctx, e.st(), tg[0], tg[1], on);
        }
        if (total > ch) {
            int th = Math.max(14, (int) (ch * (float) ch / total));
            int ty = cy + (int) ((ch - th) * (scrollCur / maxScroll));
            Gfx.roundRect(ctx, cx + cw - 3, ty, 2, th, 1, 0x66FFFFFF);
        }
    }

    private void renderRows(DrawContext ctx, TextRenderer tr, int mx, int my) {
        int rw = rowsWidth();
        int total = 0;
        for (Row r : rows) total += r.h + 4;
        float maxScroll = Math.max(0, total - ch + 2);
        scrollTarget = Math.max(0, Math.min(scrollTarget, maxScroll));
        scrollCur = Math.max(0, Math.min(scrollCur, maxScroll));
        int y = cy + 2 - Math.round(scrollCur);
        for (Row r : rows) {
            boolean hov = mx >= cx && mx < cx + rw && my >= y && my < y + r.h && my >= cy && my < cy + ch;
            Gfx.roundRect(ctx, cx, y, rw, r.h, 6, hov ? CARD_HOVER : CARD);
            r.render(ctx, tr, cx, y, rw, mx, my);
            y += r.h + 4;
        }
    }

    // ------------------------------------------------------------ wejscie
    private void select(Tab t) {
        tab = t;
        open = null;
        query = "";
        listening = null;
        rebuild();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (listening != null) {
            listening = null;
            return true;
        }
        if (in(closeRect(), mx, my)) {
            close();
            return true;
        }
        if (in(starRect(), mx, my)) {
            onlyOn = !onlyOn;
            scrollTarget = scrollCur = 0;
            return true;
        }
        searchFocus = in(searchRect(), mx, my);
        if (searchFocus) return true;

        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            if (in(tabRect(i), mx, my)) {
                select(tabs[i]);
                return true;
            }
        }
        if (in(editorRect(), mx, my)) {
            client.setScreen(new HudEditorScreen(this));
            return true;
        }
        if (open != null && in(backRect(), mx, my)) {
            open = null;
            rebuild();
            return true;
        }
        if (my < cy || my >= cy + ch) return super.mouseClicked(mx, my, button);

        if (showingCards()) {
            List<Entry> list = visibleEntries();
            for (int i = 0; i < list.size(); i++) {
                Entry e = list.get(i);
                int x = cardX(i), y = cardY(i);
                if (!(mx >= x && mx < x + colW() && my >= y && my < y + CARD_H)) continue;
                String kl = Keybinds.name(e.st().key);
                if (in(toggleRect(x, y), mx, my) || button == 1) {
                    e.st().enabled = !e.st().enabled;
                } else if (in(chipRect(x, y, kl), mx, my)) {
                    listening = e;
                } else if (button == 0) {
                    open = e;
                    rebuild();
                }
                return true;
            }
        } else {
            int rw = rowsWidth();
            int y = cy + 2 - Math.round(scrollCur);
            for (Row r : rows) {
                if (mx >= cx && mx < cx + rw && my >= y && my < y + r.h) {
                    if (r.click(cx, y, rw, mx, my, button)) {
                        if (button == 0) {
                            activeRow = r;
                            activeX = cx;
                            activeW = rw;
                        }
                        return true;
                    }
                }
                y += r.h + 4;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (activeRow != null && button == 0) {
            activeRow.drag(activeX, activeW, mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        activeRow = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horiz, double vert) {
        scrollTarget -= (float) vert * 24f;
        if (scrollTarget < 0) scrollTarget = 0;
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocus && chr >= 32 && query.length() < 14) {
            query += chr;
            open = null;
            scrollTarget = scrollCur = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_BACKSPACE
                    || keyCode == GLFW.GLFW_KEY_DELETE) {
                listening.st().key = -1;
            } else {
                listening.st().key = keyCode;
            }
            listening = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_TAB) {
            searchFocus = !searchFocus;
            return true;
        }
        if (searchFocus) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
                scrollTarget = scrollCur = 0;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                if (!query.isEmpty()) query = "";
                else searchFocus = false;
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
                close();
                return true;
            }
            return true; // reszta klawiszy trafia do pola wyszukiwania
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && open != null) {
            open = null;
            rebuild();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        Config.save();
    }
}
