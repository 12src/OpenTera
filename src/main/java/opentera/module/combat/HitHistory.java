package opentera.module.combat;

import java.util.ArrayDeque;
import java.util.Deque;

final class HitHistory {
    final Deque<Double> attackTimes;
    double lastHurtTime;
    String entityName;
    HitSample latestSample;

    HitHistory() {
        this.attackTimes = new ArrayDeque<>();
        this.lastHurtTime = Double.NaN;
    }
}
