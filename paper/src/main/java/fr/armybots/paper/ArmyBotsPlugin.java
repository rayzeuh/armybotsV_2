package fr.armybots.paper;

import fr.armybots.common.ArmyCommands;
import fr.armybots.common.ArmyManager;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Collection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ArmyBotsPlugin extends JavaPlugin implements Listener {
    @Override
    public void onEnable() {
        fr.armybots.common.Identity.load(getDataFolder().toPath());
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, ArmyManager.INSTANCE::tick, 1, 1);
        registerCommand("army", "Gérer les armées de bots", new BasicCommand() {
            @Override
            public void execute(CommandSourceStack source, String[] args) {
                ServerPlayer sender = source.getSender() instanceof Player p ? ((CraftPlayer) p).getHandle() : null;
                ArmyCommands.run(MinecraftServer.getServer(), sender, args, source.getSender()::sendMessage);
            }

            @Override
            public Collection<String> suggest(CommandSourceStack source, String[] args) {
                return ArmyCommands.suggest(MinecraftServer.getServer(), args);
            }

            @Override
            public String permission() { return "armybots.use"; }
        });
    }

    @Override
    public void onDisable() { ArmyManager.INSTANCE.shutdown(); }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        if (ArmyManager.BOT_IDS.contains(e.getPlayer().getUniqueId())) e.joinMessage(null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (ArmyManager.BOT_IDS.contains(e.getPlayer().getUniqueId())) e.quitMessage(null);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (ArmyManager.BOT_IDS.contains(e.getEntity().getUniqueId())) e.deathMessage(null);
    }
}
