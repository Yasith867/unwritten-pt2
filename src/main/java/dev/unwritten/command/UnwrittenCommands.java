package dev.unwritten.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.unwritten.UnwrittenMod;
import dev.unwritten.data.PlayerObservation;
import dev.unwritten.progression.HauntingStage;
import dev.unwritten.system.ObservationManager;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = UnwrittenMod.MOD_ID)
public final class UnwrittenCommands {
    private UnwrittenCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("unwritten")
                .then(Commands.literal("status")
                    .executes(context -> status(context.getSource().getPlayerOrException()))
                    .then(Commands.argument("player", EntityArgument.player())
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> status(EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("trigger")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.argument("event", StringArgumentType.word())
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            ObservationManager.forceEvent(player, StringArgumentType.getString(context, "event"));
                            return 1;
                        })))
                .then(Commands.literal("setstage")
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.argument("stage", StringArgumentType.word())
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            try {
                                HauntingStage stage = HauntingStage.valueOf(StringArgumentType.getString(context, "stage").toUpperCase());
                                ObservationManager.setStage(player, stage);
                                context.getSource().sendSuccess(() -> Component.literal("Stage set to " + stage), false);
                                return 1;
                            } catch (IllegalArgumentException exception) {
                                context.getSource().sendFailure(Component.literal("Stages: normality, recognition, intrusion, replacement, the_choice"));
                                return 0;
                            }
                        })))
                .then(Commands.literal("reset")
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        ObservationManager.reset(player);
                        context.getSource().sendSuccess(() -> Component.literal("The Surveyor has forgotten you."), false);
                        return 1;
                    }))
        );
    }

    private static int status(ServerPlayer player) {
        PlayerObservation observation = ObservationManager.observation(player);
        player.sendSystemMessage(Component.translatable("message.the_unwritten.status",
            observation.hauntingStage().name().toLowerCase(),
            String.format("%.1f", observation.pressure),
            observation.nightsObserved,
            observation.photographsTaken));
        return 1;
    }
}
