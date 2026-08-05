package dev.unwritten.registry;

import dev.unwritten.UnwrittenMod;
import dev.unwritten.item.InstantCameraItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, UnwrittenMod.MOD_ID);

    public static final RegistryObject<Item> INSTANT_CAMERA = ITEMS.register("instant_camera",
        () -> new InstantCameraItem(new Item.Properties().stacksTo(1).durability(96)));
    public static final RegistryObject<Item> UNWRITTEN_PHOTO = ITEMS.register("unwritten_photo",
        () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SURVEYOR_NOTE = ITEMS.register("surveyor_note",
        () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> FALSE_DOOR_ITEM = ITEMS.register("false_door",
        () -> new BlockItem(ModBlocks.FALSE_DOOR.get(), new Item.Properties()));

    private ModItems() {
    }
}
