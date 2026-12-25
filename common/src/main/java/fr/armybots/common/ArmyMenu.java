package fr.armybots.common;

import fr.armybots.core.*;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Interface en coffre : côté serveur uniquement, aucun mod nécessaire sur le client. */
public final class ArmyMenu extends ChestMenu {
    private static final class Choice {
        int count = 20, level = 50, spread = 10;
        Kit kit = Kit.SWORD;
        Formation formation = Formation.SQUADS;
    }
    private static final Map<UUID, Choice> CHOICES = new HashMap<>();
    private static final Item[] KIT_ICONS = {Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.BOW, Items.GOLDEN_APPLE,
            Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE, Items.END_CRYSTAL, Items.MACE, Items.ELYTRA};
    private static final Item[] FORM_ICONS = {Items.WHITE_BANNER, Items.SLIME_BALL, Items.CLOCK, Items.PAINTING, Items.BOWL};
    private static final int[] COUNT_STEPS = {-50, -10, -1, 0, 1, 10, 50};
    private static final int[] LEVEL_STEPS = {-25, -10, -1, 0, 1, 10, 25};

    private final SimpleContainer box;
    private final Choice choice;

    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) ->
                new ArmyMenu(id, inv, new SimpleContainer(54), CHOICES.computeIfAbsent(p.getUUID(), u -> new Choice())),
                Component.literal("Créer une armée")));
    }

    private ArmyMenu(int id, Inventory inv, SimpleContainer box, Choice choice) {
        super(MenuType.GENERIC_9x6, id, inv, box, 6);
        this.box = box;
        this.choice = choice;
        draw();
    }

    private void draw() {
        box.clearContent();
        for (Kit k : Kit.values()) put(k.ordinal(), KIT_ICONS[k.ordinal()], (k == choice.kit ? "▶ " : "") + "Kit : " + k.label, k == choice.kit);
        for (Formation f : Formation.values()) put(11 + f.ordinal(), FORM_ICONS[f.ordinal()], (f == choice.formation ? "▶ " : "") + f.label, f == choice.formation);
        for (int i = 0; i < 7; i++) {
            if (i == 3) continue;
            put(19 + i, COUNT_STEPS[i] < 0 ? Items.RED_DYE : Items.LIME_DYE, "Effectif " + (COUNT_STEPS[i] > 0 ? "+" : "") + COUNT_STEPS[i], false);
            put(28 + i, LEVEL_STEPS[i] < 0 ? Items.RED_DYE : Items.LIME_DYE, "Niveau " + (LEVEL_STEPS[i] > 0 ? "+" : "") + LEVEL_STEPS[i], false);
        }
        put(22, Items.PLAYER_HEAD, "Effectif : " + choice.count, false);
        put(31, Items.EXPERIENCE_BOTTLE, "Niveau : " + choice.level, false);
        put(40, Items.COMPARATOR, "Variation entre bots : ±" + choice.spread + " (clic)", false);
        put(49, Items.EMERALD_BLOCK, "FAIRE APPARAÎTRE", true);
    }

    private void put(int slot, Item item, String name, boolean glint) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        if (glint) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        box.setItem(slot, stack);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // On n'appelle jamais super : aucun objet ne peut être pris
        if (type == ClickType.PICKUP && player instanceof ServerPlayer sp) {
            if (slot >= 0 && slot < 9) choice.kit = Kit.values()[slot];
            else if (slot >= 11 && slot < 16) choice.formation = Formation.values()[slot - 11];
            else if (slot >= 19 && slot < 26) choice.count = Math.max(1, Math.min(ArmyManager.MAX_PER_ARMY, choice.count + COUNT_STEPS[slot - 19]));
            else if (slot >= 28 && slot < 35) choice.level = Math.max(1, Math.min(100, choice.level + LEVEL_STEPS[slot - 28]));
            else if (slot == 40) choice.spread = (choice.spread + 5) % 35;
            else if (slot == 49) {
                sp.closeContainer();
                sp.sendSystemMessage(Component.literal(ArmyManager.INSTANCE.spawn(sp, choice.count, choice.level, choice.spread, choice.kit, choice.formation)));
                return;
            }
            draw();
        }
        sendAllDataToRemote();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
