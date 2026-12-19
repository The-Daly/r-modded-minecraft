package com.rmodded.casino;

import com.rmodded.RModded;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Original casino NPC geometry and animation. */
@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CasinoClient {
    private CasinoClient() {}
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CasinoModule.STAFF.get(),StaffRenderer::new);
    }
    static final class StaffRenderer extends MobRenderer<Staff,StaffModel> {
        private final StaffModel bouncer,hostess,cardHost;
        private final StaffModel[] dancers=new StaffModel[5];
        StaffRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx,new StaffModel(layer(false,0,0).bakeRoot()),0.5F);
            bouncer=this.model;
            hostess=new StaffModel(layer(true,4.6F,11).bakeRoot());
            float[] chests={3.9F,3.5F,4.2F,3.7F,4.0F};
            float[] skirts={6,8,9,7,10};
            for(int i=0;i<dancers.length;i++) dancers[i]=new StaffModel(layer(true,chests[i],skirts[i]).bakeRoot());
            cardHost=new StaffModel(layer(true,2.3F,5).bakeRoot());
        }
        @Override public void render(Staff staff,float yaw,float partialTicks,PoseStack pose,MultiBufferSource buffer,int light) {
            this.model=switch(staff.role()) {
                case HOSTESS -> hostess;
                case DANCER -> dancers[staff.variant()];
                case CARD_HOST, SINGER -> cardHost;
                default -> bouncer;
            };
            super.render(staff,yaw,partialTicks,pose,buffer,light);
        }
        @Override protected void scale(Staff staff,PoseStack pose,float partial) {
            if(staff.role()==Staff.Role.BOUNCER) pose.scale(1.15F,1.15F,1.15F);
        }
        @Override public ResourceLocation getTextureLocation(Staff staff) {
            if(staff.role()==Staff.Role.DANCER) return RModded.id("textures/entity/casino_dancer_"+(staff.variant()+1)+".png");
            return RModded.id("textures/entity/casino_"+staff.role().name().toLowerCase(java.util.Locale.ROOT)+".png");
        }
    }
    private static LayerDefinition layer(boolean performer,float chestDepth,float skirtLength) {
        var mesh=new MeshDefinition();
        var root=mesh.getRoot();
        var head=root.addOrReplaceChild("head",CubeListBuilder.create()
            .texOffs(0,0).addBox(-3.6F,-8,-3.6F,7.2F,7,7.2F)
            .texOffs(8,12).addBox(-2.9F,-1,-3.1F,5.8F,1.2F,6.2F)
            .texOffs(20,16).addBox(-1.5F,0,-1.4F,3,2,2.8F),PartPose.ZERO);
        if(performer) {
            head.addOrReplaceChild("hair_back",CubeListBuilder.create()
                .texOffs(8,0).addBox(-4.3F,-8,3.2F,8.6F,11,1.5F),PartPose.ZERO);
            head.addOrReplaceChild("hair_left",CubeListBuilder.create()
                .texOffs(8,0).addBox(3.5F,-7,-2.3F,1.2F,9,5.5F),PartPose.ZERO);
            head.addOrReplaceChild("hair_right",CubeListBuilder.create()
                .texOffs(8,0).addBox(-4.7F,-7,-2.3F,1.2F,9,5.5F),PartPose.ZERO);
        }
        var torso=root.addOrReplaceChild("torso",CubeListBuilder.create()
            .texOffs(16,16).addBox(performer?-3.6F:-4.5F,0,-2,performer?7.2F:9,10,4)
            .texOffs(20,27).addBox(performer?-2.9F:-4.5F,7.5F,-2.2F,performer?5.8F:9,4.5F,4.4F),PartPose.ZERO);
        if(performer) {
            for(boolean right:new boolean[]{false,true}) {
                var sculpt=CubeListBuilder.create();
                for(int iy=0;iy<7;iy++) for(int ix=0;ix<6;ix++) {
                    float dx=(ix-2.5F)/3.2F,dy=(iy-3F)/3.8F;
                    float round=1-dx*dx-dy*dy;
                    if(round<=0) continue;
                    float projection=chestDepth*(float)Math.sqrt(round);
                    sculpt.texOffs((right?24:20)+(ix*4/6),22+(iy*5/7))
                        .addBox(-2F+ix*(4F/6F),-2.5F+iy*(5F/7F),-projection,
                            0.66F,0.70F,projection+0.15F);
                }
                torso.addOrReplaceChild(right?"chest_right":"chest_left",sculpt,
                    PartPose.offset(right?2F:-2F,3.8F,-2));
            }
            var tiers=CubeListBuilder.create();
            for(int y=0;y<(int)skirtLength;y++) {
                float flare=y/skirtLength;
                float width=7.5F+flare*3.2F;
                tiers.texOffs(20,28).addBox(-width/2,y,-2.35F-flare*0.4F,width,0.98F,4.7F+flare*0.8F);
            }
            torso.addOrReplaceChild("skirt",tiers,PartPose.offset(0,10,0));
        }
        for(boolean left:new boolean[]{false,true}) {
            float side=left?1:-1;
            int u=left?32:40, v=left?48:16;
            var upper=CubeListBuilder.create();
            var lower=CubeListBuilder.create();
            for(int y=0;y<6;y++) {
                float upperWidth=3.5F-y*0.12F,upperDepth=3.4F-y*0.11F;
                upper.texOffs(u,v+y).addBox(-upperWidth/2,-2+y,-upperDepth/2,
                    upperWidth,0.98F,upperDepth);
                float lowerWidth=2.5F-y*0.08F,lowerDepth=2.7F-y*0.07F;
                lower.texOffs(u+4,v+6+y).addBox(-lowerWidth/2,y,-lowerDepth/2,
                    lowerWidth,0.98F,lowerDepth);
            }
            var arm=root.addOrReplaceChild(left?"left_arm":"right_arm",upper,
                PartPose.offset(side*(performer?4.6F:5.5F),2,0));
            lower.texOffs(u+4,v+8).addBox(-1.1F,6,-1.2F,2.2F,2,2.4F);
            arm.addOrReplaceChild("forearm",lower,PartPose.offset(0,4,0));
        }
        for(boolean left:new boolean[]{false,true}) {
            float side=left?1:-1;
            root.addOrReplaceChild(left?"left_leg":"right_leg",CubeListBuilder.create()
                .texOffs(left?16:0,left?48:16).addBox(-1.9F,0,-2,3.8F,6,4)
                .texOffs(left?20:4,left?56:24).addBox(-1.5F,6,-1.7F,3,6,3.4F),PartPose.offset(side*1.9F,12,0));
        }
        return LayerDefinition.create(mesh,64,64);
    }
    private static final class StaffModel extends HierarchicalModel<Staff> {
        private final ModelPart root,head,torso,leftArm,rightArm,leftForearm,rightForearm,leftLeg,rightLeg;
        private final ModelPart leftChest,rightChest,skirt,hair;
        StaffModel(ModelPart root) {
            this.root=root;
            head=root.getChild("head"); torso=root.getChild("torso");
            leftArm=root.getChild("left_arm"); rightArm=root.getChild("right_arm");
            leftForearm=leftArm.getChild("forearm"); rightForearm=rightArm.getChild("forearm");
            leftLeg=root.getChild("left_leg"); rightLeg=root.getChild("right_leg");
            leftChest=torso.hasChild("chest_left")?torso.getChild("chest_left"):null;
            rightChest=torso.hasChild("chest_right")?torso.getChild("chest_right"):null;
            skirt=torso.hasChild("skirt")?torso.getChild("skirt"):null;
            hair=head.hasChild("hair_back")?head.getChild("hair_back"):null;
        }
        @Override public ModelPart root() { return root; }
        @Override public void setupAnim(Staff staff,float stride,float amount,float age,float yaw,float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            head.yRot=yaw*Mth.DEG_TO_RAD;
            head.xRot=pitch*Mth.DEG_TO_RAD;
            float walk=Mth.cos(stride*0.6662F)*amount;
            leftLeg.xRot=walk; rightLeg.xRot=-walk;
            leftArm.xRot=-walk*0.65F; rightArm.xRot=walk*0.65F;
            float pulse=Mth.abs(Mth.sin(stride*0.6662F))*Mth.clamp(amount,0,1);
            if(leftChest!=null) {
                float phase=age*0.12F+staff.variant()*0.8F;
                float groove=staff.role()==Staff.Role.DANCER?Mth.sin(phase):0;
                torso.yRot=groove*0.08F;
                torso.y=pulse*0.16F+groove*0.08F;
                leftChest.xRot=pulse*0.2F+groove*0.1F;
                rightChest.xRot=pulse*0.2F-groove*0.1F;
                leftChest.y=pulse*0.08F; rightChest.y=pulse*0.08F;
                skirt.xRot=-walk*0.08F;
                hair.xRot=-pulse*0.05F;
                leftForearm.xRot=-0.2F-groove*0.2F;
                rightForearm.xRot=-0.2F+groove*0.2F;
                if(staff.role()==Staff.Role.DANCER) {
                    leftArm.zRot=0.3F-groove*0.2F;
                    rightArm.zRot=-0.3F-groove*0.2F;
                }
            }
        }
    }
}
