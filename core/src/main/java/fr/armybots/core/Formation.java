package fr.armybots.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public enum Formation {
    SQUADS("Petites escouades"), BLOB("Un seul grand groupe"), CIRCLE("Cercle"),
    RECTANGLE("Rectangle"), HALF_CIRCLE("Demi-cercle");

    public final String label;
    Formation(String label) { this.label = label; }

    /** right/forward : décalage en blocs par rapport au centre ; yaw : orientation relative en degrés. */
    public record Slot(double right, double forward, float yaw) {}

    private static final double GAP = 1.8;

    public List<Slot> slots(int n) {
        List<Slot> out = new ArrayList<>(n);
        switch (this) {
            case SQUADS -> {
                int squads = (n + 7) / 8, cols = (int) Math.ceil(Math.sqrt(squads * 2.0));
                for (int i = 0; i < n; i++) {
                    int s = i / 8, m = i % 8;
                    double sr = (s % cols - (cols - 1) / 2.0) * 9, sf = -(s / cols) * 7;
                    out.add(new Slot(sr + (m % 4 - 1.5) * GAP, sf - (m / 4) * GAP, 0));
                }
            }
            case BLOB -> {
                // Spirale « tournesol » avec un léger désordre : foule dense et non alignée
                Random r = new Random(n);
                for (int i = 0; i < n; i++) {
                    double rad = 1.15 * Math.sqrt(i + 0.5), a = i * 2.399963;
                    out.add(new Slot(rad * Math.cos(a) + r.nextDouble() * .4 - .2,
                            rad * Math.sin(a) + r.nextDouble() * .4 - .2, r.nextInt(30) - 15));
                }
            }
            case RECTANGLE -> {
                int cols = (int) Math.ceil(Math.sqrt(n * 2.0));
                for (int i = 0; i < n; i++) {
                    out.add(new Slot((i % cols - (cols - 1) / 2.0) * GAP, -(i / cols) * GAP, 0));
                }
            }
            case CIRCLE -> arcs(out, n, 2 * Math.PI);
            case HALF_CIRCLE -> arcs(out, n, Math.PI);
        }
        return out;
    }

    /** Anneaux concentriques. Le demi-cercle creuse vers l'arrière et regarde vers l'avant. */
    private void arcs(List<Slot> out, int n, double span) {
        boolean full = span > Math.PI + .1;
        double radius = Math.max(4, Math.min(n * GAP / span, full ? 10 : 14));
        for (int left = n; left > 0; radius += 2.2) {
            int cap = Math.max(1, (int) (radius * span / GAP) + (full ? 0 : 1));
            int count = Math.min(cap, left);
            for (int i = 0; i < count; i++) {
                double a = full ? i * span / count : count == 1 ? Math.PI / 2 : i * span / (count - 1);
                double right = radius * Math.cos(a), back = radius * Math.sin(a);
                float yaw = full ? (float) Math.toDegrees(Math.atan2(right, -back)) : 0;
                out.add(new Slot(right, -back, yaw));
            }
            left -= count;
        }
    }
}
