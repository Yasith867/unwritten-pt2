package dev.unwritten.client;

import dev.unwritten.UnwrittenMod;
import dev.unwritten.entity.SurveyorEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class SurveyorRenderer extends MobRenderer<SurveyorEntity, HumanoidModel<SurveyorEntity>> {
    private static final ResourceLocation TEXTURE = UnwrittenMod.id("textures/entity/surveyor.png");

    public SurveyorRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.42f);
    }

    @Override
    public ResourceLocation getTextureLocation(SurveyorEntity entity) {
        return TEXTURE;
    }
}
