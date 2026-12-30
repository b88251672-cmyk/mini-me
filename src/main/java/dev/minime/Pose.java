package dev.minime;

public enum Pose {
    HEAD("Sitzt auf dem Kopf"),
    RIGHT_ARM("Am rechten Arm"),
    SHOULDER("Linke Schulter"),
    PIGGYBACK("Huckepack"),
    FOREARM("Steht auf dem Unterarm"),
    FLOATING("Schwebt rechts"),
    HEADSTAND("Kopfstand"),
    MEDITATION("Meditiert links");

    public final String label;

    Pose(String label) {
        this.label = label;
    }

    public static Pose byId(int id) {
        return values()[Math.floorMod(id, values().length)];
    }
}
