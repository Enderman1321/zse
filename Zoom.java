package pl.visualsy;

/** Plynny zoom: mnoznik FOV zalezy od tego, czy klawisz jest wcisniety. */
public final class Zoom {
    public static boolean holding = false;
    private static double cur = 1.0;
    private static long last = System.nanoTime();

    private Zoom() {}

    /** Wywolywane przy kazdym liczeniu FOV swiata. Zwraca mnoznik (1.0 = brak zoomu). */
    public static double factor() {
        long now = System.nanoTime();
        double dt = Math.min(0.25, (now - last) / 1_000_000_000.0);
        last = now;
        boolean active = holding && Features.ZOOM != null && Features.ZOOM.on();
        double target = active ? 1.0 / Math.max(1.0, Features.ZOOM.s.num(Features.ZOOM_LEVEL)) : 1.0;
        double k = 1.0 - Math.exp(-dt * 14.0);
        cur += (target - cur) * k;
        if (Math.abs(cur - target) < 0.0005) cur = target;
        return cur;
    }
}
