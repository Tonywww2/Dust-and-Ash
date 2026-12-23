package com.tonywww.dustandash.content.equipment;

import com.tonywww.dustandash.content.material.MaterialItems;
import com.tonywww.dustandash.platform.equipment.ArmorSet;

import java.util.Map;

/** What the mod's armor is made of. There is no titanium armor yet; its material is registered all the same. */
public final class ArmorSets {
    public static final ArmorSet ASH_STEEL = new ArmorSet("ash_steel", 30, Map.of(
        ArmorSet.Piece.HELMET, 4,
        ArmorSet.Piece.CHESTPLATE, 9,
        ArmorSet.Piece.LEGGINGS, 7,
        ArmorSet.Piece.BOOTS, 4), 18, ArmorSet.EquipSound.IRON, 2.0F, 0.15F, MaterialItems.ASH_STEEL_INGOT);

    public static final ArmorSet TITANIUM = new ArmorSet("titanium", 37, Map.of(
        ArmorSet.Piece.HELMET, 4,
        ArmorSet.Piece.CHESTPLATE, 7,
        ArmorSet.Piece.LEGGINGS, 7,
        ArmorSet.Piece.BOOTS, 4), 22, ArmorSet.EquipSound.NETHERITE, 4.25F, 0.25F, MaterialItems.TITANIUM_INGOT);

    private ArmorSets() {
    }
}
