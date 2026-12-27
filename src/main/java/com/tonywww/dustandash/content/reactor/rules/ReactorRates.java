package com.tonywww.dustandash.content.reactor.rules;

/**
 * What the configuration says about output.
 *
 * @param neutrons          per tick, for every face that sees the wall and every step of activity, at full efficiency
 * @param energy            per tick, for every working cooling cell with basic coolant, at the ideal temperature of plain fuel
 * @param minimumEfficiency from 0 to 1; a cold reactor starts with it, and an overheated one does not fall below it
 */
public record ReactorRates(double neutrons, double energy, double minimumEfficiency) {
    public static final ReactorRates USUAL = new ReactorRates(10, 2500, 0.05);
}
