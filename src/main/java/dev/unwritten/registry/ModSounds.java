package dev.unwritten.registry;

import dev.unwritten.UnwrittenMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, UnwrittenMod.MOD_ID);

    public static final RegistryObject<SoundEvent> CAMERA_SHUTTER = register("camera_shutter");
    public static final RegistryObject<SoundEvent> EXTRA_STEP = register("extra_step");
    public static final RegistryObject<SoundEvent> SURVEYED = register("surveyed");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(UnwrittenMod.id(name)));
    }
}
