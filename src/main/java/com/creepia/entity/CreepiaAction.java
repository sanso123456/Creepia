package com.creepia.entity;

import java.util.Locale;

public enum CreepiaAction {
    IDLE(0),
    BACKSTAB(32, 23), AIR_CHASE(30, 15), FAN(34, 22), COUNTER(100), COUNTER_BLAST(26, 12), METEOR(100, 24),
    DOWNED(28), AWAKEN(80),
    X_BLAST(52, 39), WINK(26, 15), SWORD_CALL(66), DASH(36), SLASH(20, 10), RISING(42, 28), THROW(80), CATCH(14, 6), ULTIMATE(180, 170),
    DEATH(90),
    FLURRY(56, 46), GREAT_SWORD(140, 130), GROUND_WAVE(66, 50), EXECUTION(82, 70), OVERLOAD(214, 206),
    PALM(48, 42), NOVA(52, 40), RIFT(226, 214), KICK(54, 46), COLLAPSE(320, 312);

    private static final CreepiaAction[] VALUES = values();

    public final int length;
    final int free;
    public final String animation = name().toLowerCase(Locale.ROOT);

    CreepiaAction(int length) {
        this(length, length);
    }

    CreepiaAction(int length, int free) {
        this.length = length;
        this.free = free;
    }

    static CreepiaAction byId(int id) {
        return VALUES[id];
    }
}
