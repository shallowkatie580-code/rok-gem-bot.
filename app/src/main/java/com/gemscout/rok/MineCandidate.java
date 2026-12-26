package com.gemscout.rok;

/** A mine observation produced by a future, validated vision module. */
public final class MineCandidate {
    public final int level;
    public final boolean occupied;
    public final float confidence;
    public final float distance;

    public MineCandidate(int level, boolean occupied, float confidence, float distance) {
        this.level = level;
        this.occupied = occupied;
        this.confidence = confidence;
        this.distance = distance;
    }
}
