package pl.visualsy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import pl.visualsy.gui.HudEditorScreen;

import java.util.Locale;

/** Male okienko nad celem: HP, set (pancerz), refy i item w rece. */
public final class TargetHud extends HudModule {
    public static final Setting RANGE = Setting.slider("range", "Zasięg celowania", 5, 60, 25, 0, " m");
    public static final Setting HOLD = Setting.slider("hold", "Czas po odwróceniu wzroku", 0.5, 6, 3, 1, " s");

    private static TargetHud instance;

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public TargetHud() {
        super("target", "Target HUD", 6, 190);
        settings.add(RANGE);
        settings.add(HOLD);
        desc = "HP, set i itemy gracza, na którego celujesz.";
        instance = this;
    }

    public static double range() {
        return instance == null ? RANGE.def : instance.s.num(RANGE);
    }

    public static double holdSeconds() {
        return instance == null ? HOLD.def : instance.s.num(HOLD);
    }

    private PlayerEntity shown(MinecraftClient mc) {
        PlayerEntity t = Tracker.target();
        if (t != null) return t;
        // w edytorze HUD pokazujemy podglad na sobie
        if (mc.currentScreen instanceof HudEditorScreen) return mc.player;
        return null;
    }

    @Override
    public boolean visible(MinecraftClient mc) {
        return shown(mc) != null;
    }

    @Override
    public int w(TextRenderer tr, MinecraftClient mc) {
        return 128;
    }

    @Override
    public int h(TextRenderer tr, MinecraftClient mc) {
        return 58;
    }

    /** Srednia pozostala wytrzymalosc zalozonych czesci pancerza (0..1) albo -1, gdy brak. */
    private static float setPercent(PlayerEntity p) {
        float sum = 0f;
        int n = 0;
        for (EquipmentSlot sl : ARMOR) {
            ItemStack st = p.getEquippedStack(sl);
            if (st.isEmpty()) continue;
            n++;
            if (st.getMaxDamage() > 0) sum += 1f - (float) st.getDamage() / st.getMaxDamage();
            else sum += 1f;
        }
        return n == 0 ? -1f : sum / n;
    }

    /** Klient widzi tylko rece innych graczy, wiec refy = zlote jablka trzymane w rekach. */
    private static int refs(PlayerEntity p) {
        int c = 0;
        for (ItemStack st : new ItemStack[]{p.getMainHandStack(), p.getOffHandStack()}) {
            if (st.isOf(Items.GOLDEN_APPLE) || st.isOf(Items.ENCHANTED_GOLDEN_APPLE)) c += st.getCount();
        }
        return c;
    }

    @Override
    protected void draw(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
        PlayerEntity p = shown(mc);
        if (p == null) return;

        String name = p.getName().getString();
        ctx.drawText(tr, tr.trimToWidth(name, 84), 5, 4, Gfx.accent(), true);
        if (mc.player != null) {
            String dist = String.format(Locale.ROOT, "%.1fm", (double) mc.player.distanceTo(p));
            ctx.drawText(tr, dist, 123 - tr.getWidth(dist), 4, 0xFF9AA39C, false);
        }

        // pasek HP
        float hp = p.getHealth();
        float max = Math.max(1f, p.getMaxHealth());
        float ratio = Math.max(0f, Math.min(1f, hp / max));
        int bx = 5, by = 16, bw = 118, bh = 8;
        Gfx.roundRect(ctx, bx, by, bw, bh, 3, 0xFF23282A);
        Gfx.roundRect(ctx, bx, by, Math.max(3, (int) (bw * ratio)), bh, 3,
                Gfx.lerp(0xFFE0453A, 0xFF4ADE80, ratio));
        float abs = p.getAbsorptionAmount();
        String hpText = String.format(Locale.ROOT, "%.1f", hp) + (abs > 0 ? " +" + String.format(Locale.ROOT, "%.0f", abs) : "");
        ctx.drawText(tr, hpText, bx + (bw - tr.getWidth(hpText)) / 2, by + 0, 0xFFFFFFFF, true);

        // pancerz + rece
        int ix = 4;
        for (EquipmentSlot sl : ARMOR) {
            ItemStack st = p.getEquippedStack(sl);
            if (!st.isEmpty()) {
                ctx.drawItem(st, ix, 26);
                ctx.drawStackOverlay(tr, st, ix, 26);
            }
            ix += 17;
        }
        ix += 4;
        ItemStack main = p.getMainHandStack();
        ItemStack off = p.getOffHandStack();
        if (!main.isEmpty()) {
            ctx.drawItem(main, ix, 26);
            ctx.drawStackOverlay(tr, main, ix, 26);
        }
        ix += 17;
        if (!off.isEmpty()) {
            ctx.drawItem(off, ix, 26);
            ctx.drawStackOverlay(tr, off, ix, 26);
        }

        float set = setPercent(p);
        String setText = set < 0 ? "Set: brak" : "Set: " + Math.round(set * 100f) + "%";
        ctx.drawText(tr, setText, 5, 46, 0xFFE8E8F4, true);
        String refText = "Refy: " + refs(p);
        ctx.drawText(tr, refText, 123 - tr.getWidth(refText), 46, 0xFFE8E8F4, true);
    }
}
