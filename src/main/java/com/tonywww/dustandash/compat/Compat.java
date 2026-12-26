package com.tonywww.dustandash.compat;

import com.tonywww.dustandash.compat.patchouli.ChapterBook;
import com.tonywww.dustandash.content.equipment.curio.OutsideRift;
import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.compat.patchouli.PlatformBooks;

/**
 * The integrations with optional mods. JEI finds {@code platform.compat.jei.DustAndAshJei} by its annotation, and Better Combat
 * only reads data files, so neither of them has to be started here.
 */
public final class Compat {
    private Compat() {
    }

    /** Called once by {@code DustAndAsh.init()}, after the content. */
    public static void bootstrap() {
        if (Platform.isPhysicalClient()) {
            if (PlatformBooks.EXIST && Platform.isModLoaded("patchouli")) {
                ChapterBook.bootstrap();
                PlatformBooks.addOutsideWord();
                PlatformBooks.nameEntry("equipment/outside_rift", OutsideRift::name);
            }
        }
    }
}
