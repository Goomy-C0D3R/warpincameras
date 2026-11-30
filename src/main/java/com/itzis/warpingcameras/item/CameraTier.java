package com.itzis.warpingcameras.item;

/** Camera tiers and how many teleports each one lasts. */
public enum CameraTier {
    BASIC("basic", 5),
    ADVANCED("advanced", 10),
    ELITE("elite", 20);

    private final String id;
    private final int maxTeleports;

    CameraTier(String id, int maxTeleports) {
        this.id = id;
        this.maxTeleports = maxTeleports;
    }

    public int maxTeleports() {
        return this.maxTeleports;
    }

    public String nameKey() {
        return "camera.warpingcameras.tier." + this.id;
    }
}
