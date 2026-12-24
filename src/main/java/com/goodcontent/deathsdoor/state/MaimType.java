package com.goodcontent.deathsdoor.state;

public enum MaimType {
    CRACKED, BURNT, OPENED, LOW_OXYGEN;
    public String defaultTreatment() { return "deaths_door:care"; }
    public String translationKey() { return "maim.deaths_door." + name().toLowerCase(java.util.Locale.ROOT); }
}
