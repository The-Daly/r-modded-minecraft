package com.rmodded.military;

import com.rmodded.RModded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class MilitaryClient {
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MilitaryModule.MARINE.get(),Renderer::new);
    }
    static final class Renderer extends HumanoidMobRenderer<Marine,HumanoidModel<Marine>> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)),0.5F);
            addLayer(new HumanoidArmorLayer<>(this,new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)),ctx.getModelManager()));
        }
        @Override public ResourceLocation getTextureLocation(Marine marine) {
            return ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png");
        }
    }
}
