package com.tonywww.dustandash;

import com.tonywww.dustandash.content.reactor.rules.CoreForm;
import com.tonywww.dustandash.content.reactor.rules.FuelTraits;
import com.tonywww.dustandash.content.reactor.rules.ReactorBalance;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore.Cell;
import com.tonywww.dustandash.content.reactor.rules.ReactorCore.Sight;
import com.tonywww.dustandash.content.reactor.rules.ReactorRates;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rules of the fission reactor, with the numbers that its design promises. */
class ReactorRulesTest {
    private static final FuelTraits PLAIN = new FuelTraits(1, 1, 1);
    private static final double BASIC = 1;
    private static final double BEST = 2.5;
    private static final int NORTH = 0;
    private static final int EAST = 1;

    private interface Plan {
        Cell at(int odds);
    }

    /** Fills a cube by how many of the three coordinates of a place are odd. */
    private static ReactorCore cube(int width, Plan plan) {
        ReactorCore core = new ReactorCore(width, width);
        for (int y = 0; y < width; y++) {
            for (int z = 0; z < width; z++) {
                for (int x = 0; x < width; x++) {
                    core.set(x, y, z, plan.at(x % 2 + y % 2 + z % 2));
                }
            }
        }
        return core;
    }

    private static ReactorCore corners() {
        return cube(3, odds -> odds == 0 ? Cell.FUEL : odds == 1 ? Cell.COOLING : Cell.AIR);
    }

    private static ReactorCore checkered(int width) {
        return cube(width, odds -> odds % 2 == 0 ? Cell.FUEL : Cell.COOLING);
    }

    private static ReactorCore full(int width) {
        return cube(width, odds -> Cell.FUEL);
    }

    private static ReactorBalance balance(ReactorCore core, FuelTraits fuel, double cooling, int rods) {
        return new ReactorBalance(CoreForm.of(core), fuel, cooling, ReactorBalance.reaction(rods), ReactorRates.USUAL);
    }

    private static void checkOutput(String name, ReactorCore core, double cooling, long neutrons, long energy) {
        ReactorBalance balance = balance(core, PLAIN, cooling, 0);
        double settled = balance.settled();
        assertEquals(neutrons, Math.round(balance.neutrons(settled)), "Neutrons of " + name);
        assertEquals(energy, Math.round(balance.energy(settled)), "Energy of " + name);
    }

    @Test
    void outputIsAsDesigned() {
        checkOutput("a single cell", full(1), 0, 60, 0);
        checkOutput("the eight corners", corners(), BASIC, 622, 47_813);
        checkOutput("the eight corners with the best coolant", corners(), BEST, 959, 77_344);
        checkOutput("a chequered core", checkered(3), BASIC, 578, 54_659);
        checkOutput("a chequered core with the best coolant", checkered(3), BEST, 1_018, 100_639);
        checkOutput("a full core", full(3), BASIC, 27, 0);
        checkOutput("a full large core", full(5), BASIC, 75, 0);
        checkOutput("a large chequered core with the best coolant", checkered(5), BEST, 2_731, 567_268);
    }

    @Test
    void neutronsMeetTheFirstThing() {
        ReactorCore core = ReactorCore.of(5, 5, "");
        core.set(2, 2, 2, Cell.FUEL);
        assertEquals(Sight.WALL, core.look(2, 2, 2, EAST), "Nothing in the way");
        core.set(4, 2, 2, Cell.FUEL);
        assertEquals(Sight.FAST, core.look(2, 2, 2, EAST), "Fuel behind air");
        core.set(3, 2, 2, Cell.COOLING);
        assertEquals(Sight.LINK, core.look(2, 2, 2, EAST), "Fuel behind a cooling cell");
        assertEquals(2, core.activity(2, 2, 2), "Activity with one link");
        core.set(4, 2, 2, Cell.COOLING);
        assertEquals(Sight.LOST, core.look(2, 2, 2, EAST), "Two cooling cells");
        core.set(4, 2, 2, Cell.AIR);
        assertEquals(Sight.LOST, core.look(2, 2, 2, EAST), "A cooling cell before the wall");
        core.set(3, 2, 2, Cell.OTHER);
        assertEquals(Sight.LOST, core.look(2, 2, 2, EAST), "Another block");
        assertEquals(Sight.WALL, core.look(2, 2, 2, NORTH), "The other directions stay the same");
        core.set(0, 0, 0, Cell.COOLING);
        assertFalse(core.isCooling(0, 0, 0), "A cooling cell without fuel beside it cools");
        core.set(2, 3, 2, Cell.COOLING);
        assertTrue(core.isCooling(2, 3, 2), "A cooling cell above fuel does not cool");
    }

    /** Whatever is in the reactor, the steps end where {@link ReactorBalance#settled()} says, and quickly. */
    @Test
    void temperatureSettles() {
        for (ReactorCore core : new ReactorCore[] {full(1), corners(), checkered(3), full(3), checkered(5), full(5)}) {
            for (double cooling : new double[] {0, BASIC, 1.5, 2, BEST}) {
                for (int rods = 0; rods <= ReactorBalance.MAX_RODS; rods++) {
                    ReactorBalance balance = balance(core, new FuelTraits(1.5, 1.25, 1.5), cooling, rods);
                    double temperature = 0;
                    for (int step = 0; step < 2000; step++) {
                        temperature = balance.next(temperature);
                        assertTrue(temperature >= 0 && temperature <= ReactorBalance.HOTTEST, "Temperature " + temperature);
                    }
                    assertEquals(balance.settled(), temperature, 0.01, core.letters() + " with cooling " + cooling + " and rods " + rods);
                }
            }
        }
    }

    @Test
    void controlRodsStopTheReaction() {
        ReactorBalance stopped = balance(corners(), PLAIN, BASIC, ReactorBalance.MAX_RODS);
        assertFalse(stopped.isReacting(), "It reacts with all control rods in");
        assertEquals(0, stopped.neutrons(1), "Neutrons");
        assertEquals(0, stopped.fuelWear(), "Wear of the fuel");
        assertTrue(stopped.energy(1) > 0, "The remaining heat makes no energy");
        assertTrue(stopped.next(1) < 1, "It does not get colder");
        // A core that is too hot does better with some of them in.
        ReactorBalance hot = balance(corners(), PLAIN, BASIC, 0);
        ReactorBalance tamed = balance(corners(), PLAIN, BASIC, 6);
        assertTrue(tamed.efficiency(tamed.settled()) > hot.efficiency(hot.settled()), "The control rods do not help a hot core");
    }

    /** Fuel wears by the number of fuel cells and coolant by the heat it carries, whatever else the arrangement does. */
    @Test
    void unitsWear() {
        assertEquals(8, balance(corners(), PLAIN, BASIC, 0).fuelWear(), "Eight fuel cells");
        assertEquals(27, balance(full(3), PLAIN, BASIC, 0).fuelWear(), "A full core");
        assertEquals(4.8, balance(corners(), PLAIN, BASIC, 6).fuelWear(), 1E-9, "With control rods");
        assertEquals(12, balance(corners(), PLAIN, BASIC, 0).coolantWear(1), "Twelve cooling cells at the ideal temperature");
        assertEquals(0, balance(corners(), PLAIN, 0, 0).coolantWear(1), "Without coolant");
    }

    @Test
    void comparatorShowsTheTemperature() {
        assertEquals(0, ReactorBalance.comparator(0));
        assertEquals(8, ReactorBalance.comparator(1));
        assertEquals(15, ReactorBalance.comparator(ReactorBalance.HOTTEST));
    }

    @Test
    void designsSurviveSavingAndResizing() {
        ReactorCore core = corners();
        core.set(1, 1, 1, Cell.OTHER);
        assertEquals(core.letters(), ReactorCore.of(3, 3, core.letters()).letters(), "Saved and loaded");
        ReactorCore larger = core.resized(5, 5);
        assertEquals(Cell.FUEL, larger.at(1, 0, 1), "The corner moves with the middle");
        assertEquals(Cell.OTHER, larger.at(2, 1, 2), "The middle stays in the middle");
        assertEquals(core.letters(), larger.resized(3, 3).letters(), "There and back");
        assertFalse(ReactorCore.isSize(2, 3), "An even width");
        assertFalse(ReactorCore.isSize(3, 1), "Lower than wide");
        assertTrue(ReactorCore.isSize(1, 5), "A slim one");
    }
}
