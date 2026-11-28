package pl.visualsy;

import java.util.ArrayList;
import java.util.List;

/** Efekt wlaczany w menu (Aura, Trail, Chain Hat, Zoom...). */
public final class Feature {
    public final String id, name, desc;
    public final boolean hold;
    public final Config.FeatureState s;
    public final List<Setting> settings = new ArrayList<>();

    Feature(String id, String name, String desc, int defKey, boolean hold) {
        this.id = id;
        this.name = name;
        this.desc = desc;
        this.hold = hold;
        this.s = Config.feature(id, defKey);
    }

    Feature slider(Setting st) {
        settings.add(st);
        return this;
    }

    public boolean on() {
        return s.enabled;
    }
}
