package com.gemscout.rok;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Produces proposed assignments only; it never taps the game UI.
 * A future controller must re-check both states immediately before dispatch.
 */
public final class MarchDispatchPlanner {
    private MarchDispatchPlanner() {}
    public enum MarchState { AVAILABLE, TRAVELLING, GATHERING, RETURNING, UNKNOWN }

    public static final class March {
        public final int id;
        public final MarchState state;
        public March(int id, MarchState state) {
            this.id = id;
            this.state = state == null ? MarchState.UNKNOWN : state;
        }
    }

    public static final class Mine {
        public final String id;
        public final int level;
        public final boolean occupied;
        public final float confidence;
        public final float distance;
        public Mine(String id, int level, boolean occupied, float confidence, float distance) {
            this.id=id; this.level=level; this.occupied=occupied;
            this.confidence=confidence; this.distance=distance;
        }
    }

    public static final class Order {
        public final int marchId;
        public final String mineId;
        public final int mineLevel;
        Order(int marchId, String mineId, int mineLevel) {
            this.marchId=marchId; this.mineId=mineId; this.mineLevel=mineLevel;
        }
    }

    /** Assigns available marches to unique, confidently identified free mines. */
    public static List<Order> plan(List<March> marches, List<Mine> mines, float minConfidence) {
        List<Order> orders = new ArrayList<>();
        if (marches == null || mines == null) return orders;
        List<Mine> ranked = new ArrayList<>();
        for (Mine mine : mines) {
            if (mine == null || mine.id == null || mine.id.trim().isEmpty()) continue;
            if ((mine.level == 1 || mine.level == 2) && !mine.occupied
                    && mine.confidence >= minConfidence && mine.distance >= 0f) ranked.add(mine);
        }
        ranked.sort((a,b) -> {
            int level = Integer.compare(b.level, a.level);
            if (level != 0) return level;
            int distance = Float.compare(a.distance, b.distance);
            return distance != 0 ? distance : Float.compare(b.confidence, a.confidence);
        });
        Set<String> assigned = new HashSet<>();
        for (March march : marches) {
            if (march == null || march.state != MarchState.AVAILABLE) continue;
            for (Mine mine : ranked) if (assigned.add(mine.id)) {
                orders.add(new Order(march.id, mine.id, mine.level));
                break;
            }
        }
        return orders;
    }
}
