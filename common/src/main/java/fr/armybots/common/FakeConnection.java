package fr.armybots.common;

import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;

/** Connexion sans réseau : tout ce qui est envoyé au bot est jeté. */
public class FakeConnection extends Connection {
    public FakeConnection() {
        super(PacketFlow.SERVERBOUND);
        // Recherche par type : fonctionne quels que soient les noms à l'exécution
        SocketAddress address = new InetSocketAddress("127.0.0.1", 0);
        for (Field f : Connection.class.getDeclaredFields()) {
            try {
                if (f.getType() == Channel.class) { f.setAccessible(true); f.set(this, new EmbeddedChannel()); }
                else if (f.getType() == SocketAddress.class) { f.setAccessible(true); f.set(this, address); }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @Override public void send(Packet<?> packet, ChannelFutureListener listener, boolean flush) {}
    @Override public void setReadOnly() {}
    @Override public void handleDisconnection() {}
    @Override public void setListenerForServerboundHandshake(PacketListener listener) {}
    @Override public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> info, T listener) {}
}
