package fr.armybots.common;

import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * Un vrai client applique lui-même le recul envoyé par le serveur.
 * On intercepte donc ce paquet pour que le bot subisse le knockback (sans mixin).
 */
public class BotListener extends ServerGamePacketListenerImpl {
    public BotListener(MinecraftServer server, Connection connection, BotPlayer bot, CommonListenerCookie cookie) {
        super(server, connection, bot, cookie);
    }

    @Override
    public void send(Packet<?> packet) {
        if (packet instanceof ClientboundSetEntityMotionPacket motion && motion.getId() == player.getId()) {
            ((BotPlayer) player).pendingVelocity = motion.getMovement();
        }
    }
}
