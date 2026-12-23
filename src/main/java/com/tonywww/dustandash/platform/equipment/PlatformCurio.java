package com.tonywww.dustandash.platform.equipment;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.tonywww.dustandash.platform.item.PlatformItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
//? if forge {
import java.nio.charset.StandardCharsets;
import java.util.UUID;
//?}
//? if neoforge {
/*import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.core.Holder;
*///?}
//? if neoforge && <26.1 {
/*import net.minecraft.resources.ResourceLocation;
*///?}
//? if >=26.1 {
/*import top.theillusivec4.curios.api.CurioAttributeModifiers;
*///?}

/** Base of the mod's curios: worn in one kind of slot, with attributes and an effect per tick if a subclass adds them. */
public class PlatformCurio extends PlatformItem implements ICurioItem {
    /** The attributes the mod's curios change. */
    public enum Stat {
        ATTACK_DAMAGE, ATTACK_SPEED, MAX_HEALTH, ARMOR
    }

    /** Takes the attribute changes of a curio. */
    public interface Modifiers {
        /** {@code name} is unique within the item. The amount is added, or multiplied with the total as 1 + {@code amount}. */
        void add(String name, Stat stat, double amount, boolean multiplyTotal);
    }

    private final String slot;

    /** {@code slot} is the identifier of a Curios slot type, such as {@code ring}. */
    public PlatformCurio(Properties properties, String slot) {
        super(properties);
        this.slot = slot;
    }

    /** Whether {@code entity} wears {@code item}. */
    public static boolean isWearing(LivingEntity entity, Item item) {
        return CuriosApi.getCuriosInventory(entity).map(handler -> handler.isEquipped(item)).orElse(false);
    }

    /** Every tick of the wearer, on both sides. */
    protected void onWornTick(LivingEntity wearer) {
    }

    /** The attributes of the wearer; asked again whenever the slots change. */
    protected void addModifiers(Modifiers modifiers) {
    }

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        return slot.equals(context.identifier());
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack) {
        onWornTick(context.entity());
    }

    private String name() {
        return BuiltInRegistries.ITEM.getKey(this).getPath();
    }

    //? if forge {
    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext context, UUID slotId, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
        addModifiers((name, stat, amount, multiplyTotal) -> {
            Attribute attribute = switch (stat) {
                case ATTACK_DAMAGE -> Attributes.ATTACK_DAMAGE;
                case ATTACK_SPEED -> Attributes.ATTACK_SPEED;
                case MAX_HEALTH -> Attributes.MAX_HEALTH;
                case ARMOR -> Attributes.ARMOR;
            };
            UUID id = UUID.nameUUIDFromBytes((slotId + ":" + name() + ":" + name).getBytes(StandardCharsets.UTF_8));
            modifiers.put(attribute, new AttributeModifier(id, name, amount,
                multiplyTotal ? AttributeModifier.Operation.MULTIPLY_TOTAL : AttributeModifier.Operation.ADDITION));
        });
        return modifiers;
    }
    //?}

    //? if neoforge {
    /*private Multimap<Holder<Attribute>, AttributeModifier> modifiers(String slotId) {
        Multimap<Holder<Attribute>, AttributeModifier> modifiers = HashMultimap.create();
        addModifiers((name, stat, amount, multiplyTotal) -> {
            Holder<Attribute> attribute = switch (stat) {
                case ATTACK_DAMAGE -> Attributes.ATTACK_DAMAGE;
                case ATTACK_SPEED -> Attributes.ATTACK_SPEED;
                case MAX_HEALTH -> Attributes.MAX_HEALTH;
                case ARMOR -> Attributes.ARMOR;
            };
            modifiers.put(attribute, new AttributeModifier(PlatformIdentifier.id(slotId + "/" + name() + "/" + name), amount,
                multiplyTotal ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE));
        });
        return modifiers;
    }
    *///?}

    //? if neoforge && <26.1 {
    /*@Override
    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(SlotContext context, ResourceLocation slotId, ItemStack stack) {
        return modifiers(slotId.getNamespace() + "/" + slotId.getPath());
    }
    *///?}

    //? if >=26.1 {
    /*@Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(ItemStack stack) {
        CurioAttributeModifiers.Builder builder = CurioAttributeModifiers.builder();
        modifiers("curios/" + slot).forEach((attribute, modifier) -> builder.addModifier(attribute, modifier, slot));
        return builder.build();
    }
    *///?}
}
