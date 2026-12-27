package com.tonywww.dustandash.content.reactor.rules;

/**
 * A fuel compared with plain U-235, which is 1 in everything.
 *
 * @param heat     how much heat it makes
 * @param neutrons how many neutrons it sets free
 * @param ideal    the temperature at which it reacts best
 */
public record FuelTraits(double heat, double neutrons, double ideal) {
    public static final FuelTraits PLAIN = new FuelTraits(1, 1, 1);
}
