package pl.visualsy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/** Zbiera dane co tick: predkosc gracza i CPS. */
public final class Tracker {
    public static double speed = 0;
    private static double px, pz;
    private static boolean hasPrev = false;
    private static final Deque<Long> lmb = new ArrayDeque<>();
    private static final Deque<Long> rmb = new ArrayDeque<>();
    private static boolean prevL, prevR;

    private static PlayerEntity target;
    private static long targetTime;

    private Tracker() {}

    /** Gracz, na ktorego ostatnio celowales (utrzymuje sie chwile po odwroceniu wzroku). */
    public static PlayerEntity target() {
        if (target == null) return null;
        long hold = (long) (TargetHud.holdSeconds() * 1000.0);
        if (target.isRemoved() || !target.isAlive() || System.currentTimeMillis() - targetTime > hold) {
            target = null;
        }
        return target;
    }

    private static void updateTarget(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) {
            target = null;
            return;
        }
        double range = TargetHud.range();
        Vec3d s = mc.player.getCameraPosVec(1f);
        Vec3d end = s.add(mc.player.getRotationVec(1f).multiply(range));
        PlayerEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || p.isSpectator()) continue;
            Optional<Vec3d> hit = p.getBoundingBox().expand(0.15).raycast(s, end);
            if (hit.isEmpty()) continue;
            double d = s.squaredDistanceTo(hit.get());
            if (d < bestD && mc.player.canSee(p)) {
                bestD = d;
                best = p;
            }
        }
        if (best != null) {
            target = best;
            targetTime = System.currentTimeMillis();
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) {
            hasPrev = false;
            speed = 0;
            target = null;
            return;
        }
        updateTarget(mc);
        double x = mc.player.getX(), z = mc.player.getZ();
        if (hasPrev) {
            double raw = Math.hypot(x - px, z - pz) * 20.0;
            speed = speed * 0.7 + raw * 0.3;
        }
        px = x;
        pz = z;
        hasPrev = true;

        boolean l = mc.options.attackKey.isPressed();
        boolean r = mc.options.useKey.isPressed();
        long now = System.currentTimeMillis();
        if (l && !prevL) lmb.addLast(now);
        if (r && !prevR) rmb.addLast(now);
        prevL = l;
        prevR = r;
    }

    public static int cpsL() {
        return count(lmb);
    }

    public static int cpsR() {
        return count(rmb);
    }

    private static int count(Deque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000L) q.pollFirst();
        return q.size();
    }
}
