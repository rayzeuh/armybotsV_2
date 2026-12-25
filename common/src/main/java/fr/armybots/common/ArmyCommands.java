package fr.armybots.common;

import fr.armybots.core.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Commande /army, identique sur Paper et Fabric. */
public final class ArmyCommands {
    private ArmyCommands() {}

    private static final List<String> SUBS = List.of("menu", "spawn", "attack", "reform", "stop", "list", "revive", "remove", "help");

    private static final String HELP = """
            /army menu : interface de création
            /army spawn <nombre> <niveau> <kit> <formation> [variation]
            /army attack <cibles...> [by <id>] : pseudos, @a, team:<nom>, army:<id>
            /army reform [id] : retour à la formation initiale
            /army stop [id] : arrêt immédiat
            /army revive [id] : fait revenir les morts
            /army remove <id|all>
            /army list""";

    public static void run(MinecraftServer server, ServerPlayer sender, String[] args, Consumer<String> out) {
        ArmyManager m = ArmyManager.INSTANCE;
        String sub = args.length == 0 ? "menu" : args[0].toLowerCase(Locale.ROOT);
        try {
            switch (sub) {
                case "menu" -> {
                    if (sender == null) out.accept("Réservé aux joueurs.");
                    else ArmyMenu.open(sender);
                }
                case "spawn" -> {
                    if (sender == null) { out.accept("Réservé aux joueurs."); return; }
                    if (args.length < 5) { out.accept(HELP); return; }
                    out.accept(m.spawn(sender, Integer.parseInt(args[1]), Integer.parseInt(args[2]),
                            args.length > 5 ? Math.max(0, Math.min(50, Integer.parseInt(args[5]))) : 0,
                            Kit.valueOf(args[3].toUpperCase(Locale.ROOT)), Formation.valueOf(args[4].toUpperCase(Locale.ROOT))));
                }
                case "attack" -> attack(server, args, out);
                case "reform", "stop", "revive" -> {
                    for (Army a : select(args.length > 1 ? args[1] : "all")) {
                        if (sub.equals("revive")) out.accept("Armée " + a.id + " : " + m.revive(a) + " bots de retour.");
                        else {
                            m.order(a, sub.equals("stop") ? Army.Order.STOP : Army.Order.REFORM);
                            out.accept("Armée " + a.id + (sub.equals("stop") ? " : arrêt." : " : reformation."));
                        }
                    }
                }
                case "remove" -> {
                    if (args.length < 2) { out.accept(HELP); return; }
                    for (Army a : select(args[1])) { m.remove(a); out.accept("Armée " + a.id + " retirée."); }
                }
                case "list" -> {
                    if (m.armies.isEmpty()) out.accept("Aucune armée.");
                    for (Army a : m.armies.values())
                        out.accept("Armée " + a.id + " : " + a.alive() + "/" + a.bots.size() + " " + a.kit.label + ", " + a.order);
                }
                default -> out.accept(HELP);
            }
        } catch (IllegalArgumentException e) {
            out.accept("Argument invalide. " + HELP);
        }
    }

    private static List<Army> select(String which) {
        var armies = ArmyManager.INSTANCE.armies;
        if (which.equals("all")) return new ArrayList<>(armies.values());
        Army a = armies.get(Integer.parseInt(which));
        if (a == null) throw new IllegalArgumentException("armée inconnue");
        return List.of(a);
    }

    private static void attack(MinecraftServer server, String[] args, Consumer<String> out) {
        Set<UUID> targets = new HashSet<>();
        String by = "all";
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("by") && i + 1 < args.length) by = args[++i];
            else if (arg.equals("@a")) {
                // @a = tous les vrais joueurs
                for (ServerPlayer p : server.getPlayerList().getPlayers()) if (!(p instanceof BotPlayer)) targets.add(p.getUUID());
            } else if (arg.startsWith("army:")) {
                for (Army.Bot b : select(arg.substring(5)).stream().flatMap(a -> a.bots.stream()).toList())
                    if (b.alive()) targets.add(b.player.getUUID());
            } else if (arg.startsWith("team:")) {
                for (ServerPlayer p : server.getPlayerList().getPlayers())
                    if (p.getTeam() != null && p.getTeam().getName().equals(arg.substring(5))) targets.add(p.getUUID());
            } else {
                ServerPlayer p = server.getPlayerList().getPlayerByName(arg);
                if (p == null) out.accept("Joueur introuvable : " + arg);
                else targets.add(p.getUUID());
            }
        }
        if (targets.isEmpty()) { out.accept("Aucune cible."); return; }
        for (Army a : select(by)) {
            a.targets.clear();
            a.targets.addAll(targets);
            // Une armée ne s'attaque pas elle-même
            a.bots.forEach(b -> { if (b.alive()) a.targets.remove(b.player.getUUID()); });
            if (a.targets.isEmpty()) continue;
            ArmyManager.INSTANCE.order(a, Army.Order.ATTACK);
            out.accept("Armée " + a.id + " attaque " + a.targets.size() + " cible(s).");
        }
    }

    public static List<String> suggest(MinecraftServer server, String[] args) {
        int n = args.length;
        List<String> options = new ArrayList<>();
        if (n <= 1) options.addAll(SUBS);
        else if (args[0].equals("spawn")) {
            if (n == 4) for (Kit k : Kit.values()) options.add(k.name().toLowerCase(Locale.ROOT));
            if (n == 5) for (Formation f : Formation.values()) options.add(f.name().toLowerCase(Locale.ROOT));
        } else if (args[0].equals("attack")) {
            options.add("@a"); options.add("by");
            ArmyManager.INSTANCE.armies.keySet().forEach(i -> options.add("army:" + i));
            for (ServerPlayer p : server.getPlayerList().getPlayers()) if (!(p instanceof BotPlayer)) options.add(p.getScoreboardName());
        }
        String typed = n == 0 ? "" : args[n - 1];
        return options.stream().filter(o -> o.startsWith(typed)).toList();
    }
}
