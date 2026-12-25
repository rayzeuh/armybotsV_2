package fr.armybots.common;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class BotPlayer extends ServerPlayer {
    Vec3 pendingVelocity;

    public BotPlayer(MinecraftServer server, ServerLevel level, GameProfile profile) {
        super(server, level, profile, ClientInformation.createDefault());
        getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7f); // toutes les couches du skin
    }

    /** Sans client, personne ne calcule la chute : indispensable pour les coups de masse. */
    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        doCheckFallDamage(0.0, y, 0.0, onGround);
    }

    @Override
    public void tick() {
        if (pendingVelocity != null) {
            setDeltaMovement(pendingVelocity);
            pendingVelocity = null;
        }
        if (tickCount % 10 == 0 && connection != null) {
            connection.resetPosition();
            level().getChunkSource().move(this);
        }
        resetLastActionTime();
        super.tick();
        doTick(); // normalement appelé par la connexion réseau
    }

    @Override
    public void die(DamageSource cause) {
        getInventory().clearContent(); // pas de centaines d'objets au sol
        super.die(cause);
    }
}
