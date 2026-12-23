package com.tonywww.dustandash.core;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The mod's id and logger. Bottom layer, so every class may use it. */
public final class ModInfo {
    public static final String MOD_ID = "dustandash";
    public static final Logger LOGGER = LogManager.getLogger("DustAndAsh");

    private ModInfo() {
    }
}
