package pl.visualsy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public abstract class HudModule {
    public final String id;
    public final String name;
    public final Config.ModuleState s;
    public final int defX, defY;
    public String desc = "";
    public final List<Setting> settings = new ArrayList<>();

    protected HudModule(String id, String name, int defX, int defY) {
        this.id = id;
        this.name = name;
        this.defX = defX;
        this.defY = defY;
        this.s = Config.state(id, defX, defY);
    }

    /** Szerokosc w pikselach GUI przy skali 1. */
    public abstract int w(TextRenderer tr, MinecraftClient mc);

    public abstract int h(TextRenderer tr, MinecraftClient mc);

    /** Rysuje zawartosc w lokalnych wspolrzednych (0,0 = lewy gorny rog modulu). */
    protected abstract void draw(DrawContext ctx, TextRenderer tr, MinecraftClient mc);

    public HudModule d(String text) {
        this.desc = text;
        return this;
    }

    /** Czy modul ma sie teraz rysowac (np. celownik na graczu). */
    public boolean visible(MinecraftClient mc) {
        return true;
    }

    public boolean hasPanel() {
        return true;
    }

    public int bw(MinecraftClient mc) {
        return Math.max(1, Math.round(w(mc.textRenderer, mc) * s.scale));
    }

    public int bh(MinecraftClient mc) {
        return Math.max(1, Math.round(h(mc.textRenderer, mc) * s.scale));
    }

    public boolean hit(MinecraftClient mc, double mx, double my) {
        return mx >= s.x && mx < s.x + bw(mc) && my >= s.y && my < s.y + bh(mc);
    }

    public void clamp(MinecraftClient mc) {
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        s.x = Math.max(0, Math.min(s.x, Math.max(0, sw - bw(mc))));
        s.y = Math.max(0, Math.min(s.y, Math.max(0, sh - bh(mc))));
    }

    public void resetPos() {
        s.x = defX;
        s.y = defY;
        s.scale = 1f;
    }

    public void render(DrawContext ctx, MinecraftClient mc) {
        if (!s.enabled || !visible(mc)) return;
        TextRenderer tr = mc.textRenderer;
        clamp(mc);
        ctx.getMatrices().push();
        ctx.getMatrices().translate((float) s.x, (float) s.y, 0f);
        ctx.getMatrices().scale(s.scale, s.scale, 1f);
        if (hasPanel()) Gfx.panel(ctx, w(tr, mc), h(tr, mc));
        draw(ctx, tr, mc);
        ctx.getMatrices().pop();
    }
}
