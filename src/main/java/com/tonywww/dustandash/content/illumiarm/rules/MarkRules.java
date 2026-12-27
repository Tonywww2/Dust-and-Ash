package com.tonywww.dustandash.content.illumiarm.rules;

import org.jetbrains.annotations.Nullable;

/** What becomes of the mark on a target when it is hit with an element. */
public final class MarkRules {
    /** What happens. */
    public enum Outcome {
        /** The target gets the mark of the element, whatever it had. */
        MARKED,
        /** It has that mark already, which lasts anew. */
        RENEWED,
        /** The two react, and the mark stays and gets stronger. */
        STRENGTHENED,
        /** The two react, and the mark is used up. */
        USED_UP,
        /** The two would react, but the last time was only a moment ago. The mark stays as it is. */
        TOO_EARLY
    }

    private MarkRules() {
    }

    /**
     * @param mark     the mark that is there, or null
     * @param reacts   whether that mark and the element react, in this order
     * @param keeps    whether the mark survives it
     * @param mayReact whether it is time for another reaction
     */
    public static Outcome of(@Nullable String mark, String element, boolean reacts, boolean keeps, boolean mayReact) {
        if (mark == null) {
            return Outcome.MARKED;
        }
        if (mark.equals(element)) {
            return Outcome.RENEWED;
        }
        if (!reacts) {
            return Outcome.MARKED;
        }
        if (!mayReact) {
            return Outcome.TOO_EARLY;
        }
        return keeps ? Outcome.STRENGTHENED : Outcome.USED_UP;
    }
}
