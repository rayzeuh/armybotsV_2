package fr.armybots.core;

public enum Kit {
    SWORD("Sword"), AXE("Axe"), BOW("Bow"), UHC("UHC"), DIA_SMP("Dia SMP"), NETH_SMP("Neth SMP"),
    CRYSTAL("Crystal"), MACE("Masse"), ELYTRA_MACE("Élytra mace");

    public final String label;
    Kit(String label) { this.label = label; }
}
