package com.rmodded.casino;

import com.rmodded.RModded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CasinoClient {
    private CasinoClient() {}
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CasinoModule.STAFF.get(),StaffRenderer::new);
    }
    static final class StaffRenderer extends HumanoidMobRenderer<Staff,HumanoidModel<Staff>> {
        private final HumanoidModel<Staff> standard;
        private final HumanoidModel<Staff> hostess;
        StaffRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.5F);
            standard=this.model;
            var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
            mesh.getRoot().addOrReplaceChild("body",CubeListBuilder.create()
                .texOffs(16,16).addBox(-4,0,-2,8,12,4)
                .texOffs(20,22).addBox(-4,2,-5,3.9F,4.5F,3)
                .texOffs(24,22).addBox(0.1F,2,-5,3.9F,4.5F,3),PartPose.ZERO);
            hostess=new HumanoidModel<>(LayerDefinition.create(mesh,64,64).bakeRoot());
        }
        @Override public void render(Staff staff,float yaw,float partialTicks,PoseStack pose,MultiBufferSource buffer,int light) {
            this.model=staff.role()==Staff.Role.HOSTESS?hostess:standard;
            super.render(staff,yaw,partialTicks,pose,buffer,light);
        }
        @Override protected void scale(Staff staff,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            if(staff.role()==Staff.Role.BOUNCER) pose.scale(1.15F,1.15F,1.15F);
        }
        @Override public ResourceLocation getTextureLocation(Staff staff) {
            if(staff.role()==Staff.Role.DANCER) return RModded.id("textures/entity/casino_dancer_"+(staff.variant()+1)+".png");
            return RModded.id("textures/entity/casino_"+staff.role().name().toLowerCase(java.util.Locale.ROOT)+".png");
        }
    }
}
