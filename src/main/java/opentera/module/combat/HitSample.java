package opentera.module.combat;

final class HitSample {
    final double time;
    final double at;
    final double previous;
    final long ticks;
    final boolean judged;
    final boolean aimed;

    HitSample(double time, double at, double previous, long ticks, boolean judged, boolean aimed) {
        this.time = time;
        this.at = at;
        this.previous = previous;
        this.ticks = ticks;
        this.judged = judged;
        this.aimed = aimed;
    }
}
