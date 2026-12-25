package fr.armybots.common;

import fr.armybots.core.Kit;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Contenu des kits. Modifie ce fichier pour les ajuster. */
public final class Kits {
    private Kits() {}

    static void equip(BotPlayer bot, Kit kit) {
        var inv = bot.getInventory();
        inv.clearContent();
        boolean neth = kit == Kit.NETH_SMP || kit == Kit.CRYSTAL || kit == Kit.MACE || kit == Kit.ELYTRA_MACE;
        armor(bot, EquipmentSlot.HEAD, neth ? Items.NETHERITE_HELMET : Items.DIAMOND_HELMET);
        armor(bot, EquipmentSlot.CHEST, neth ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE);
        armor(bot, EquipmentSlot.LEGS, neth ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS);
        armor(bot, EquipmentSlot.FEET, neth ? Items.NETHERITE_BOOTS : Items.DIAMOND_BOOTS);

        // Emplacement 0 : arme principale. Le reste est pris en main à la demande (BotAI.hold)
        ItemStack sword = ench(bot, new ItemStack(neth ? Items.NETHERITE_SWORD : Items.DIAMOND_SWORD), Enchantments.SHARPNESS, neth ? 5 : 3);
        ItemStack axe = new ItemStack(neth ? Items.NETHERITE_AXE : Items.DIAMOND_AXE);
        inv.setItem(0, kit == Kit.AXE ? axe.copy() : sword);
        boolean totems = kit == Kit.NETH_SMP || kit == Kit.CRYSTAL || kit == Kit.MACE || kit == Kit.ELYTRA_MACE;
        // Tous les kits ont un bouclier, pour se protéger des attaques venant d'en haut
        if (totems) { totems(bot, kit == Kit.CRYSTAL ? 8 : 3); inv.setItem(35, new ItemStack(Items.SHIELD)); }
        else bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        switch (kit) {
            case SWORD -> {}
            case AXE -> bow(bot, 1, 16);
            case BOW -> bow(bot, 4, 64);
            case UHC -> { add(bot, axe); bow(bot, 2, 32); add(bot, Items.GOLDEN_APPLE, 8); web(bot, 8); }
            case DIA_SMP, NETH_SMP -> {
                add(bot, axe); add(bot, Items.GOLDEN_APPLE, 32); web(bot, 16);
                for (int i = 20; i < 30; i++) inv.setItem(i + 3, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING));
            }
            case CRYSTAL -> {
                add(bot, Items.END_CRYSTAL, 64); add(bot, Items.OBSIDIAN, 64);
                add(bot, Items.RESPAWN_ANCHOR, 64); add(bot, Items.GLOWSTONE, 64);
                add(bot, Items.GOLDEN_APPLE, 32);
            }
            case MACE, ELYTRA_MACE -> {
                add(bot, ench(bot, new ItemStack(Items.MACE), Enchantments.DENSITY, 5));
                add(bot, axe); add(bot, Items.GOLDEN_APPLE, 16); add(bot, Items.WIND_CHARGE, 64);
                if (kit == Kit.ELYTRA_MACE) { add(bot, Items.ELYTRA, 1); add(bot, Items.FIREWORK_ROCKET, 64); }
            }
        }
        inv.setSelectedSlot(0);
    }

    /** Première case libre (l'inventaire est rempli dans l'ordre). */
    private static void add(BotPlayer bot, ItemStack stack) {
        var inv = bot.getInventory();
        for (int i = 1; i < 36; i++) if (inv.getItem(i).isEmpty()) { inv.setItem(i, stack); return; }
    }

    private static void add(BotPlayer bot, Item item, int n) { add(bot, new ItemStack(item, n)); }

    private static void web(BotPlayer bot, int n) { add(bot, Items.COBWEB, n); add(bot, Items.WATER_BUCKET, 1); }

    private static void bow(BotPlayer bot, int power, int arrows) {
        add(bot, ench(bot, new ItemStack(Items.BOW), Enchantments.POWER, power));
        add(bot, Items.ARROW, arrows);
    }

    private static void totems(BotPlayer bot, int n) {
        bot.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        for (int i = 9; i < 9 + n; i++) bot.getInventory().setItem(i + 10, new ItemStack(Items.TOTEM_OF_UNDYING));
    }

    private static void armor(BotPlayer bot, EquipmentSlot slot, Item item) {
        bot.setItemSlot(slot, ench(bot, new ItemStack(item), Enchantments.PROTECTION, 4));
    }

    private static ItemStack ench(BotPlayer bot, ItemStack stack, ResourceKey<Enchantment> key, int level) {
        var registry = bot.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        stack.enchant(registry.getOrThrow(key), level);
        return stack;
    }
}
