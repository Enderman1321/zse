package pl.visualsy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public final class Modules {
    public static final List<HudModule> ALL = new ArrayList<>();

    private Modules() {}

    public static void init() {
        if (!ALL.isEmpty()) return;
        ALL.add(new Watermark().d("Animowane logo Visualsy."));
        ALL.add(new ValueModule("fps", "FPS", "FPS", 6, 28, mc -> String.valueOf(mc.getCurrentFps()))
                .d("Aktualna liczba klatek na sekundę."));
        ALL.add(new ValueModule("ping", "Ping", "Ping", 6, 50, Modules::ping)
                .d("Opóźnienie do serwera."));
        ALL.add(new ValueModule("coords", "Koordynaty", "XYZ", 6, 72, Modules::coords)
                .d("Twoja pozycja X Y Z."));
        ALL.add(new ValueModule("speed", "Prędkość", "Speed", 6, 94,
                mc -> String.format(Locale.ROOT, "%.1f b/s", Tracker.speed))
                .d("Prędkość poruszania w blokach na sekundę."));
        ALL.add(new ValueModule("biome", "Biom", "Biom", 6, 116, Modules::biome)
                .d("Biom, w którym stoisz."));
        ALL.add(new ValueModule("clock", "Zegar", "Czas", 6, 138,
                mc -> LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
                .d("Aktualna godzina."));
        ALL.add(new Keystrokes().d("WASD, spacja i CPS myszy."));
        ALL.add(new Armor().d("Twój założony pancerz."));
        ALL.add(new TargetHud());
    }

    private static String ping(MinecraftClient mc) {
        if (mc.player == null || mc.getNetworkHandler() == null) return "-";
        PlayerListEntry e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? "-" : e.getLatency() + " ms";
    }

    private static String coords(MinecraftClient mc) {
        if (mc.player == null) return "-";
        BlockPos p = mc.player.getBlockPos();
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static String biome(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return "-";
        return mc.world.getBiome(mc.player.getBlockPos()).getKey()
                .map(k -> k.getValue().getPath().replace('_', ' ')).orElse("?");
    }

    // ---------------------------------------------------------------- Watermark
    static final class Watermark extends HudModule {
        private static final String TEXT = "Visualsy";

        Watermark() {
            super("watermark", "Logo", 6, 6);
        }

        @Override
        public int w(TextRenderer tr, MinecraftClient mc) {
            return tr.getWidth(TEXT) + 10;
        }

        @Override
        public int h(TextRenderer tr, MinecraftClient mc) {
            return 16;
        }

        @Override
        protected void draw(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
            int x = 5;
            long t = System.currentTimeMillis();
            for (int i = 0; i < TEXT.length(); i++) {
                String ch = String.valueOf(TEXT.charAt(i));
                float off = ((t % 3000L) / 3000f) + i * 0.06f;
                int color = Config.rainbow ? Gfx.accentAt(off) : Gfx.lerp(Gfx.accent(), 0xFFFFFFFF,
                        (float) (0.5 + 0.5 * Math.sin(t / 400.0 + i * 0.7)) * 0.7f);
                ctx.drawText(tr, ch, x, 4, color, true);
                x += tr.getWidth(ch);
            }
        }
    }

    // ---------------------------------------------------------------- Pojedyncza wartosc
    static final class ValueModule extends HudModule {
        private final String label;
        private final Function<MinecraftClient, String> value;

        ValueModule(String id, String name, String label, int x, int y, Function<MinecraftClient, String> value) {
            super(id, name, x, y);
            this.label = label;
            this.value = value;
        }

        @Override
        public int w(TextRenderer tr, MinecraftClient mc) {
            return tr.getWidth(label + " " + value.apply(mc)) + 10;
        }

        @Override
        public int h(TextRenderer tr, MinecraftClient mc) {
            return 16;
        }

        @Override
        protected void draw(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
            ctx.drawText(tr, label, 5, 4, 0xFFA8A8BC, true);
            ctx.drawText(tr, value.apply(mc), 5 + tr.getWidth(label + " "), 4, Gfx.accent(), true);
        }
    }

    // ---------------------------------------------------------------- Keystrokes + CPS
    static final class Keystrokes extends HudModule {
        private final Map<String, Float> anim = new HashMap<>();

        Keystrokes() {
            super("keystrokes", "Klawisze + CPS", 6, 160);
        }

        @Override
        public int w(TextRenderer tr, MinecraftClient mc) {
            return 64;
        }

        @Override
        public int h(TextRenderer tr, MinecraftClient mc) {
            return 78;
        }

        @Override
        public boolean hasPanel() {
            return false;
        }

        @Override
        protected void draw(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
            boolean in = mc.player != null;
            key(ctx, tr, "W", in && mc.options.forwardKey.isPressed(), 22, 0, 20, 20, null);
            key(ctx, tr, "A", in && mc.options.leftKey.isPressed(), 0, 22, 20, 20, null);
            key(ctx, tr, "S", in && mc.options.backKey.isPressed(), 22, 22, 20, 20, null);
            key(ctx, tr, "D", in && mc.options.rightKey.isPressed(), 44, 22, 20, 20, null);
            key(ctx, tr, "LMB", in && mc.options.attackKey.isPressed(), 0, 44, 31, 20, String.valueOf(Tracker.cpsL()));
            key(ctx, tr, "RMB", in && mc.options.useKey.isPressed(), 33, 44, 31, 20, String.valueOf(Tracker.cpsR()));
            key(ctx, tr, "", in && mc.options.jumpKey.isPressed(), 0, 66, 64, 12, null);
            float t = anim.getOrDefault("", 0f);
            Gfx.roundRect(ctx, 20, 71, 24, 2, 1, Gfx.lerp(0xAAFFFFFF, 0xFF101018, t));
        }

        private void key(DrawContext ctx, TextRenderer tr, String label, boolean down,
                         int x, int y, int w, int h, String sub) {
            String k = label.isEmpty() ? "" : label;
            float a = anim.getOrDefault(k, 0f);
            a += ((down ? 1f : 0f) - a) * 0.35f;
            if (Math.abs((down ? 1f : 0f) - a) < 0.02f) a = down ? 1f : 0f;
            anim.put(k, a);

            int bg = Gfx.lerp(Gfx.alpha(0x0E0E18, Config.bgAlpha + 0.1f), Gfx.alpha(Gfx.accent(), 0.9f), a);
            Gfx.roundRect(ctx, x, y, w, h, Config.radius, bg);
            int fg = Gfx.lerp(0xFFFFFFFF, 0xFF101018, a);
            if (!label.isEmpty()) {
                if (sub == null) {
                    ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2 + 1, fg, false);
                } else {
                    ctx.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + 2, fg, false);
                    ctx.drawText(tr, sub, x + (w - tr.getWidth(sub)) / 2, y + 11, Gfx.lerp(0xFFA8A8BC, 0xFF303040, a), false);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Pancerz
    static final class Armor extends HudModule {
        private static final EquipmentSlot[] SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };

        Armor() {
            super("armor", "Pancerz", 110, 6);
        }

        @Override
        public int w(TextRenderer tr, MinecraftClient mc) {
            return 4 * 18 + 4;
        }

        @Override
        public int h(TextRenderer tr, MinecraftClient mc) {
            return 22;
        }

        @Override
        protected void draw(DrawContext ctx, TextRenderer tr, MinecraftClient mc) {
            if (mc.player == null) return;
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack st = mc.player.getEquippedStack(SLOTS[i]);
                if (st.isEmpty()) continue;
                ctx.drawItem(st, 3 + i * 18, 3);
                ctx.drawStackOverlay(tr, st, 3 + i * 18, 3);
            }
        }
    }
}
