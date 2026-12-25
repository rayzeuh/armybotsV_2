package fr.armybots.common;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.MinecraftServer;

/** Pseudos et skins. names.txt : pseudos imposés. skins.txt : comptes dont on copie le skin. */
public final class Identity {
    private Identity() {}

    private static final Random RANDOM = new Random();
    private static final List<Property> SKINS = new CopyOnWriteArrayList<>();
    private static final List<String> NAMES = new ArrayList<>();
    private static final Set<String> USED = new HashSet<>();

    public static void load(Path dir) {
        try {
            Files.createDirectories(dir);
            NAMES.clear();
            NAMES.addAll(lines(dir.resolve("names.txt"), "# Un pseudo par ligne (16 caractères maximum)"));
            List<String> accounts = lines(dir.resolve("skins.txt"), "# Un nom de compte Minecraft par ligne : son skin sera utilisé");
            SKINS.clear();
            Thread thread = new Thread(() -> download(accounts), "armybots-skins");
            thread.setDaemon(true);
            thread.start();
        } catch (IOException e) {
            System.err.println("[ArmyBots] Fichiers illisibles : " + e);
        }
    }

    private static List<String> lines(Path file, String header) throws IOException {
        if (!Files.exists(file)) Files.writeString(file, header + "\n");
        return Files.readAllLines(file).stream().map(String::trim).filter(l -> l.matches("[A-Za-z0-9_]{3,16}")).toList();
    }

    /** API officielle de Mojang, en arrière-plan et lentement pour ne pas être bloqué. */
    private static void download(List<String> accounts) {
        HttpClient http = HttpClient.newHttpClient();
        for (String account : accounts) {
            try {
                String id = get(http, "https://api.mojang.com/users/profiles/minecraft/" + account).get("id").getAsString();
                JsonObject skin = get(http, "https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false")
                        .getAsJsonArray("properties").get(0).getAsJsonObject();
                SKINS.add(new Property("textures", skin.get("value").getAsString(), skin.get("signature").getAsString()));
                Thread.sleep(1500);
            } catch (Exception e) {
                System.err.println("[ArmyBots] Skin introuvable pour " + account + " : " + e);
            }
        }
        System.out.println("[ArmyBots] " + SKINS.size() + " skins chargés.");
    }

    private static JsonObject get(HttpClient http, String url) throws IOException, InterruptedException {
        var response = http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString());
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    static String newName(MinecraftServer server) {
        List<String> free = NAMES.stream().filter(n -> !USED.contains(n.toLowerCase()) && server.getPlayerList().getPlayerByName(n) == null).toList();
        if (!free.isEmpty()) return reserve(free.get(RANDOM.nextInt(free.size())));
        String[] a = {"Dark", "Sky", "Frost", "Zen", "Nova", "Kiro", "Lumi", "Vex", "Ash", "Pyro", "Neo", "Milo", "Raven", "Echo", "Taz", "Yuki", "Blaze", "Orion"};
        String[] b = {"", "wolf", "fox", "_", "craft", "ix", "lord", "zzz", "ito", "blade", "er", "shot", "y", "PvP"};
        while (true) {
            String name = a[RANDOM.nextInt(a.length)] + b[RANDOM.nextInt(b.length)]
                    + (RANDOM.nextInt(3) == 0 ? "" : String.valueOf(RANDOM.nextInt(1000)));
            if (RANDOM.nextInt(4) == 0) name = name.toLowerCase();
            if (name.length() >= 3 && name.length() <= 16 && !USED.contains(name.toLowerCase())
                    && server.getPlayerList().getPlayerByName(name) == null) return reserve(name);
        }
    }

    private static String reserve(String name) { USED.add(name.toLowerCase()); return name; }

    static void release(String name) { USED.remove(name.toLowerCase()); }

    static GameProfile profile(UUID uuid, String name) {
        if (SKINS.isEmpty()) return new GameProfile(uuid, name);
        // Même pseudo = même skin, y compris après un revive
        Property skin = SKINS.get(Math.floorMod(name.hashCode(), SKINS.size()));
        return new GameProfile(uuid, name, new PropertyMap(ImmutableMultimap.of("textures", skin)));
    }
}
