package dev.unwritten.system;

import dev.unwritten.UnwrittenMod;
import dev.unwritten.data.PlayerObservation;
import dev.unwritten.entity.SurveyorEntity;
import dev.unwritten.progression.HauntingStage;
import dev.unwritten.progression.PressureModel;
import dev.unwritten.registry.ModBlocks;
import dev.unwritten.registry.ModEntities;
import dev.unwritten.registry.ModItems;
import dev.unwritten.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class EventDirector {
    private final List<ReversibleWorldChange> changes = new ArrayList<>();
    private final List<DelayedStep> delayedSteps = new ArrayList<>();
    private final List<EventProbe> probes = new ArrayList<>();

    public void tick(MinecraftServer server, long tick) {
        changes.removeIf(change -> change.restoreIfDue(tick));

        Iterator<DelayedStep> stepIterator = delayedSteps.iterator();
        while (stepIterator.hasNext()) {
            DelayedStep step = stepIterator.next();
            if (tick >= step.playAtTick()) {
                ServerPlayer player = server.getPlayerList().getPlayer(step.playerId());
                if (player != null) {
                    player.serverLevel().playSound(null, step.position(), ModSounds.EXTRA_STEP.get(),
                        SoundSource.AMBIENT, 0.55f, 0.82f);
                }
                stepIterator.remove();
            }
        }

        Iterator<EventProbe> probeIterator = probes.iterator();
        while (probeIterator.hasNext()) {
            EventProbe probe = probeIterator.next();
            if (tick < probe.resolveAtTick()) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(probe.playerId());
            if (player != null) {
                PlayerObservation observation = ObservationManager.observation(player);
                double now = player.position().distanceTo(probe.origin());
                if (now + 2.5 < probe.initialDistance()) {
                    observation.investigations++;
                } else if (now > probe.initialDistance() + 5.0) {
                    observation.retreats++;
                }
            }
            probeIterator.remove();
        }
    }

    public void considerEvent(ServerPlayer player, PlayerObservation observation, long tick) {
        long interval = PressureModel.eventIntervalTicks(
            UnwrittenMod.CONFIG.baseEventIntervalTicks,
            observation.hauntingStage(),
            UnwrittenMod.CONFIG.eventFrequencyMultiplier
        );
        interval = Math.max(UnwrittenMod.CONFIG.minimumEventIntervalTicks, interval);
        long jitter = Math.floorMod(player.getUUID().getLeastSignificantBits() + observation.eventsExperienced * 173L, interval / 3L + 1L);
        if (tick - observation.lastEventTick < interval + jitter) {
            return;
        }

        List<WorldEvent> available = WorldEvent.forStage(observation.hauntingStage());
        WorldEvent selected = available.get(player.getRandom().nextInt(available.size()));
        if (perform(player, observation, selected, tick)) {
            observation.lastEventTick = tick;
            observation.eventsExperienced++;
        } else {
            observation.lastEventTick = tick - interval / 2;
        }
    }

    public void forceEvent(ServerPlayer player, PlayerObservation observation, String eventName, long tick) {
        try {
            WorldEvent event = WorldEvent.valueOf(eventName.toUpperCase(Locale.ROOT));
            perform(player, observation, event, tick);
        } catch (IllegalArgumentException exception) {
            player.sendSystemMessage(Component.literal("Unknown event. Try: footsteps, false_door, tunnel_seal, lights_out, chest_note, surveyor"));
        }
    }

    private boolean perform(ServerPlayer player, PlayerObservation observation, WorldEvent event, long tick) {
        boolean success = switch (event) {
            case FOOTSTEPS -> footsteps(player, tick);
            case FALSE_DOOR -> falseDoor(player, tick);
            case TUNNEL_SEAL -> tunnelSeal(player, observation, tick);
            case LIGHTS_OUT -> lightsOut(player, tick);
            case CHEST_NOTE -> chestNote(player, observation);
            case SURVEYOR -> spawnSurveyor(player);
        };
        if (success && UnwrittenMod.CONFIG.debugLogging) {
            UnwrittenMod.LOGGER.info("Unwritten event {} selected for {}", event, player.getGameProfile().getName());
        }
        return success;
    }

    private boolean footsteps(ServerPlayer player, long tick) {
        Vec3 behind = player.getViewVector(1.0f).scale(-3.0).add(player.position());
        BlockPos position = BlockPos.containing(behind);
        if (ViewUtil.isObservedByAnyPlayer(player.serverLevel(), Vec3.atCenterOf(position))) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, position, ModSounds.EXTRA_STEP.get(), SoundSource.AMBIENT, 0.42f, 0.95f);
        delayedSteps.add(new DelayedStep(player.getUUID(), position, tick + 9));
        probes.add(new EventProbe(player.getUUID(), Vec3.atCenterOf(position), player.position().distanceTo(Vec3.atCenterOf(position)), tick + 100));
        return true;
    }

    private boolean falseDoor(ServerPlayer player, long tick) {
        if (!UnwrittenMod.CONFIG.allowReversibleWorldChanges || !hasChangeCapacity(player.getUUID())) {
            return false;
        }
        BlockPos candidate = hiddenCandidate(player, 3, 8, true);
        if (candidate == null) {
            return false;
        }
        BlockState original = player.serverLevel().getBlockState(candidate);
        return applyChange(player, candidate, original, ModBlocks.FALSE_DOOR.get().defaultBlockState(), tick);
    }

    private boolean tunnelSeal(ServerPlayer player, PlayerObservation observation, long tick) {
        if (!UnwrittenMod.CONFIG.allowReversibleWorldChanges || !hasChangeCapacity(player.getUUID())) {
            return false;
        }
        BlockPos candidate = hiddenCandidate(player, 2, 5, true);
        if (candidate == null) {
            return false;
        }
        BlockState original = player.serverLevel().getBlockState(candidate);
        BlockState changed = paletteState(observation);
        if (!changed.isCollisionShapeFullBlock(player.serverLevel(), candidate)) {
            changed = Blocks.STONE.defaultBlockState();
        }
        return applyChange(player, candidate, original, changed, tick);
    }

    private boolean lightsOut(ServerPlayer player, long tick) {
        if (!UnwrittenMod.CONFIG.allowReversibleWorldChanges || !hasChangeCapacity(player.getUUID())) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        for (BlockPos position : BlockPos.withinManhattan(player.blockPosition(), 12, 6, 12)) {
            BlockState state = level.getBlockState(position);
            if (!(state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)
                || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH))) {
                continue;
            }
            if (ViewUtil.isObservedByAnyPlayer(level, Vec3.atCenterOf(position))) {
                continue;
            }
            if (state.hasProperty(WallTorchBlock.FACING) && player.getRandom().nextBoolean()) {
                Direction facing = state.getValue(WallTorchBlock.FACING);
                return applyChange(player, position.immutable(), state, state.setValue(WallTorchBlock.FACING, facing.getOpposite()), tick);
            }
            return applyChange(player, position.immutable(), state, Blocks.AIR.defaultBlockState(), tick);
        }
        return false;
    }

    private boolean chestNote(ServerPlayer player, PlayerObservation observation) {
        if (!UnwrittenMod.CONFIG.allowInventoryIntrusions) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        BlockPos center = observation.basePos() == null ? player.blockPosition() : observation.basePos();
        for (BlockPos position : BlockPos.withinManhattan(center, 18, 8, 18)) {
            if (ViewUtil.isObservedByAnyPlayer(level, Vec3.atCenterOf(position))) {
                continue;
            }
            BlockEntity blockEntity = level.getBlockEntity(position);
            if (!(blockEntity instanceof Container inventory)) {
                continue;
            }
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (!inventory.getItem(slot).isEmpty()) {
                    continue;
                }
                ItemStack note = new ItemStack(ModItems.SURVEYOR_NOTE.get());
                String message = observation.chatFragments.isEmpty()
                    ? "You used this entrance again."
                    : observation.chatFragments.get(player.getRandom().nextInt(observation.chatFragments.size()));
                note.set(DataComponents.CUSTOM_NAME, Component.literal("\"" + message + "\"").withStyle(style -> style.withItalic(true)));
                inventory.setItem(slot, note);
                blockEntity.setChanged();
                level.playSound(null, position, ModSounds.SURVEYED.get(), SoundSource.AMBIENT, 0.25f, 0.7f);
                probes.add(new EventProbe(player.getUUID(), Vec3.atCenterOf(position), player.position().distanceTo(Vec3.atCenterOf(position)), ObservationManager.ticks() + 160));
                return true;
            }
        }
        return false;
    }

    private boolean spawnSurveyor(ServerPlayer player) {
        if (!UnwrittenMod.CONFIG.surveyorEnabled) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        if (!level.getEntitiesOfClass(SurveyorEntity.class, player.getBoundingBox().inflate(64), entity -> true).isEmpty()) {
            return false;
        }
        BlockPos position = hiddenCandidate(player, 10, 22, false);
        if (position == null) {
            return false;
        }
        SurveyorEntity surveyor = ModEntities.SURVEYOR.get().create(level);
        if (surveyor == null) {
            return false;
        }
        surveyor.moveTo(position.getX() + 0.5, position.getY(), position.getZ() + 0.5,
            player.getYRot() + 180.0f, 0.0f);
        surveyor.setSubject(player.getUUID());
        level.addFreshEntity(surveyor);
        level.playSound(null, position, ModSounds.SURVEYED.get(), SoundSource.AMBIENT, 0.2f, 0.55f);
        return true;
    }

    private boolean applyChange(ServerPlayer player, BlockPos position, BlockState original, BlockState changed, long tick) {
        ServerLevel level = player.serverLevel();
        if (ViewUtil.isObservedByAnyPlayer(level, Vec3.atCenterOf(position))) {
            return false;
        }
        if (!level.setBlock(position, changed, 3)) {
            return false;
        }
        changes.add(new ReversibleWorldChange(level, position.immutable(), original, changed,
            tick + UnwrittenMod.CONFIG.reversibleChangeDurationTicks, player.getUUID()));
        probes.add(new EventProbe(player.getUUID(), Vec3.atCenterOf(position), player.position().distanceTo(Vec3.atCenterOf(position)), tick + 140));
        return true;
    }

    private BlockPos hiddenCandidate(ServerPlayer player, int minimumDistance, int maximumDistance, boolean requireAir) {
        ServerLevel level = player.serverLevel();
        Vec3 backwards = player.getViewVector(1.0f).scale(-1.0);
        for (int attempt = 0; attempt < 24; attempt++) {
            int distance = minimumDistance + player.getRandom().nextInt(Math.max(1, maximumDistance - minimumDistance + 1));
            double side = player.getRandom().nextInt(7) - 3;
            Vec3 sideways = new Vec3(-backwards.z, 0, backwards.x).scale(side);
            Vec3 sample = player.position().add(backwards.scale(distance)).add(sideways);
            BlockPos base = BlockPos.containing(sample);
            for (int y = 3; y >= -3; y--) {
                BlockPos position = base.above(y);
                BlockState state = level.getBlockState(position);
                if (requireAir && !state.isAir()) {
                    continue;
                }
                if (!level.getBlockState(position.below()).isSolidRender(level, position.below())) {
                    continue;
                }
                if (ViewUtil.isObservedByAnyPlayer(level, Vec3.atCenterOf(position))) {
                    continue;
                }
                return position.immutable();
            }
        }
        return null;
    }

    private BlockState paletteState(PlayerObservation observation) {
        return observation.buildingPalette.entrySet().stream()
            .max(java.util.Map.Entry.comparingByValue())
            .map(java.util.Map.Entry::getKey)
            .map(ResourceLocation::tryParse)
            .map(BuiltInRegistries.BLOCK::get)
            .filter(block -> block != Blocks.AIR)
            .map(Block::defaultBlockState)
            .orElse(Blocks.COBBLESTONE.defaultBlockState());
    }

    private boolean hasChangeCapacity(UUID playerId) {
        return changes.stream().filter(change -> change.owner().equals(playerId)).count()
            < UnwrittenMod.CONFIG.maximumReversibleChangesPerPlayer;
    }

    private record DelayedStep(UUID playerId, BlockPos position, long playAtTick) {
    }

    private record EventProbe(UUID playerId, Vec3 origin, double initialDistance, long resolveAtTick) {
    }

    private enum WorldEvent {
        FOOTSTEPS,
        FALSE_DOOR,
        TUNNEL_SEAL,
        LIGHTS_OUT,
        CHEST_NOTE,
        SURVEYOR;

        static List<WorldEvent> forStage(HauntingStage stage) {
            return switch (stage) {
                case NORMALITY -> List.of(FOOTSTEPS);
                case RECOGNITION -> List.of(FOOTSTEPS, FOOTSTEPS, FALSE_DOOR, CHEST_NOTE);
                case INTRUSION -> List.of(FOOTSTEPS, FALSE_DOOR, TUNNEL_SEAL, LIGHTS_OUT, CHEST_NOTE, SURVEYOR);
                case REPLACEMENT, THE_CHOICE -> List.of(FALSE_DOOR, TUNNEL_SEAL, LIGHTS_OUT, CHEST_NOTE, SURVEYOR, SURVEYOR);
            };
        }
    }
}
