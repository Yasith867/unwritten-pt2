package dev.unwritten.data;

import dev.unwritten.progression.HauntingStage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PlayerObservation {
    public UUID playerId;
    public String lastKnownName = "unknown";
    public double pressure;
    public long firstObservedTick;
    public long observedPlayTicks;
    public long lastEventTick;
    public long lastSampleTick;
    public long nightsObserved;
    public long firstObservedWorldDay = -1;
    public int photographsTaken;
    public int investigations;
    public int retreats;
    public int timesSurveyorSeen;
    public int eventsExperienced;
    public String stage = HauntingStage.NORMALITY.name();
    public String lastDimension = "minecraft:overworld";
    public Long basePosition;
    public List<String> chatFragments = new ArrayList<>();
    public Map<String, Integer> buildingPalette = new LinkedHashMap<>();
    public List<Long> frequentedPositions = new ArrayList<>();

    public static PlayerObservation create(ServerPlayer player, long tick) {
        PlayerObservation observation = new PlayerObservation();
        observation.playerId = player.getUUID();
        observation.lastKnownName = player.getGameProfile().getName();
        observation.firstObservedTick = tick;
        return observation;
    }

    public HauntingStage hauntingStage() {
        try {
            return HauntingStage.valueOf(stage);
        } catch (IllegalArgumentException exception) {
            return HauntingStage.NORMALITY;
        }
    }

    public void setStage(HauntingStage value) {
        stage = value.name();
    }

    public BlockPos basePos() {
        return basePosition == null ? null : BlockPos.of(basePosition);
    }

    public void rememberChat(String message) {
        String compact = message.strip().replaceAll("\\s+", " ");
        if (compact.isBlank()) {
            return;
        }
        if (compact.length() > 64) {
            compact = compact.substring(0, 64);
        }
        chatFragments.add(compact);
        while (chatFragments.size() > 12) {
            chatFragments.removeFirst();
        }
    }

    public void rememberPosition(BlockPos position) {
        frequentedPositions.add(position.asLong());
        while (frequentedPositions.size() > 24) {
            frequentedPositions.removeFirst();
        }
    }
}
