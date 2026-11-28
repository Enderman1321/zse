package pl.visualsy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import pl.visualsy.gui.HudEditorScreen;

public final class HudRenderer {
    private HudRenderer() {}

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.hudEnabled || mc.player == null || mc.world == null) return;
        if (mc.options.hudHidden) return;
        if (mc.currentScreen instanceof HudEditorScreen) return; // edytor rysuje moduly sam
        for (HudModule m : Modules.ALL) m.render(ctx, mc);
    }
}
