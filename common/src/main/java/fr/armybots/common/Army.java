package fr.armybots.common;

import fr.armybots.core.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public class Army {
    public enum Order { HOLD, ATTACK, REFORM, STOP }

    public static class Bot {
        String name;
        BotPlayer player;
        SkillProfile skill;
        Personality personality;
        Vec3 home;
        float homeYaw;
        BotAI ai = new BotAI();
        boolean alive() { return player != null && player.isAlive() && !player.isRemoved(); }
    }

    final int id;
    final Kit kit;
    final Formation formation;
    final ServerLevel level;
    final List<Bot> bots = new ArrayList<>();
    final Set<UUID> targets = new HashSet<>();
    Order order = Order.HOLD;
    /** Blocs posés par les bots (position -> tick de retrait). */
    final Map<BlockPos, Long> placed = new HashMap<>();
    long orderTick;

    Army(int id, Kit kit, Formation formation, ServerLevel level) {
        this.id = id; this.kit = kit; this.formation = formation; this.level = level;
    }

    long alive() { return bots.stream().filter(Bot::alive).count(); }
}
