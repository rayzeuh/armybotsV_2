package fr.armybots.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Gestes de base d'un joueur. */
final class Actions {
    private Actions() {}

    static int find(BotPlayer bot, Item item) {
        var inv = bot.getInventory();
        for (int i = 0; i < 36; i++) if (inv.getItem(i).is(item)) return i;
        return -1;
    }

    /** Prend l'objet en main, en l'amenant dans la barre d'action si besoin. */
    static boolean hold(BotPlayer bot, Item item) {
        int slot = find(bot, item);
        if (slot < 0) return false;
        var inv = bot.getInventory();
        if (slot > 8) {
            var stack = inv.getItem(slot);
            inv.setItem(slot, inv.getItem(7));
            inv.setItem(7, stack);
            slot = 7;
        }
        if (inv.getSelectedSlot() != slot) inv.setSelectedSlot(slot);
        return true;
    }

    static void look(BotPlayer bot, Vec3 point) {
        Vec3 d = point.subtract(bot.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        bot.setYRot(yaw);
        bot.setYHeadRot(yaw);
        bot.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }

    static void use(BotPlayer bot) {
        bot.gameMode.useItem(bot, bot.level(), bot.getMainHandItem(), InteractionHand.MAIN_HAND);
        bot.swing(InteractionHand.MAIN_HAND);
    }

    /** Clic droit sur la face supérieure d'un bloc. */
    static void clickTop(BotPlayer bot, BlockPos pos) {
        Vec3 point = Vec3.atCenterOf(pos).add(0, .5, 0);
        look(bot, point);
        bot.gameMode.useItemOn(bot, bot.level(), bot.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(point, Direction.UP, pos, false));
        bot.swing(InteractionHand.MAIN_HAND);
    }
}
