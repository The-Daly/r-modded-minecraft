package com.rmodded.bosses;

import com.rmodded.RModded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class BossesClient {
    private BossesClient() {}
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BossesModule.HOLLOW_GUARDIAN.get(),Guardian::new);
        event.registerEntityRenderer(BossesModule.GOBLIN_KING.get(),King::new);
        event.registerEntityRenderer(BossesModule.FORGOTTEN_PHARAOH.get(),Pharaoh::new);
        event.registerEntityRenderer(BossesModule.FALLEN_KNIGHT.get(),Knight::new);
        event.registerEntityRenderer(BossesModule.FROST_MATRIARCH.get(),Matriarch::new);
        event.registerEntityRenderer(BossesModule.BROODMOTHER.get(),Brood::new);
        event.registerEntityRenderer(BossesModule.CINDER_TITAN.get(),Titan::new);
        event.registerEntityRenderer(BossesModule.DROWNED_ADMIRAL.get(),Admiral::new);
        event.registerEntityRenderer(BossesModule.IRON_COMMANDER.get(),Commander::new);
    }
    static final class Guardian extends HumanoidMobRenderer<HollowGuardian,HumanoidModel<HollowGuardian>> {
        static final float SCALE=1.75F;
        Guardian(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.9F);
        }
        @Override protected void scale(HollowGuardian boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(HollowGuardian boss) {
            return RModded.id("textures/entity/hollow_guardian.png");
        }
    }
    static final class King extends HumanoidMobRenderer<GoblinKing,HumanoidModel<GoblinKing>> {
        static final float SCALE=1.25F;
        King(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.7F);
        }
        @Override protected void scale(GoblinKing boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(GoblinKing boss) {
            return RModded.id("textures/entity/goblin_king.png");
        }
    }
    static final class Pharaoh extends HumanoidMobRenderer<ForgottenPharaoh,HumanoidModel<ForgottenPharaoh>> {
        static final float SCALE=1.3F;
        Pharaoh(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.7F);
        }
        @Override protected void scale(ForgottenPharaoh boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(ForgottenPharaoh boss) {
            return RModded.id("textures/entity/forgotten_pharaoh.png");
        }
    }
    static final class Knight extends HumanoidMobRenderer<FallenKnight,HumanoidModel<FallenKnight>> {
        static final float SCALE=1.35F;
        Knight(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.7F);
        }
        @Override protected void scale(FallenKnight boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(FallenKnight boss) {
            return RModded.id("textures/entity/fallen_knight.png");
        }
    }
    static final class Matriarch extends HumanoidMobRenderer<FrostMatriarch,HumanoidModel<FrostMatriarch>> {
        static final float SCALE=1.45F;
        Matriarch(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.7F);
        }
        @Override protected void scale(FrostMatriarch boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(FrostMatriarch boss) {
            return RModded.id("textures/entity/frost_matriarch.png");
        }
    }
    static final class Brood extends net.minecraft.client.renderer.entity.MobRenderer<Broodmother,net.minecraft.client.model.SpiderModel<Broodmother>> {
        static final float SCALE=2.3F;
        Brood(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new net.minecraft.client.model.SpiderModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.SPIDER)),1.6F);
        }
        @Override protected void scale(Broodmother boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override protected float getFlipDegrees(Broodmother boss) { return 180F; }
        @Override public ResourceLocation getTextureLocation(Broodmother boss) {
            return RModded.id("textures/entity/broodmother.png");
        }
    }
    static final class Titan extends HumanoidMobRenderer<CinderTitan,HumanoidModel<CinderTitan>> {
        static final float SCALE=2.1F;
        Titan(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),1.1F);
        }
        @Override protected void scale(CinderTitan boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override protected int getBlockLightLevel(CinderTitan boss,net.minecraft.core.BlockPos pos) { return 15; }
        @Override public ResourceLocation getTextureLocation(CinderTitan boss) {
            return RModded.id("textures/entity/cinder_titan.png");
        }
    }
    static final class Admiral extends HumanoidMobRenderer<DrownedAdmiral,HumanoidModel<DrownedAdmiral>> {
        static final float SCALE=1.4F;
        Admiral(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.7F);
        }
        @Override protected void scale(DrownedAdmiral boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(DrownedAdmiral boss) {
            return RModded.id("textures/entity/drowned_admiral.png");
        }
    }
    static final class Commander extends HumanoidMobRenderer<IronCommander,HumanoidModel<IronCommander>> {
        static final float SCALE=1.35F;
        Commander(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.7F);
        }
        @Override public void render(IronCommander boss,float yaw,float partial,com.mojang.blaze3d.vertex.PoseStack pose,
                net.minecraft.client.renderer.MultiBufferSource buffers,int light) {
            getModel().rightArmPose=HumanoidModel.ArmPose.CROSSBOW_HOLD;
            super.render(boss,yaw,partial,pose,buffers,light);
        }
        @Override protected void scale(IronCommander boss,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            pose.scale(SCALE,SCALE,SCALE);
        }
        @Override public ResourceLocation getTextureLocation(IronCommander boss) {
            return RModded.id("textures/entity/iron_commander.png");
        }
    }
}
