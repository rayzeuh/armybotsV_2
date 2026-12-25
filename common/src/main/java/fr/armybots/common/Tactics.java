package fr.armybots.common;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Toiles, eau, crystaux et ancres. */
final class Tactics {
    private final Random random = new Random();
    private int webCooldown, waterWait, step, wait;
    private BlockPos water, spot;
    private boolean anchor;

    void reset() { step = 0; spot = null; }

    /** Sort d'une toile avec de l'eau puis la récupère. Renvoie true tant que le bot est occupé. */
    boolean water(ArmyManager manager, Army army, Army.Bot self) {
        BotPlayer bot = self.player;
        if (water != null) {
            if (--waterWait > 0) return false;
            if (Actions.hold(bot, Items.BUCKET)) {
                Actions.look(bot, Vec3.atCenterOf(water));
                Actions.use(bot);
            }
            water = null;
            return true;
        }
        BlockPos feet = bot.blockPosition();
        boolean stuck = bot.level().getBlockState(feet).is(Blocks.COBWEB) || bot.level().getBlockState(feet.above()).is(Blocks.COBWEB);
        if (!stuck) { waterWait = 0; return false; }
        if (++waterWait < self.skill.reactionTicks() * 2 || !Actions.hold(bot, Items.WATER_BUCKET)) return false;
        bot.setXRot(90);
        Actions.use(bot);
        water = feet;
        army.placed.put(feet.immutable(), manager.tick + 100);
        waterWait = 8;
        return true;
    }

    /** Pose une toile dans les pieds de l'adversaire. */
    boolean web(ArmyManager manager, Army army, Army.Bot self, ServerPlayer target) {
        if (webCooldown > 0) { webCooldown--; return false; }
        BotPlayer bot = self.player;
        BlockPos pos = target.blockPosition();
        if (random.nextDouble() > self.skill.level() / 100.0 * .15 || bot.distanceTo(target) > 4
                || !bot.level().getBlockState(pos).isAir() || !solid(bot.level(), pos.below())
                || !Actions.hold(bot, Items.COBWEB)) return false;
        Actions.clickTop(bot, pos.below());
        army.placed.put(pos.immutable(), manager.tick + 200);
        webCooldown = 160 - self.skill.level();
        return true;
    }

    /** Cycle crystal (obsidienne, cristal, frappe) ou ancre (pose, charge, explosion). */
    boolean explosives(ArmyManager manager, Army army, Army.Bot self, ServerPlayer target) {
        BotPlayer bot = self.player;
        Level level = bot.level();
        if (bot.distanceTo(target) > 6) { reset(); return false; }
        if (wait > 0) { wait--; return true; }
        int delay = 1 + self.skill.reactionTicks() / 2;

        if (step == 0) {
            anchor = level.dimension() != Level.NETHER && random.nextInt(3) == 0;
            spot = findSpot(army, self, target);
            if (spot == null) return false;
            step = 1;
        }
        // spot = bloc support ; au-dessus de lui : le cristal ou l'ancre
        if (bot.getEyePosition().distanceTo(Vec3.atCenterOf(spot)) > 4.8) { reset(); return false; }
        BlockPos above = spot.above();
        if (anchor) {
            if (step == 1) {
                if (!Actions.hold(bot, Items.RESPAWN_ANCHOR)) { reset(); return false; }
                Actions.clickTop(bot, spot);
                army.placed.put(above.immutable(), manager.tick + 200);
                step = 2;
            } else if (!level.getBlockState(above).is(Blocks.RESPAWN_ANCHOR)) {
                reset();
            } else if (step == 2) {
                if (!Actions.hold(bot, Items.GLOWSTONE)) { reset(); return false; }
                Actions.clickTop(bot, above);
                step = 3;
            } else {
                Actions.hold(bot, bot.getInventory().getItem(0).getItem()); // épée : déclenche l'explosion
                Actions.clickTop(bot, above);
                reset();
            }
        } else {
            if (step == 1) {
                if (!level.getBlockState(spot).is(Blocks.OBSIDIAN) && !level.getBlockState(spot).is(Blocks.BEDROCK)) {
                    if (!Actions.hold(bot, Items.OBSIDIAN)) { reset(); return false; }
                    Actions.clickTop(bot, spot.below());
                    army.placed.put(spot.immutable(), manager.tick + 300);
                }
                step = 2;
            } else if (step == 2) {
                if (!Actions.hold(bot, Items.END_CRYSTAL)) { reset(); return false; }
                Actions.clickTop(bot, spot);
                step = 3;
            } else {
                var crystals = level.getEntitiesOfClass(EndCrystal.class, new AABB(above).inflate(.5));
                if (!crystals.isEmpty()) {
                    Actions.look(bot, crystals.get(0).position().add(0, .5, 0));
                    bot.attack(crystals.get(0));
                    bot.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                reset();
            }
        }
        wait = delay;
        return true;
    }

    /** Cherche un support près de la cible : obsidienne à poser (air sur sol solide) ou déjà là. */
    private BlockPos findSpot(Army army, Army.Bot self, ServerPlayer target) {
        BotPlayer bot = self.player;
        Level level = bot.level();
        BlockPos base = target.blockPosition();
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-2, -1, -2), base.offset(2, 0, 2))) {
            BlockPos above = p.above();
            boolean ready = !anchor && (level.getBlockState(p).is(Blocks.OBSIDIAN) || level.getBlockState(p).is(Blocks.BEDROCK));
            boolean placeable = level.getBlockState(p).isAir() && solid(level, p.below());
            if (!(anchor ? solid(level, p) : ready || placeable) || !level.getBlockState(above).isAir()) continue;
            AABB space = new AABB(anchor || ready ? above : p).minmax(new AABB(above));
            if (!level.getEntitiesOfClass(ServerPlayer.class, space).isEmpty()) continue;
            double self2 = bot.position().distanceTo(Vec3.atCenterOf(above));
            if (bot.getEyePosition().distanceTo(Vec3.atCenterOf(p)) > 4.5) continue;
            // Les bons joueurs ne se font pas sauter avec, ni leurs alliés
            if (self.skill.level() > 40 && (self2 < 2 || army.bots.stream().anyMatch(o -> o != self && o.alive()
                    && o.player.position().distanceTo(Vec3.atCenterOf(above)) < 3))) continue;
            double score = target.position().distanceTo(Vec3.atCenterOf(above)) - (ready ? 1 : 0);
            if (score < bestScore) { bestScore = score; best = p.immutable(); }
        }
        return best;
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
