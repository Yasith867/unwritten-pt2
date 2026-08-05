package dev.unwritten;

import com.mojang.logging.LogUtils;
import dev.unwritten.config.UnwrittenConfig;
import dev.unwritten.entity.SurveyorEntity;
import dev.unwritten.registry.ModBlocks;
import dev.unwritten.registry.ModEntities;
import dev.unwritten.registry.ModItems;
import dev.unwritten.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(UnwrittenMod.MOD_ID)
public final class UnwrittenMod {
    public static final String MOD_ID = "the_unwritten";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final UnwrittenConfig CONFIG = UnwrittenConfig.load();

    public UnwrittenMod(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        modBus.addListener(this::addCreativeItems);
        modBus.addListener(this::registerAttributes);
        MinecraftForge.EVENT_BUS.register(this);
        LOGGER.info("The Unwritten is observing.");
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.INSTANT_CAMERA);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.UNWRITTEN_PHOTO);
            event.accept(ModItems.SURVEYOR_NOTE);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.FALSE_DOOR_ITEM);
        }
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SURVEYOR.get(), Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.FOLLOW_RANGE, 64.0)
            .build());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
