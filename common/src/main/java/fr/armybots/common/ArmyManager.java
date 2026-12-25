package fr.armybots.common;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.level.block.Blocks;
import fr.armybots.core.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public final class ArmyManager {
    public static final ArmyManager INSTANCE = new ArmyManager();
    public static final int MAX_PER_ARMY = 250, MAX_TOTAL = 500, SPAWNS_PER_TICK = 5;
    /** Utilisé par Paper pour masquer les messages de connexion et de mort. */
    public static final Set<UUID> BOT_IDS = ConcurrentHashMap.newKeySet();

    final Map<Integer, Army> armies = new LinkedHashMap<>();
    private final Deque<Map.Entry<Army, Army.Bot>> spawnQueue = new ArrayDeque<>();
    private int nextId = 1;
    long tick;

    private static final ChatFormatting[] COLORS = {ChatFormatting.RED, ChatFormatting.BLUE, ChatFormatting.GREEN,
            ChatFormatting.YELLOW, ChatFormatting.LIGHT_PURPLE, ChatFormatting.AQUA};

    int total() { return armies.values().stream().mapToInt(a -> a.bots.size()).sum(); }

    String spawn(ServerPlayer owner, int count, int level, int spread, Kit kit, Formation formation) {
        count = Math.max(1, Math.min(MAX_PER_ARMY, count));
        if (total() + count > MAX_TOTAL) return "Limite de " + MAX_TOTAL + " bots atteinte (/army remove all).";
        ServerLevel world = owner.level();
        Army army = new Army(nextId++, kit, formation, world);
        double rad = Math.toRadians(owner.getYRot());
        Vec3 forward = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        // Le centre est placé devant le joueur, sauf pour les cercles qui l'entourent
        boolean around = formation == Formation.CIRCLE;
        Vec3 center = around ? owner.position() : owner.position().add(forward.scale(6 + Math.sqrt(count)));
        Random random = new Random();
        for (Formation.Slot s : formation.slots(count)) {
            Army.Bot bot = new Army.Bot();
            bot.name = Identity.newName(world.getServer());
            bot.skill = SkillProfile.of(level + (spread > 0 ? random.nextInt(2 * spread + 1) - spread : 0));
            bot.personality = Personality.fromSeed(random.nextLong());
            bot.home = ground(world, center.add(right.scale(s.right())).add(forward.scale(s.forward())));
            bot.homeYaw = owner.getYRot() + s.yaw();
            army.bots.add(bot);
            spawnQueue.add(Map.entry(army, bot));
        }
        armies.put(army.id, army);
        return "Armée " + army.id + " : " + count + " bots " + kit.label + ", niveau " + level + " (±" + spread + ").";
    }

    private static Vec3 ground(ServerLevel level, Vec3 p) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = (int) Math.floor(p.y) + 6; y > p.y - 12; y--) {
            pos.set(p.x, y - 1, p.z);
            boolean solid = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
            pos.set(p.x, y, p.z);
            boolean free = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
            if (solid && free) return new Vec3(p.x, y, p.z);
        }
        return p;
    }

    void join(Army army, Army.Bot bot) {
        MinecraftServer server = army.level.getServer();
        UUID uuid = UUIDUtil.createOfflinePlayerUUID(bot.name);
        BOT_IDS.add(uuid);
        GameProfile profile = Identity.profile(uuid, bot.name);
        BotPlayer player = new BotPlayer(server, army.level, profile);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        FakeConnection connection = new FakeConnection();
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        new BotListener(server, connection, player, cookie); // remplace player.connection
        player.teleportTo(army.level, bot.home.x, bot.home.y, bot.home.z, Set.of(), bot.homeYaw, 0, true);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.setHealth(player.getMaxHealth());
        Kits.equip(player, army.kit);
        bot.player = player;
        bot.ai = new BotAI();

        Scoreboard board = server.getScoreboard();
        String teamName = "army" + army.id;
        PlayerTeam team = board.getPlayerTeam(teamName);
        if (team == null) {
            team = board.addPlayerTeam(teamName);
            team.setAllowFriendlyFire(false);
            team.setColor(COLORS[(army.id - 1) % COLORS.length]);
        }
        board.addPlayerToTeam(player.getScoreboardName(), team);
    }

    private void leave(Army.Bot bot) {
        if (bot.player != null) {
            bot.player.connection.onDisconnect(new DisconnectionDetails(Component.literal("Bot retiré")));
            bot.player = null;
        }
    }

    public void tick() {
        tick++;
        for (int i = 0; i < SPAWNS_PER_TICK && !spawnQueue.isEmpty(); i++) {
            var next = spawnQueue.poll();
            join(next.getKey(), next.getValue());
        }
        for (Army army : armies.values()) {
            clean(army, false);
            for (Army.Bot bot : army.bots) {
                if (bot.alive()) bot.ai.tick(this, army, bot);
                else if (bot.player != null) leave(bot); // mort : on le déconnecte
            }
        }
    }

    void order(Army army, Army.Order order) {
        army.order = order;
        army.orderTick = tick;
        if (order != Army.Order.ATTACK) clean(army, true);
        for (Army.Bot bot : army.bots) if (bot.alive()) bot.ai.release(bot.player);
    }

    int revive(Army army) {
        int n = 0;
        for (Army.Bot bot : army.bots) {
            if (!bot.alive() && spawnQueue.stream().noneMatch(e -> e.getValue() == bot)) {
                leave(bot);
                spawnQueue.add(Map.entry(army, bot));
                n++;
            }
        }
        return n;
    }

    /** Retire les blocs posés (les dégâts des explosions, eux, restent). */
    void clean(Army army, boolean all) {
        army.placed.entrySet().removeIf(e -> {
            if (!all && e.getValue() > tick) return false;
            var state = army.level.getBlockState(e.getKey());
            if (state.is(Blocks.COBWEB) || state.is(Blocks.WATER) || state.is(Blocks.OBSIDIAN) || state.is(Blocks.RESPAWN_ANCHOR))
                army.level.setBlockAndUpdate(e.getKey(), Blocks.AIR.defaultBlockState());
            return true;
        });
    }

    void remove(Army army) {
        clean(army, true);
        spawnQueue.removeIf(e -> e.getKey() == army);
        army.bots.forEach(this::leave);
        army.bots.forEach(b -> Identity.release(b.name));
        Scoreboard board = army.level.getServer().getScoreboard();
        PlayerTeam team = board.getPlayerTeam("army" + army.id);
        if (team != null) board.removePlayerTeam(team);
        armies.remove(army.id);
    }

    public void shutdown() {
        new ArrayList<>(armies.values()).forEach(this::remove);
        nextId = 1;
    }
}
