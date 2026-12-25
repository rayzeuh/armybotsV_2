package fr.armybots.core;

/** Limites « humaines » d'un bot. Les valeurs sont interpolées entre les paliers 1, 25, 50, 75 et 100. */
public record SkillProfile(int level, int reactionTicks, double aimErrorDeg, double turnDegPerTick,
                           double chargedChance, double critChance, double wtapChance, int totemDelayTicks,
                           double prediction, double strafeChance, double shieldChance) {

    private static final int[] L = {1, 25, 50, 75, 100};

    private static double at(int level, double... v) {
        for (int i = 1; i < L.length; i++) {
            if (level <= L[i]) {
                double t = (level - L[i - 1]) / (double) (L[i] - L[i - 1]);
                return v[i - 1] + (v[i] - v[i - 1]) * t;
            }
        }
        return v[v.length - 1];
    }

    public static SkillProfile of(int level) {
        int l = Math.max(1, Math.min(100, level));
        return new SkillProfile(l,
                (int) Math.round(at(l, 12, 9, 6, 4.4, 3)),
                at(l, 25, 14, 8, 4, 1.5),
                at(l, 15, 25, 40, 60, 90),
                at(l, .20, .45, .70, .88, .98),
                at(l, .02, .20, .50, .75, .95),
                at(l, .00, .20, .50, .75, .95),
                (int) Math.round(at(l, 30, 18, 10, 6, 3)),
                at(l, 0, 0, .5, .8, 1),
                at(l, .05, .25, .55, .80, .95),
                at(l, .05, .20, .45, .65, .85));
    }
}
