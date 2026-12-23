package opentera.game.input;

import java.util.concurrent.ThreadLocalRandom;

public class ClickUtils {
    private static final long SEED = ThreadLocalRandom.current().nextLong();

    private static final long CPS_STRIDE = 0x9E3779B97F4A7C15L;
    private static final long SECOND_STRIDE = 0xC2B2AE3D27D4EB4FL;
    private static final long MIX_MULTIPLIER_1 = 0xBF58476D1CE4E5B9L;
    private static final long MIX_MULTIPLIER_2 = 0x94D049BB133111EBL;
    private static final double UNIT_INTERVAL_STEP = 0x1.0p-53;

    private static double sample(int cps, int second, int index) {
        long value = SEED + cps * CPS_STRIDE + second * SECOND_STRIDE + index;
        return (mix64(value) >>> 11) * UNIT_INTERVAL_STEP;
    }

    private static long mix64(long value) {
        value = (value ^ (value >>> 30)) * MIX_MULTIPLIER_1;
        value = (value ^ (value >>> 27)) * MIX_MULTIPLIER_2;
        return value ^ (value >>> 31);
    }

    private static int clicksThisSecond(int cps, double variance, int second) {
        if (variance <= 0) return cps;
        double u = Math.max(sample(cps, second, -1), UNIT_INTERVAL_STEP);
        double normal = Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * sample(cps, second, -2));
        return Math.max(0, Math.min(20, (int) Math.round(cps + normal * Math.sqrt(variance))));
    }

    private static int mask(int cps, double variance, int second) {
        int count = clicksThisSecond(cps, variance, second);
        if (count <= 0) return 0;
        double spacing = 20.0 / count;
        int ticks = 0;
        for (int i = 0; i < count; i++) {
            int start = (int) Math.round(i * spacing + (sample(cps, second, i) - 0.5) * 2);
            for (int offset = 0; offset < 20; offset++) {
                int bit = 1 << Math.floorMod(start + offset, 20);
                if ((ticks & bit) != 0) continue;
                ticks |= bit;
                break;
            }
        }
        return ticks;
    }

    public static boolean shouldClick(int cps, double variance, int tick) {
        if (cps <= 0) return false;
        if (cps >= 20 && variance <= 0) return true;
        int ticks = mask(cps, variance, Math.floorDiv(tick, 20));
        return (ticks & (1 << Math.floorMod(tick, 20))) != 0;
    }
}
