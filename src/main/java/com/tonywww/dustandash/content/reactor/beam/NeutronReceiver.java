package com.tonywww.dustandash.content.reactor.beam;

import net.minecraft.core.Direction;

/** A block entity that does something with the neutrons of a {@link NeutronBeam}. */
public interface NeutronReceiver {
    /** Whether neutrons that fly in {@code direction} get in. Otherwise they pass through it as through any other metal. */
    boolean isOpenTo(Direction direction);

    /**
     * Neutrons arrive that fly in {@code direction}.
     *
     * @param surplus whether they come fresh from a reactor and are lost if nobody takes them. Those of a container are not, so
     *                another container leaves them where they are.
     * @return how many of them it keeps or somebody behind it takes
     */
    int receiveNeutrons(Direction direction, int neutrons, boolean surplus);
}
