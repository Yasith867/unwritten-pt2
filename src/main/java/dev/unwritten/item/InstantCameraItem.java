package dev.unwritten.item;

import dev.unwritten.entity.SurveyorEntity;
import dev.unwritten.registry.ModItems;
import dev.unwritten.registry.ModSounds;
import dev.unwritten.system.ObservationManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;

public final class InstantCameraItem extends Item {
    public InstantCameraItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
        ItemStack camera = user.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(camera);
        }

        ServerLevel serverLevel = (ServerLevel) level;
        ServerPlayer player = (ServerPlayer) user;
        List<SurveyorEntity> surveyors = serverLevel.getEntitiesOfClass(
            SurveyorEntity.class,
            player.getBoundingBox().inflate(64.0),
            entity -> true
        );
        SurveyorEntity revealed = surveyors.stream()
            .min(Comparator.comparingDouble(player::distanceToSqr))
            .orElse(null);

        serverLevel.playSound(null, player.blockPosition(), ModSounds.CAMERA_SHUTTER.get(),
            SoundSource.PLAYERS, 0.9f, 1.0f);
        serverLevel.sendParticles(ParticleTypes.END_ROD,
            player.getX(), player.getEyeY(), player.getZ(), 8, 0.25, 0.18, 0.25, 0.01);

        if (revealed != null) {
            revealed.revealFor(100);
            serverLevel.sendParticles(ParticleTypes.SOUL,
                revealed.getX(), revealed.getY(0.6), revealed.getZ(), 18, 0.3, 0.8, 0.3, 0.01);
        }

        ItemStack photograph = new ItemStack(ModItems.UNWRITTEN_PHOTO.get());
        String label = revealed == null ? "An empty place you do not remember" : "A figure standing where nothing was";
        photograph.set(DataComponents.CUSTOM_NAME, Component.literal(label));
        if (!player.addItem(photograph)) {
            player.drop(photograph, false);
        }

        ObservationManager.photographTaken(player, revealed != null);
        player.displayClientMessage(Component.translatable(revealed == null
            ? "message.the_unwritten.camera.empty"
            : "message.the_unwritten.camera.revealed"), true);
        player.getCooldowns().addCooldown(this, 50);

        int damage = camera.getDamageValue() + 1;
        if (damage >= camera.getMaxDamage()) {
            camera.shrink(1);
        } else {
            camera.setDamageValue(damage);
        }
        return InteractionResultHolder.success(camera);
    }
}
