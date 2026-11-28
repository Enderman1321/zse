package pl.visualsy.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.visualsy.Config;
import pl.visualsy.Gfx;
import pl.visualsy.HudModule;
import pl.visualsy.Modules;

import java.util.ArrayList;
import java.util.List;

/** Edytor HUD: przeciagaj moduly myszka, scroll = rozmiar, PPM = ukryj. */
public class HudEditorScreen extends Screen {
    private static final int SNAP = 5;

    private final Screen parent;
    private HudModule dragging;
    private int offX, offY;
    private boolean snapV, snapH;

    private record Chip(HudModule m, int x, int y, int w, int h) {}

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Edytor HUD"));
        this.parent = parent;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x55000000);
    }

    @Override
    public void close() {
        Config.save();
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void removed() {
        Config.save();
    }

    private List<Chip> chips() {
        TextRenderer tr = textRenderer;
        List<HudModule> hidden = new ArrayList<>();
        for (HudModule m : Modules.ALL) if (!m.s.enabled) hidden.add(m);
        List<Chip> out = new ArrayList<>();
        int total = 0;
        for (HudModule m : hidden) total += tr.getWidth(m.name) + 14 + 4;
        int x = (width - total + 4) / 2;
        int y = height - 22;
        for (HudModule m : hidden) {
            int w = tr.getWidth(m.name) + 14;
            out.add(new Chip(m, x, y, w, 15));
            x += w + 4;
        }
        return out;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        TextRenderer tr = textRenderer;

        // linie pomocnicze
        if (dragging != null) {
            int c = Gfx.alpha(Gfx.accent() & 0xFFFFFF, 0.6f);
            if (snapV) ctx.fill(width / 2, 0, width / 2 + 1, height, c);
            if (snapH) ctx.fill(0, height / 2, width, height / 2 + 1, c);
        }

        for (HudModule m : Modules.ALL) {
            if (!m.s.enabled) continue;
            m.render(ctx, client);
            boolean hover = m == dragging || (dragging == null && m.hit(client, mx, my));
            int col = hover ? Gfx.accent() : 0x55FFFFFF;
            Gfx.outline(ctx, m.s.x - 1, m.s.y - 1, m.bw(client) + 2, m.bh(client) + 2, col);
            if (hover) {
                String info = m.name + "  " + String.format("%.2fx", m.s.scale);
                int tw = tr.getWidth(info);
                int ty = m.s.y - 12 < 0 ? m.s.y + m.bh(client) + 4 : m.s.y - 12;
                Gfx.roundRect(ctx, m.s.x, ty - 2, tw + 8, 12, 3, 0xDD101018);
                ctx.drawText(tr, info, m.s.x + 4, ty, 0xFFFFFFFF, false);
            }
        }

        String help = "Przeciągnij moduł  •  Scroll: rozmiar  •  PPM: ukryj  •  Esc: wróć";
        int hw = tr.getWidth(help) + 16;
        Gfx.roundRect(ctx, (width - hw) / 2, 6, hw, 16, 5, 0xDD101018);
        ctx.drawText(tr, help, (width - hw) / 2 + 8, 11, 0xFFE8E8F4, false);

        List<Chip> chips = chips();
        if (!chips.isEmpty()) {
            String t = "Ukryte moduły – kliknij, aby pokazać";
            ctx.drawText(tr, t, (width - tr.getWidth(t)) / 2, height - 34, 0xFFA8A8BC, true);
        }
        for (Chip c : chips) {
            boolean hover = mx >= c.x && mx < c.x + c.w && my >= c.y && my < c.y + c.h;
            Gfx.roundRect(ctx, c.x, c.y, c.w, c.h, 6, hover ? Gfx.alpha(Gfx.accent() & 0xFFFFFF, 0.5f) : 0xDD1C1C2C);
            ctx.drawText(tr, c.m.name, c.x + 7, c.y + 4, 0xFFFFFFFF, false);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Chip c : chips()) {
            if (mx >= c.x && mx < c.x + c.w && my >= c.y && my < c.y + c.h) {
                c.m.s.enabled = true;
                c.m.s.x = width / 2 - c.m.bw(client) / 2;
                c.m.s.y = height / 2 - c.m.bh(client) / 2;
                return true;
            }
        }
        for (int i = Modules.ALL.size() - 1; i >= 0; i--) {
            HudModule m = Modules.ALL.get(i);
            if (!m.s.enabled || !m.hit(client, mx, my)) continue;
            if (button == 0) {
                dragging = m;
                offX = (int) mx - m.s.x;
                offY = (int) my - m.s.y;
            } else if (button == 1) {
                m.s.enabled = false;
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging != null && button == 0) {
            int bw = dragging.bw(client), bh = dragging.bh(client);
            int nx = (int) mx - offX;
            int ny = (int) my - offY;
            snapV = false;
            snapH = false;
            if (Math.abs(nx) < SNAP) nx = 0;
            else if (Math.abs(nx + bw - width) < SNAP) nx = width - bw;
            else if (Math.abs(nx + bw / 2 - width / 2) < SNAP) {
                nx = width / 2 - bw / 2;
                snapV = true;
            }
            if (Math.abs(ny) < SNAP) ny = 0;
            else if (Math.abs(ny + bh - height) < SNAP) ny = height - bh;
            else if (Math.abs(ny + bh / 2 - height / 2) < SNAP) {
                ny = height / 2 - bh / 2;
                snapH = true;
            }
            dragging.s.x = nx;
            dragging.s.y = ny;
            dragging.clamp(client);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        snapV = false;
        snapH = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horiz, double vert) {
        for (int i = Modules.ALL.size() - 1; i >= 0; i--) {
            HudModule m = Modules.ALL.get(i);
            if (m.s.enabled && m.hit(client, mx, my)) {
                float ns = m.s.scale + (vert > 0 ? 0.05f : -0.05f);
                m.s.scale = Math.max(0.5f, Math.min(2.5f, Math.round(ns * 20f) / 20f));
                m.clamp(client);
                return true;
            }
        }
        return super.mouseScrolled(mx, my, horiz, vert);
    }
}
