package com.tonywww.dustandash.content.reactor.rules;

/**
 * Heat, neutrons and energy of a reactor with a given core, fuel and coolant. Temperatures are measured in ideal
 * temperatures of the fuel: at 1 the reactor is at its best, at 0 it is cold, and beyond {@value #HOTTEST} it never gets.
 * <p>
 * The reaction makes heat in proportion to its efficiency, which falls on both sides of the ideal temperature; cooling takes
 * heat away in proportion to the temperature. So every reactor settles somewhere by itself: exactly at 1 when the cooling is
 * as strong as the heat, below when it is stronger, and above when it is weaker.
 *
 * @param form     what the arrangement of the core comes to
 * @param fuel     the fuel, or {@code null} without any
 * @param cooling  the strength of the coolant, 1 for the basic one and 0 without any
 * @param reaction how much of the reaction the control rods leave, from 0 to 1
 * @param rates    what the configuration says
 */
public record ReactorBalance(CoreForm form, FuelTraits fuel, double cooling, double reaction, ReactorRates rates) {
    /** Ticks between two steps. */
    public static final int STEP_TICKS = 4;
    /** The highest temperature, in ideal temperatures. */
    public static final double HOTTEST = 2;
    /** The strongest position of the control rods. It stops the reaction. */
    public static final int MAX_RODS = 15;
    /** The ideal temperature of plain fuel in degrees. */
    public static final int IDEAL_DEGREES = 640;
    /** What the shell loses by itself, in cooling cells with basic coolant. */
    private static final double SHELL_COOLING = 1;
    /** How slowly the temperature follows, in steps. */
    private static final double INERTIA = 6;

    /** How much of the reaction the control rods leave when they are {@code rods} deep. */
    public static double reaction(int rods) {
        return 1 - Math.max(0, Math.min(MAX_RODS, rods)) / (double) MAX_RODS;
    }

    public boolean isReacting() {
        return fuel != null && reaction > 0 && form.fuelCells() > 0;
    }

    /** Heat per ideal temperature that the reaction makes at full efficiency. */
    private double heat() {
        return isReacting() ? form.heat() * reaction * fuel.heat() / fuel.ideal() : 0;
    }

    private double cooled() {
        return SHELL_COOLING + cooling * form.workingCells();
    }

    /** From the minimum to 1, which it only reaches at the ideal temperature. */
    public double efficiency(double temperature) {
        return isReacting() ? Math.max(rates.minimumEfficiency(), 1 - (temperature - 1) * (temperature - 1)) : 0;
    }

    /** The temperature one step later. */
    public double next(double temperature) {
        double change = (efficiency(temperature) * heat() - cooled() * temperature) / (heat() + cooled());
        return Math.max(0, Math.min(HOTTEST, temperature + change / INERTIA));
    }

    /** Where the temperature settles. */
    public double settled() {
        if (!isReacting()) {
            return 0;
        }
        double settled = 2 - cooled() / heat();
        if (settled > 0 && 1 - (settled - 1) * (settled - 1) >= rates.minimumEfficiency()) {
            return settled;
        }
        return Math.min(HOTTEST, rates.minimumEfficiency() * heat() / cooled());
    }

    /** Neutrons that leave the core per tick. */
    public double neutrons(double temperature) {
        return isReacting() ? rates.neutrons() * form.openActivity() * reaction * fuel.neutrons() * efficiency(temperature) : 0;
    }

    /** Energy per tick from the heat that the cooling cells carry away. It goes on while a stopped reactor cools down. */
    public double energy(double temperature) {
        return rates.energy() * cooling * carriedHeat(temperature);
    }

    /** What a step takes from the durability of the fuel: 1 for every fuel cell, however well it stands, and less with control rods. */
    public double fuelWear() {
        return isReacting() ? form.fuelCells() * reaction : 0;
    }

    /** What a step takes from the durability of the coolant: 1 for every working cooling cell at the ideal temperature. */
    public double coolantWear(double temperature) {
        return cooling > 0 ? carriedHeat(temperature) : 0;
    }

    private double carriedHeat(double temperature) {
        return form.workingCells() * temperature * (fuel == null ? 1 : fuel.ideal());
    }

    /** A temperature in degrees. */
    public double degrees(double temperature) {
        return temperature * idealDegrees(fuel);
    }

    /** The temperature that is {@code degrees} hot. */
    public double temperature(double degrees) {
        return Math.max(0, Math.min(HOTTEST, degrees / idealDegrees(fuel)));
    }

    public static double idealDegrees(FuelTraits fuel) {
        return IDEAL_DEGREES * (fuel == null ? 1 : fuel.ideal());
    }

    /** What a comparator shows: 8 around the ideal temperature, 15 when the reactor is as hot as it gets. */
    public static int comparator(double temperature) {
        return Math.max(0, Math.min(15, (int) Math.round(temperature * 8)));
    }
}
