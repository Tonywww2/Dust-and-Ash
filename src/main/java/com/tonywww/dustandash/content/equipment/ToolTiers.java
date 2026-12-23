package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.equipment.ToolTier;

/** What the mod's tools and swords are made of. */
public final class ToolTiers {
    public static final ToolTier FLINT = new ToolTier(0, 48, 3.0F, 1.0F, 20, MaterialItems.BLOODY_FLINT);
    public static final ToolTier ASH_STEEL = new ToolTier(4, 1280, 9.5F, 3.5F, 18, MaterialItems.ASH_STEEL_INGOT);
    public static final ToolTier TITANIUM_ALLOY = new ToolTier(5, 3280, 12.5F, 6.0F, 28, MaterialItems.TITANIUM_INGOT);

    private ToolTiers() {
    }
}
