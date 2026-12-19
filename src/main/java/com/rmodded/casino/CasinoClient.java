package com.rmodded.casino;

import com.rmodded.RModded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.ModelPart;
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
        private final HumanoidModel<Staff> dancer;
        private final HumanoidModel<Staff> cardHost;
        StaffRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot()),0.5F);
            standard=this.model;
            hostess=shapedModel(3.5F,4.5F,11);
            dancer=shapedModel(2.8F,4.0F,5);
            cardHost=shapedModel(2.2F,3.8F,5);
        }
        @Override public void render(Staff staff,float yaw,float partialTicks,PoseStack pose,MultiBufferSource buffer,int light) {
            this.model=switch(staff.role()) {
                case HOSTESS -> hostess;
                case DANCER -> dancer;
                case CARD_HOST, SINGER -> cardHost;
                default -> standard;
            };
            super.render(staff,yaw,partialTicks,pose,buffer,light);
        }
        /** Original shaped casino model with separate shoulders, forearms, bodice and skirt. */
        private static HumanoidModel<Staff> shapedModel(float bustDepth,float skirtWidth,float skirtLength) {
            var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
            var root=mesh.getRoot();
            var head=root.addOrReplaceChild("head",CubeListBuilder.create()
                .texOffs(0,0).addBox(-4,-8,-4,8,8,8),PartPose.ZERO);
            head.addOrReplaceChild("hair_back",CubeListBuilder.create()
                .texOffs(8,0).addBox(-4.1F,-8,3.2F,8.2F,11,1.4F),PartPose.ZERO);
            var body=root.addOrReplaceChild("body",CubeListBuilder.create()
                .texOffs(16,16).addBox(-3.6F,0,-2,7.2F,10,4)
                .texOffs(20,27).addBox(-2.8F,7.5F,-2.1F,5.6F,3,4.2F)
                .texOffs(20,22).addBox(-4,1.8F,-2-bustDepth,3.9F,4.2F,bustDepth)
                .texOffs(24,22).addBox(0.1F,1.8F,-2-bustDepth,3.9F,4.2F,bustDepth),PartPose.ZERO);
            body.addOrReplaceChild("skirt",CubeListBuilder.create()
                .texOffs(20,28).addBox(-skirtWidth,10,-2.4F,skirtWidth*2,skirtLength,4.8F),PartPose.ZERO);
            var rightArm=root.addOrReplaceChild("right_arm",CubeListBuilder.create()
                .texOffs(40,16).addBox(-1.5F,-2,-1.6F,3,6,3.2F),PartPose.offset(-5,2,0));
            rightArm.addOrReplaceChild("forearm",CubeListBuilder.create()
                .texOffs(44,22).addBox(-1.25F,0,-1.35F,2.5F,6,2.7F)
                .texOffs(44,28).addBox(-1.1F,6,-1.2F,2.2F,2,2.4F),PartPose.offset(0,4,0));
            var leftArm=root.addOrReplaceChild("left_arm",CubeListBuilder.create()
                .texOffs(32,48).mirror().addBox(-1.5F,-2,-1.6F,3,6,3.2F),PartPose.offset(5,2,0));
            leftArm.addOrReplaceChild("forearm",CubeListBuilder.create()
                .texOffs(36,54).mirror().addBox(-1.25F,0,-1.35F,2.5F,6,2.7F)
                .texOffs(36,54).mirror().addBox(-1.1F,6,-1.2F,2.2F,2,2.4F),PartPose.offset(0,4,0));
            root.addOrReplaceChild("right_leg",CubeListBuilder.create()
                .texOffs(0,16).addBox(-1.9F,0,-2,3.8F,6,4)
                .texOffs(4,24).addBox(-1.5F,6,-1.7F,3,6,3.4F),PartPose.offset(-1.9F,12,0));
            root.addOrReplaceChild("left_leg",CubeListBuilder.create()
                .texOffs(16,48).mirror().addBox(-1.9F,0,-2,3.8F,6,4)
                .texOffs(20,56).mirror().addBox(-1.5F,6,-1.7F,3,6,3.4F),PartPose.offset(1.9F,12,0));
            return new CasinoStaffModel(LayerDefinition.create(mesh,64,64).bakeRoot());
        }
        @Override protected void scale(Staff staff,com.mojang.blaze3d.vertex.PoseStack pose,float partial) {
            if(staff.role()==Staff.Role.BOUNCER) pose.scale(1.15F,1.15F,1.15F);
        }
        @Override public ResourceLocation getTextureLocation(Staff staff) {
            if(staff.role()==Staff.Role.DANCER) return RModded.id("textures/entity/casino_dancer_"+(staff.variant()+1)+".png");
            return RModded.id("textures/entity/casino_"+staff.role().name().toLowerCase(java.util.Locale.ROOT)+".png");
        }
    }
    private static final class CasinoStaffModel extends HumanoidModel<Staff> {
        private final ModelPart rightForearm,leftForearm;
        CasinoStaffModel(ModelPart root) {
            super(root);
            rightForearm=rightArm.getChild("forearm");
            leftForearm=leftArm.getChild("forearm");
        }
        @Override public void setupAnim(Staff staff,float limbSwing,float limbSwingAmount,float ageInTicks,float headYaw,float headPitch) {
            super.setupAnim(staff,limbSwing,limbSwingAmount,ageInTicks,headYaw,headPitch);
            rightForearm.xRot=0;
            leftForearm.xRot=0;
            if(staff.role()==Staff.Role.DANCER) {
                float phase=ageInTicks*0.13F+staff.variant()*0.9F;
                rightArm.zRot=-0.35F+(float)Math.sin(phase)*0.2F;
                leftArm.zRot=0.35F-(float)Math.sin(phase)*0.2F;
                rightForearm.xRot=-0.45F+(float)Math.sin(phase)*0.18F;
                leftForearm.xRot=-0.45F-(float)Math.sin(phase)*0.18F;
                body.yRot=(float)Math.sin(phase)*0.07F;
            } else {
                body.yRot=0;
            }
        }
    }
}
