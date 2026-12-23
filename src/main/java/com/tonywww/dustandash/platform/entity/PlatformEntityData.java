package com.tonywww.dustandash.platform.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;

/** Where an entity declares its synched values. */
//? if forge {
public record PlatformEntityData(SynchedEntityData data) {
//?} else {
/*public record PlatformEntityData(SynchedEntityData.Builder data) {
*///?}
    public <T> void define(EntityDataAccessor<T> accessor, T value) {
        data.define(accessor, value);
    }
}
