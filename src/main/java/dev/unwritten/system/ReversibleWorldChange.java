package dev.unwritten.system;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public record ReversibleWorldChange(
    ServerLevel level,
    BlockPos position,
    BlockState originalState,
    BlockState unwrittenState,
    long restoreAtTick,
    UUID owner
) {
    public boolean restoreIfDue(long tick) {
        if (tick < restoreAtTick) {
            return false;
        }
        if (level.getBlockState(position).equals(unwrittenState)) {
            level.setBlock(position, originalState, 3);
        }
        return true;
    }
}
