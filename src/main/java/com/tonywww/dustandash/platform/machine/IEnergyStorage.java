package com.tonywww.dustandash.platform.machine;

/** Forge Energy buffer. The loader's own interface up to 1.21.1, declared here from 26.1 on ({@link PlatformCapabilities} adapts it). */
//? if forge {
public interface IEnergyStorage extends net.minecraftforge.energy.IEnergyStorage {
//?}
//? if neoforge && <26.1 {
/*public interface IEnergyStorage extends net.neoforged.neoforge.energy.IEnergyStorage {
*///?}
//? if >=26.1 {
/*public interface IEnergyStorage {
    int receiveEnergy(int amount, boolean simulate);

    int extractEnergy(int amount, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();
*///?}

    /** Sets the stored amount without any check, when a transfer that changed it is undone (26.1+). */
    default void restoreEnergy(int amount) {
        throw new UnsupportedOperationException("Energy of " + getClass().getName() + " cannot be restored");
    }
}
