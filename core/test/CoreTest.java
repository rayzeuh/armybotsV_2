import fr.armybots.core.*;

public class CoreTest {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    public static void main(String[] args) {
        for (Formation f : Formation.values()) {
            for (int n = 1; n <= 250; n++) {
                var s = f.slots(n);
                check(s.size() == n, f + " taille " + n);
                double min = 99;
                for (int i = 0; i < n; i++)
                    for (int j = i + 1; j < n; j++)
                        min = Math.min(min, Math.hypot(s.get(i).right() - s.get(j).right(), s.get(i).forward() - s.get(j).forward()));
                check(min > 0.8, f + " superposition n=" + n + " min=" + min);
            }
        }
        for (int l = 2; l <= 100; l++) {
            SkillProfile a = SkillProfile.of(l - 1), b = SkillProfile.of(l);
            check(b.reactionTicks() <= a.reactionTicks() && b.aimErrorDeg() <= a.aimErrorDeg()
                    && b.critChance() >= a.critChance(), "progression " + l);
        }
        check(Personality.fromSeed(42).equals(Personality.fromSeed(42)), "graine");
        System.out.println("Tests du coeur OK");
    }
}
