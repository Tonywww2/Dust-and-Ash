package com.tonywww.dustandash.content.illumiarm.rules;

import java.util.HashSet;
import java.util.List;

/** What fits on an Illumiarm. */
public final class LoadoutRules {
    /** Why something does not fit. The names are part of the translations. */
    public enum Problem {
        NO_SLOT,
        TOO_EXPENSIVE,
        TWICE;

        /** The end of the translation key. */
        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private LoadoutRules() {
    }

    /** Whether these forms fit; null if they do. */
    public static Problem forms(int slots, List<String> forms) {
        return new HashSet<>(forms).size() < forms.size() ? Problem.TWICE : forms.size() > slots ? Problem.NO_SLOT : null;
    }

    /** Whether these petals fit; null if they do. */
    public static Problem petals(int most, List<String> petals, int cost) {
        return new HashSet<>(petals).size() < petals.size() ? Problem.TWICE : cost > most ? Problem.TOO_EXPENSIVE : null;
    }
}
