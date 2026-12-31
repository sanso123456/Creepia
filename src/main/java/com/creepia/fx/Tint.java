package com.creepia.fx;

public enum Tint {
    FIRE, VOLT, VOID;

    private static final Tint[] VALUES = values();

    static Tint byId(int id) {
        return VALUES[Math.floorMod(id, VALUES.length)];
    }
}
