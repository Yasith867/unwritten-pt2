package dev.unwritten.system;

import dev.unwritten.UnwrittenMod;
import dev.unwritten.data.ObservationStore;
import dev.unwritten.data.PlayerObservation;
import dev.unwritten.progression.HauntingStage;
import dev.unwritten.progression.PressureModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.Map;

@Mod.EventBusSubscriber(modid = UnwrittenMod.MOD_ID)
public final class ObservationManager {
    private static final ObservationStore STORE = new ObservationStore();
    private static final EventDirector DIRECTOR = new EventDirector();
    private static long ticks;

    private ObservationManager() {
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        STORE.load(event.getServer());
        ticks = 0;
    }

    @SubscribeEvent
    public static void serverStopping(ServerStoppingEvent event) {
        STORE.save();
    }

    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer serverPlayer) {
            STORE.get(serverPlayer, ticks);
        }
    }

    @SubscribeEvent
    public static void chatMessage(ServerChatEvent event) {
        STORE.get(event.getPlayer(), ticks).rememberChat(event.getRawText());
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tick(net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer());
        }
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        DIRECTOR.tick(server, ticks);
        if (ticks % 20 != 0 || !UnwrittenMod.CONFIG.enabled) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            samplePlayer(player);
        }
        if (ticks % 1200 == 0) {
            STORE.save();
        }
    }

    private static void samplePlayer(ServerPlayer player) {
        PlayerObservation observation = STORE.get(player, ticks);
        ServerLevel level = player.serverLevel();
        observation.lastKnownName = player.getGameProfile().getName();
        observation.lastDimension = level.dimension().location().toString();
        observation.lastSampleTick = ticks;
        observation.observedPlayTicks += 20;
        if (observation.lastEventTick > ticks) {
            observation.lastEventTick = 0;
        }

        long worldDay = Math.max(0, level.getDayTime() / 24000L);
        if (observation.firstObservedWorldDay < 0) {
            observation.firstObservedWorldDay = worldDay;
        }
        observation.nightsObserved = Math.max(0, worldDay - observation.firstObservedWorldDay);

        if (player.isSleeping()) {
            observation.basePosition = player.blockPosition().asLong();
        }
        if (ticks % 400 == 0) {
            observation.rememberPosition(player.blockPosition());
        }
        if (ticks % 600 == 0) {
            sampleBuildingPalette(level, player.blockPosition(), observation);
        }

        double target = PressureModel.targetPressure(
            observation.nightsObserved,
            observation.photographsTaken,
            observation.investigations,
            observation.retreats
        );
        observation.pressure = PressureModel.easeToward(observation.pressure, target, 0.08);
        HauntingStage newStage = HauntingStage.fromPressure(observation.pressure);
        if (newStage.ordinal() > observation.hauntingStage().ordinal()) {
            observation.setStage(newStage);
            UnwrittenMod.LOGGER.info("The Surveyor recognizes {}: {}", observation.lastKnownName, newStage);
        }

        long graceTicks = UnwrittenMod.CONFIG.gracePeriodMinutes * 60L * 20L;
        if (observation.observedPlayTicks >= graceTicks) {
            DIRECTOR.considerEvent(player, observation, ticks);
        }
    }

    private static void sampleBuildingPalette(ServerLevel level, BlockPos center, PlayerObservation observation) {
        Map<String, Integer> palette = observation.buildingPalette;
        for (BlockPos position : BlockPos.withinManhattan(center, 8, 4, 8)) {
            BlockState state = level.getBlockState(position);
            if (state.isAir() || state.getDestroySpeed(level, position) < 0) {
                continue;
            }
            String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            palette.merge(id, 1, Integer::sum);
        }
        if (palette.size() > 32) {
            palette.entrySet().stream()
                .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                .skip(24)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(palette::remove);
        }
    }

    public static PlayerObservation observation(ServerPlayer player) {
        return STORE.get(player, ticks);
    }

    public static void photographTaken(ServerPlayer player, boolean revealedSurveyor) {
        PlayerObservation observation = STORE.get(player, ticks);
        observation.photographsTaken++;
        observation.pressure += revealedSurveyor ? 18.0 : 10.0;
        if (revealedSurveyor) {
            observation.timesSurveyorSeen++;
        }
    }

    public static void forceEvent(ServerPlayer player, String eventName) {
        DIRECTOR.forceEvent(player, STORE.get(player, ticks), eventName, ticks);
    }

    public static void setStage(ServerPlayer player, HauntingStage stage) {
        PlayerObservation observation = STORE.get(player, ticks);
        observation.pressure = stage.minimumPressure();
        observation.setStage(stage);
    }

    public static void reset(ServerPlayer player) {
        STORE.reset(player.getUUID());
        STORE.get(player, ticks);
        STORE.save();
    }

    public static long ticks() {
        return ticks;
    }
}
