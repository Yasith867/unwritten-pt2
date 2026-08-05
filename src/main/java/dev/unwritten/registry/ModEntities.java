package dev.unwritten.registry;

import dev.unwritten.UnwrittenMod;
import dev.unwritten.entity.SurveyorEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, UnwrittenMod.MOD_ID);

    public static final RegistryObject<EntityType<SurveyorEntity>> SURVEYOR = ENTITIES.register("surveyor", () ->
        EntityType.Builder.of(SurveyorEntity::new, MobCategory.MONSTER)
            .sized(0.6f, 1.9f)
            .clientTrackingRange(96)
            .updateInterval(2)
            .build(UnwrittenMod.id("surveyor").toString()));

    private ModEntities() {
    }
}
