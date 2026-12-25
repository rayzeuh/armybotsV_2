package fr.armybots.core;

import java.util.Random;

/** Traits entre 0 et 1, indépendants du niveau. La même graine redonne le même soldat. */
public record Personality(double aggression, double discipline, double courage, double fidget, boolean strafeLeft) {
    public static Personality fromSeed(long seed) {
        Random r = new Random(seed);
        r.nextLong(); // évite la corrélation entre graines voisines
        return new Personality(r.nextDouble(), r.nextDouble(), r.nextDouble(), r.nextDouble(), r.nextBoolean());
    }

    /** Points de vie (sur 20) sous lesquels le bot décroche pour se soigner. */
    public double healThreshold() { return 6 + (1 - courage) * 8; }
}
