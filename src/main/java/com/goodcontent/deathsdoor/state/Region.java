package com.goodcontent.deathsdoor.state;

public enum Region {
    HEAD, TORSO, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG;
    public String translationKey() { return "region.deaths_door." + name().toLowerCase(java.util.Locale.ROOT); }
}
