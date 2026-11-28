package pl.visualsy;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Efekty rysowane w swiecie: kreski wokol gracza, trail i chain hat (wszystko liniami). */
public final class WorldFx {
    private record P(double x, double y, double z, long t) {}

    private static final Deque<P> TRAIL = new ArrayDeque<>(); // najnowszy na poczatku
    private static double camX, camY, camZ;

    private WorldFx() {}

    public static void init() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldFx::render);
    }

    // ------------------------------------------------------------ trail: zbieranie punktow
    public static void tick(MinecraftClient mc) {
        if (mc.player == null || Features.TRAIL == null || !Features.TRAIL.on()) {
            TRAIL.clear();
            return;
        }
        long now = System.currentTimeMillis();
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        P last = TRAIL.peekFirst();
        if (last != null) {
            double dx = x - last.x(), dy = y - last.y(), dz = z - last.z();
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 > 64) TRAIL.clear(); // teleport / zmiana wymiaru
            else if (d2 > 0.0036) TRAIL.addFirst(new P(x, y, z, now));
        } else {
            TRAIL.addFirst(new P(x, y, z, now));
        }
        long maxAge = (long) (Features.TRAIL.s.num(Features.TRAIL_LEN) * 1000.0);
        while (!TRAIL.isEmpty() && now - TRAIL.peekLast().t() > maxAge) TRAIL.pollLast();
    }

    // ------------------------------------------------------------ render
    private static void render(WorldRenderContext ctx) {
        if (Features.AURA == null) return;
        boolean aura = Features.AURA.on(), trail = Features.TRAIL.on(), hat = Features.HAT.on();
        if (!aura && !trail && !hat) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        MatrixStack ms = ctx.matrixStack();
        VertexConsumerProvider vcp = ctx.consumers();
        if (ms == null || vcp == null) return;

        float td = mc.getRenderTickCounter().getTickDelta(false);
        Vec3d cam = ctx.camera().getPos();
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;
        double time = System.currentTimeMillis() / 1000.0;

        VertexConsumer vc = vcp.getBuffer(RenderLayer.getLines());
        MatrixStack.Entry e = ms.peek();

        if (aura) {
            if (Features.AURA.s.flag(Features.AURA_SELF)) aura(vc, e, mc.player, td, time);
            if (Features.AURA.s.flag(Features.AURA_TARGET)) {
                PlayerEntity t = Tracker.target();
                if (t != null && t != mc.player) aura(vc, e, t, td, time);
            }
        }
        if (trail) trail(vc, e, mc, td, time);
        if (hat) {
            boolean others = Features.HAT.s.flag(Features.HAT_OTHERS);
            double size = Features.HAT.s.num(Features.HAT_SIZE);
            boolean first = mc.options.getPerspective().isFirstPerson();
            for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
                boolean self = p == mc.player;
                if (self && first) continue;
                if (!self && !others) continue;
                if (p.isInvisible() || p.isSpectator()) continue;
                if (!self && mc.player.squaredDistanceTo(p) > 48 * 48) continue;
                hat(vc, e, p, td, size);
            }
        }
    }

    // ------------------------------------------------------------ linia
    private static void line(VertexConsumer vc, MatrixStack.Entry e,
                             double x1, double y1, double z1, double x2, double y2, double z2,
                             int argb, float alpha) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int a = Math.max(0, Math.min(255, (int) (alpha * 255f)));
        if (a == 0) return;
        float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        dx /= len;
        dy /= len;
        dz /= len;
        vc.vertex(e, (float) (x1 - camX), (float) (y1 - camY), (float) (z1 - camZ))
                .color(r, g, b, a).normal(e, dx, dy, dz);
        vc.vertex(e, (float) (x2 - camX), (float) (y2 - camY), (float) (z2 - camZ))
                .color(r, g, b, a).normal(e, dx, dy, dz);
    }

    // ------------------------------------------------------------ aura: kreci sie wokol gracza
    private static void aura(VertexConsumer vc, MatrixStack.Entry e, Entity en, float td, double time) {
        Vec3d pos = en.getLerpedPos(td);
        int n = (int) Math.round(Features.AURA.s.num(Features.AURA_COUNT));
        double speed = Features.AURA.s.num(Features.AURA_SPEED);
        double radius = Features.AURA.s.num(Features.AURA_RADIUS);
        double h = en.getHeight();
        final int segs = 16;
        final double span = Math.toRadians(95);
        for (int i = 0; i < n; i++) {
            double dir = (i % 2 == 0) ? 1.0 : -1.0;
            double base = time * speed * 2.2 * dir + i * 2.399963;
            double y = pos.y + h * (i + 0.5) / n + Math.sin(time * 1.6 + i * 1.3) * 0.06;
            double rad = radius * (1.0 + 0.07 * Math.sin(time * 2.0 + i));
            for (int k = 0; k < segs; k++) {
                double a0 = base - dir * span * k / segs;
                double a1 = base - dir * span * (k + 1) / segs;
                float alpha = 1f - (float) k / segs;
                int col = Gfx.accentAt((float) (i * 0.07 + k * 0.01));
                line(vc, e,
                        pos.x + Math.cos(a0) * rad, y, pos.z + Math.sin(a0) * rad,
                        pos.x + Math.cos(a1) * rad, y, pos.z + Math.sin(a1) * rad,
                        col, alpha * 0.95f);
            }
        }
    }

    // ------------------------------------------------------------ trail: wstega za graczem
    private static void trail(VertexConsumer vc, MatrixStack.Entry e, MinecraftClient mc, float td, double time) {
        if (mc.player == null || TRAIL.isEmpty()) return;
        long now = System.currentTimeMillis();
        double maxAge = Math.max(1.0, Features.TRAIL.s.num(Features.TRAIL_LEN) * 1000.0);
        Vec3d cur = mc.player.getLerpedPos(td);

        List<double[]> pts = new ArrayList<>(); // x, y, z, age(0..1)
        pts.add(new double[]{cur.x, cur.y, cur.z, 0});
        for (P p : TRAIL) pts.add(new double[]{p.x(), p.y(), p.z(), (now - p.t()) / maxAge});

        final double lo = 0.35, hi = 1.3;
        for (int i = 0; i + 1 < pts.size(); i++) {
            double[] a = pts.get(i), b = pts.get(i + 1);
            float alpha = (float) Math.max(0.0, 1.0 - a[3]);
            int col = Gfx.accentAt((float) (a[3] * 0.5));
            line(vc, e, a[0], a[1] + lo, a[2], b[0], b[1] + lo, b[2], col, alpha);
            line(vc, e, a[0], a[1] + hi, a[2], b[0], b[1] + hi, b[2], col, alpha);
            line(vc, e, a[0], a[1] + (lo + hi) / 2, a[2], b[0], b[1] + (lo + hi) / 2, b[2], col, alpha * 0.5f);
            if (i % 3 == 0) line(vc, e, a[0], a[1] + lo, a[2], a[0], a[1] + hi, a[2], col, alpha * 0.7f);
        }
    }

    // ------------------------------------------------------------ chain hat
    private static void hat(VertexConsumer vc, MatrixStack.Entry e, Entity p, float td, double size) {
        Vec3d pos = p.getLerpedPos(td);
        double base = pos.y + p.getHeight() + 0.03;
        final int silver = 0xFFC9CDD8;
        double[] rr = {0.31 * size, 0.23 * size, 0.14 * size};
        double[] hh = {0.0, 0.11 * size, 0.22 * size};
        int[] cnt = {12, 9, 6};

        // trzy pierscienie z ogniw
        for (int k = 0; k < 3; k++) {
            for (int j = 0; j < cnt[k]; j++) {
                double a = j * (Math.PI * 2 / cnt[k]) + k * 0.35;
                double cx = pos.x + Math.cos(a) * rr[k];
                double cz = pos.z + Math.sin(a) * rr[k];
                double cy = base + hh[k];
                double tx = -Math.sin(a), tz = Math.cos(a);          // styczna
                double rx = Math.cos(a), rz = Math.sin(a);           // promien
                double len = 0.5 * Math.PI * 2 * rr[k] / cnt[k];     // pol dlugosci ogniwa
                if (j % 2 == 0) link(vc, e, cx, cy, cz, tx, 0, tz, 0, 1, 0, len * 0.95, 0.022 * size, silver);
                else link(vc, e, cx, cy, cz, tx, 0, tz, rx, 0, rz, len * 0.95, 0.022 * size, silver);
            }
        }
        // lancuchy od brzegu do czubka
        double apexY = base + 0.36 * size;
        for (int s = 0; s < 6; s++) {
            double a = s * (Math.PI * 2 / 6) + 0.2;
            double sx = pos.x + Math.cos(a) * rr[0], sz = pos.z + Math.sin(a) * rr[0];
            double ex = pos.x, ez = pos.z;
            double dx = ex - sx, dy = apexY - base, dz = ez - sz;
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double ux = dx / dl, uy = dy / dl, uz = dz / dl;
            double tx = -Math.sin(a), tz = Math.cos(a);
            // wektor prostopadly do lancucha i stycznej
            double px = uy * tz, py = uz * tx - ux * tz, pz = -uy * tx;
            double step = 0.07 * size;
            int links = (int) (dl / step);
            for (int q = 0; q < links; q++) {
                double f = (q + 0.5) * step / dl;
                double cx = sx + dx * f, cy = base + dy * f, cz = sz + dz * f;
                if (q % 2 == 0) link(vc, e, cx, cy, cz, ux, uy, uz, tx, 0, tz, step * 0.62, 0.02 * size, silver);
                else link(vc, e, cx, cy, cz, ux, uy, uz, px, py, pz, step * 0.62, 0.02 * size, silver);
            }
        }
    }

    /** Pojedyncze ogniwo: prostokat o polowkach bokow L (os u) i W (os v) wokol srodka. */
    private static void link(VertexConsumer vc, MatrixStack.Entry e,
                             double cx, double cy, double cz,
                             double ux, double uy, double uz,
                             double vx, double vy, double vz,
                             double L, double W, int col) {
        double[][] c = new double[4][3];
        double[][] sg = {{1, 1}, {1, -1}, {-1, -1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            c[i][0] = cx + ux * L * sg[i][0] + vx * W * sg[i][1];
            c[i][1] = cy + uy * L * sg[i][0] + vy * W * sg[i][1];
            c[i][2] = cz + uz * L * sg[i][0] + vz * W * sg[i][1];
        }
        for (int i = 0; i < 4; i++) {
            double[] a = c[i], b = c[(i + 1) % 4];
            line(vc, e, a[0], a[1], a[2], b[0], b[1], b[2], col, 1f);
        }
    }
}
