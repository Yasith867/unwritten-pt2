package dev.unwritten.registry;

import dev.unwritten.UnwrittenMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, UnwrittenMod.MOD_ID);

    public static final RegistryObject<Block> FALSE_DOOR = BLOCKS.register("false_door", () ->
        new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BROWN)
            .strength(1.2f)
            .sound(SoundType.WOOD)
            .noOcclusion()));

    private ModBlocks() {
    }
}
