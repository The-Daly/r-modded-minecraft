package com.rmodded.military;

import com.rmodded.RModded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class MilitaryClient {
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MilitaryModule.MARINE.get(),Renderer::new);
        event.registerEntityRenderer(com.rmodded.guns.Arsenal.CHARGE.get(),ThrownItemRenderer::new);
    }
    static final class Renderer extends HumanoidMobRenderer<Marine,HumanoidModel<Marine>> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.5F);
            addLayer(new FieldGear(this));
        }
        @Override public void render(Marine m,float yaw,float partial,com.mojang.blaze3d.vertex.PoseStack pose,
                net.minecraft.client.renderer.MultiBufferSource buffers,int light) {
            getModel().rightArmPose=m.getMainHandItem().getItem() instanceof com.rmodded.guns.Arsenal.Gun?
                HumanoidModel.ArmPose.CROSSBOW_HOLD:HumanoidModel.ArmPose.ITEM;
            super.render(m,yaw,partial,pose,buffers,light);
        }
        @Override public ResourceLocation getTextureLocation(Marine marine) {
            return RModded.id("textures/entity/"+MarineFaction.textureStem(marine.factionIndex())+marine.kit()+".png");
        }
    }
}
