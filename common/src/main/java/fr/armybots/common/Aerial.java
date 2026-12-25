package fr.armybots.common;

import fr.armybots.core.Kit;
import java.util.Random;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Attaques aériennes à la masse : wind charge, ou élytres et fusées. */
final class Aerial {
    enum Phase { NONE, TAKEOFF, CLIMB, APPROACH, FALL }

    private final Random random = new Random();
    Phase phase = Phase.NONE;
    private int ticks, cooldown = 20 + random.nextInt(60);
    private double height;
    private boolean saveLanding;

    void reset(BotPlayer bot) {
        if (bot.isFallFlying()) bot.stopFallFlying();
        if (bot.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) swapChest(bot, Items.NETHERITE_CHESTPLATE);
        phase = Phase.NONE;
    }

    /** true : la manœuvre a le contrôle du bot. */
    boolean tick(Kit kit, Army.Bot self, ServerPlayer target) {
        BotPlayer bot = self.player;
        int level = self.skill.level();
        Vec3 to = target.position().subtract(bot.position());
        double flat = Math.hypot(to.x, to.z);

        if (phase == Phase.NONE) {
            if (cooldown > 0) { cooldown--; return false; }
            boolean elytra = kit == Kit.ELYTRA_MACE && flat < 45 && Actions.find(bot, Items.ELYTRA) >= 0;
            if (!bot.onGround() || flat < 2 || flat > (elytra ? 45 : 9) || random.nextDouble() > .01 + level / 1000.0) return false;
            ticks = 0;
            height = 9 + random.nextDouble() * 10;
            saveLanding = random.nextDouble() < level / 100.0;
            if (elytra) {
                swapChest(bot, Items.ELYTRA);
                bot.jumpFromGround();
                phase = Phase.TAKEOFF;
            } else {
                int slot = Actions.find(bot, Items.WIND_CHARGE);
                if (slot < 0) return false;
                bot.getInventory().getItem(slot).shrink(1);
                // Saut de wind charge simulé : l'impulsion est donnée directement au bot
                double v = Math.min(.6, flat / 11);
                bot.setDeltaMovement(to.x / flat * v, .95 + random.nextDouble() * .35, to.z / flat * v);
                bot.level().sendParticles(ParticleTypes.GUST_EMITTER_SMALL, bot.getX(), bot.getY(), bot.getZ(), 1, 0, 0, 0, 0);
                phase = Phase.FALL;
            }
            return true;
        }

        ticks++;
        if (ticks > 160 || (ticks > 10 && (bot.onGround() || bot.isInWater()))) { finish(bot, level); return false; }
        switch (phase) {
            case TAKEOFF -> {
                if (!bot.onGround() && bot.getDeltaMovement().y < .1 && bot.tryToStartFallFlying()) {
                    rocket(bot);
                    phase = Phase.CLIMB;
                }
            }
            case CLIMB -> {
                Actions.look(bot, bot.getEyePosition().add(to.x / (flat + .1) * 4, 9, to.z / (flat + .1) * 4));
                if (bot.getY() - target.getY() > height || ticks > 45) phase = Phase.APPROACH;
            }
            case APPROACH -> {
                Actions.look(bot, target.position().add((random.nextDouble() - .5) * 4, height * .7, (random.nextDouble() - .5) * 4));
                if (flat > 16 && ticks % 20 == 0) rocket(bot);
                if (flat < 5) {
                    bot.stopFallFlying();
                    swapChest(bot, Items.NETHERITE_CHESTPLATE);
                    bot.setDeltaMovement(to.x * .08, -.1, to.z * .08);
                    phase = Phase.FALL;
                }
            }
            case FALL -> fall(self, target);
            default -> {}
        }
        return true;
    }

    private void fall(Army.Bot self, ServerPlayer target) {
        BotPlayer bot = self.player;
        Actions.hold(bot, Items.MACE);
        // Point le plus proche de la hitbox adverse
        Vec3 eye = bot.getEyePosition();
        var box = target.getBoundingBox();
        Vec3 near = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY),
                Math.clamp(eye.z, box.minZ, box.maxZ));
        Actions.look(bot, near.add((random.nextDouble() - .5) * self.skill.aimErrorDeg() * .06, 0,
                (random.nextDouble() - .5) * self.skill.aimErrorDeg() * .06));
        // Correction de trajectoire en l'air, meilleure avec le niveau
        Vec3 v = bot.getDeltaMovement();
        Vec3 d = target.position().subtract(bot.position());
        double k = .01 + self.skill.level() * .0004;
        bot.setDeltaMovement(v.x + Math.clamp(d.x * .1 - v.x, -k, k), v.y, v.z + Math.clamp(d.z * .1 - v.z, -k, k));

        if (v.y < 0 && bot.fallDistance > 1.5 && eye.distanceTo(near) <= 3.0 && bot.hasLineOfSight(target)) {
            // Stun slam : la hache casse le bouclier, la masse suit dans le même tick
            if (target.isBlocking() && random.nextDouble() < self.skill.level() / 100.0) {
                for (var axe : new net.minecraft.world.item.Item[] {Items.NETHERITE_AXE, Items.DIAMOND_AXE}) {
                    if (Actions.hold(bot, axe)) { bot.attack(target); break; }
                }
                Actions.hold(bot, Items.MACE);
            }
            bot.attack(target);
            bot.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            finish(bot, self.skill.level());
        } else if (saveLanding && bot.fallDistance > 3 && v.y < 0
                && !bot.level().getBlockState(bot.blockPosition().below(2)).isAir()) {
            bot.resetFallDistance(); // wind charge de réception
        }
    }

    private void finish(BotPlayer bot, int level) {
        reset(bot);
        cooldown = 110 - level / 2 + random.nextInt(50);
    }

    private static void rocket(BotPlayer bot) {
        if (Actions.hold(bot, Items.FIREWORK_ROCKET)) Actions.use(bot);
    }

    private static void swapChest(BotPlayer bot, net.minecraft.world.item.Item wanted) {
        int slot = Actions.find(bot, wanted);
        if (slot < 0) return;
        var inv = bot.getInventory();
        var next = inv.getItem(slot);
        inv.setItem(slot, bot.getItemBySlot(EquipmentSlot.CHEST));
        bot.setItemSlot(EquipmentSlot.CHEST, next);
    }
}
