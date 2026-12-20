package com.bettercontent.betterdeathsdoor.api;

/** Dedicated-server-safe presence marker for the optional death-recap scout bridge. */
public final class ScoutBridgeContract {
    private ScoutBridgeContract() {}
    public static int version() { return 1; }
    /** Optional extension of the v1 recap bridge; older v1 builds lack this method. */
    public static boolean supportsDeathSpectator() { return true; }
}
