package pl.visualsy;

import java.util.Locale;

/** Pojedyncze ustawienie (suwak albo przelacznik) modulu lub efektu. */
public final class Setting {
    public final String id, label, unit;
    public final boolean check;
    public final double min, max, def;
    public final int dec;

    private Setting(String id, String label, boolean check, double min, double max, double def, int dec, String unit) {
        this.id = id;
        this.label = label;
        this.check = check;
        this.min = min;
        this.max = max;
        this.def = def;
        this.dec = dec;
        this.unit = unit;
    }

    public static Setting slider(String id, String label, double min, double max, double def, int dec, String unit) {
        return new Setting(id, label, false, min, max, def, dec, unit);
    }

    public static Setting check(String id, String label, boolean def) {
        return new Setting(id, label, true, 0, 1, def ? 1 : 0, 0, "");
    }

    public String fmt(double v) {
        if (check) return v != 0 ? "Tak" : "Nie";
        return String.format(Locale.ROOT, "%." + dec + "f", v) + unit;
    }
}
