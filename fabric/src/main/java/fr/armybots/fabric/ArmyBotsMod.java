package fr.armybots.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import fr.armybots.common.ArmyCommands;
import fr.armybots.common.ArmyManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class ArmyBotsMod implements ModInitializer {
    @Override
    public void onInitialize() {
        fr.armybots.common.Identity.load(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("armybots"));
        ServerTickEvents.END_SERVER_TICK.register(server -> ArmyManager.INSTANCE.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> ArmyManager.INSTANCE.shutdown());
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
                Commands.literal("army")
                        .requires(source -> Commands.LEVEL_GAMEMASTERS.check(source.permissions()))
                        .executes(c -> run(c, ""))
                        .then(Commands.argument("args", StringArgumentType.greedyString())
                                .suggests((c, builder) -> {
                                    String typed = builder.getRemaining();
                                    SuggestionsBuilder last = builder.createOffset(builder.getStart() + typed.lastIndexOf(' ') + 1);
                                    ArmyCommands.suggest(c.getSource().getServer(), typed.split(" ", -1)).forEach(last::suggest);
                                    return last.buildFuture();
                                })
                                .executes(c -> run(c, StringArgumentType.getString(c, "args"))))));
    }

    private static int run(CommandContext<CommandSourceStack> c, String line) {
        CommandSourceStack source = c.getSource();
        ArmyCommands.run(source.getServer(), source.getPlayer(),
                line.isBlank() ? new String[0] : line.trim().split("\\s+"),
                text -> source.sendSystemMessage(Component.literal(text)));
        return 1;
    }
}
