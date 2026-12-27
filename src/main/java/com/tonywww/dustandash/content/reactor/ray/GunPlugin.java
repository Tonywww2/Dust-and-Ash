package com.tonywww.dustandash.content.reactor.ray;

import com.tonywww.dustandash.platform.item.PlatformItem;

/** An improvement for a {@link NeutronRayGun}. It goes in and out by stacking the two on each other. */
public final class GunPlugin extends PlatformItem {
    /** What a plugin does. Two of the same {@link #place} do not fit into one gun. */
    public enum Kind {
        /** The neutrons decay more slowly. */
        LIGHT_CELL("cell"),
        /** The neutrons do not decay at all. */
        VOID_CELL("cell"),
        /** The ray makes its targets more radioactive. */
        AMPLIFIER("filter"),
        /** The ray makes nothing radioactive. */
        FILTER("filter"),
        /** The ray turns to monsters. */
        STEERING_CRYSTAL("crystal"),
        /** A strike takes fewer neutrons. */
        COLLIMATOR("collimator");

        private final String place;

        Kind(String place) {
            this.place = place;
        }

        /** Whether both fit into the same gun. */
        public boolean goesWith(Kind other) {
            return !place.equals(other.place);
        }
    }

    private final Kind kind;

    public GunPlugin(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
