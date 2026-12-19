package com.rmodded.casino;

import com.rmodded.RModded;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
            super(ctx,new StaffModel(layer(false,0,0).bakeRoot(),0),0.5F);
            bouncer=this.model;
            hostess=new StaffModel(layer(true,0,0).bakeRoot(),4.6F);
            float[] chests={4.2F,3.4F,4.5F,3.7F,4.0F};
            float[] waists={-0.65F,0.3F,-0.4F,0.55F,-0.2F};
            float[] hips={0.8F,-0.4F,0.55F,-0.65F,0.15F};
            for(int i=0;i<dancers.length;i++) dancers[i]=new StaffModel(layer(true,waists[i],hips[i]).bakeRoot(),chests[i]);
            cardHost=new StaffModel(layer(true,0.1F,-0.2F).bakeRoot(),2.3F);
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
    private static LayerDefinition layer(boolean performer,float waistDelta,float hipDelta) {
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
        var torsoShape=CubeListBuilder.create();
        if(performer) {
            // Half-unit slices form shoulders, ribcage, narrow waist and hips.
            for(int i=0;i<24;i++) {
                float y=i*0.5F;
                float waistWeight=Math.max(0,1-Mth.abs(y-8)/4);
                float hipWeight=Mth.clamp((y-7)/5,0,1);
                float width=bodyWidth(y)+waistDelta*waistWeight+(hipDelta+0.75F)*hipWeight
                    -Math.max(0,y-10)*0.68F;
                float depth=bodyDepth(y)+hipDelta*hipWeight*0.45F;
                torsoShape.texOffs(16,16+(int)y).addBox(-width/2,y,-depth/2,width,0.49F,depth);
            }
        } else {
            torsoShape.texOffs(16,16).addBox(-4.5F,0,-2,9,12,4);
        }
        var torso=root.addOrReplaceChild("torso",torsoShape,PartPose.ZERO);
        if(performer) {
            torso.addOrReplaceChild("chest_left",CubeListBuilder.create(),PartPose.offset(-2F,3.8F,-2));
            torso.addOrReplaceChild("chest_right",CubeListBuilder.create(),PartPose.offset(2F,3.8F,-2));
            torso.addOrReplaceChild("rear",CubeListBuilder.create(),PartPose.offset(0,10.55F,1.8F));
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
            root.addOrReplaceChild(left?"left_leg":"right_leg",CubeListBuilder.create(),
                PartPose.offset(side*1.75F,12,0));
        }
        return LayerDefinition.create(mesh,64,64);
    }
    private static float bodyWidth(float y) {
        if(y<2) return 6.2F+y*0.55F;
        if(y<4) return 7.3F;
        if(y<8) return 7.3F-(y-4)*0.48F;
        return 5.38F+(y-8)*0.65F;
    }
    private static float bodyDepth(float y) {
        if(y<4) return 3.7F+y*0.12F;
        if(y<8) return 4.18F-(y-4)*0.2F;
        return 3.38F+(y-8)*0.2F;
    }
    private static final class StaffModel extends HierarchicalModel<Staff> {
        private static final int MESH_STEPS=32;
        private static final float[] LEG_HEIGHTS={0,2,4,6,7.5F,9.5F,11,12};
        private static final float[] LEG_WIDTHS={1.7F,1.65F,1.48F,1.2F,1.18F,1.35F,0.94F,0.88F};
        private static final float[] LEG_DEPTHS={1.72F,1.67F,1.42F,1.17F,1.22F,1.36F,0.96F,0.9F};
        private final ModelPart root,head,torso,leftArm,rightArm,leftForearm,rightForearm,leftLeg,rightLeg;
        private final ModelPart leftChest,rightChest,rear,hair;
        private final float chestDepth;
        StaffModel(ModelPart root,float chestDepth) {
            this.root=root;
            this.chestDepth=chestDepth;
            head=root.getChild("head"); torso=root.getChild("torso");
            leftArm=root.getChild("left_arm"); rightArm=root.getChild("right_arm");
            leftForearm=leftArm.getChild("forearm"); rightForearm=rightArm.getChild("forearm");
            leftLeg=root.getChild("left_leg"); rightLeg=root.getChild("right_leg");
            leftChest=torso.hasChild("chest_left")?torso.getChild("chest_left"):null;
            rightChest=torso.hasChild("chest_right")?torso.getChild("chest_right"):null;
            rear=torso.hasChild("rear")?torso.getChild("rear"):null;
            hair=head.hasChild("hair_back")?head.getChild("hair_back"):null;
        }
        @Override public ModelPart root() { return root; }
        @Override public void renderToBuffer(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color) {
            root.render(pose,vertices,light,overlay,color);
            if(leftChest!=null) {
                renderChest(pose,vertices,light,overlay,color,leftChest,20);
                renderChest(pose,vertices,light,overlay,color,rightChest,24);
                renderRear(pose,vertices,light,overlay,color,rear);
            }
            renderLeg(pose,vertices,light,overlay,color,leftLeg,16);
            renderLeg(pose,vertices,light,overlay,color,rightLeg,0);
        }
        private void renderChest(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color,
                                 ModelPart part,int atlasU) {
            pose.pushPose();
            torso.translateAndRotate(pose);
            part.translateAndRotate(pose);
            for(int y=0;y<MESH_STEPS;y++) for(int x=0;x<MESH_STEPS;x++) {
                float u0=x/(float)MESH_STEPS,u1=(x+1)/(float)MESH_STEPS;
                float v0=y/(float)MESH_STEPS,v1=(y+1)/(float)MESH_STEPS;
                float uc=(u0+u1)*0.5F,vc=(v0+v1)*0.5F;
                float dx=uc*2-1,dy=vc*2-1;
                if(dx*dx+dy*dy>=1) continue;
                chestVertex(pose,vertices,light,overlay,color,atlasU,u0,v0);
                chestVertex(pose,vertices,light,overlay,color,atlasU,u0,v1);
                chestVertex(pose,vertices,light,overlay,color,atlasU,u1,v1);
                chestVertex(pose,vertices,light,overlay,color,atlasU,u1,v0);
            }
            pose.popPose();
        }
        private void chestVertex(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color,
                                 int atlasU,float u,float v) {
            float dx=u*2-1,dy=v*2-1;
            float round=Mth.sqrt(Math.max(0,1-dx*dx-dy*dy));
            float z=-chestDepth*round*(0.58F+v*0.72F);
            float nx=dx*0.65F,ny=dy*0.55F,nz=-Math.max(0.12F,round);
            float length=Mth.sqrt(nx*nx+ny*ny+nz*nz);
            vertices.addVertex(pose.last(),(u*4-2)/16F,(v*5-2.3F)/16F,z/16F)
                .setColor(color).setUv((atlasU+u*4)/64F,(22+v*5)/64F)
                .setOverlay(overlay).setLight(light)
                .setNormal(pose.last(),nx/length,ny/length,nz/length);
        }
        private void renderRear(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color,
                                ModelPart part) {
            pose.pushPose();
            torso.translateAndRotate(pose);
            part.translateAndRotate(pose);
            for(int y=0;y<MESH_STEPS;y++) for(int x=0;x<MESH_STEPS;x++) {
                float u0=x/(float)MESH_STEPS,u1=(x+1)/(float)MESH_STEPS;
                float v0=y/(float)MESH_STEPS,v1=(y+1)/(float)MESH_STEPS;
                rearVertex(pose,vertices,light,overlay,color,u0,v0);
                rearVertex(pose,vertices,light,overlay,color,u1,v0);
                rearVertex(pose,vertices,light,overlay,color,u1,v1);
                rearVertex(pose,vertices,light,overlay,color,u0,v1);
            }
            pose.popPose();
        }
        private void rearVertex(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color,
                                float u,float v) {
            float dx=u*2-1,dy=v*2-1;
            float mask=Math.max(0,1-dx*dx-dy*dy);
            float lobeX=(Math.abs(dx)-0.48F)/0.3F,lobeY=(dy-0.05F)/0.5F;
            float lobe=(float)Math.exp(-lobeX*lobeX-lobeY*lobeY);
            float z=1.6F*Mth.sqrt(mask)*(0.32F+0.68F*lobe);
            float nx=dx*0.55F,ny=dy*0.5F,nz=Math.max(0.2F,Mth.sqrt(mask));
            float length=Mth.sqrt(nx*nx+ny*ny+nz*nz);
            vertices.addVertex(pose.last(),(u*6.4F-3.2F)/16F,(v*3.8F-1.9F)/16F,z/16F)
                .setColor(color).setUv((32+u*6.4F)/64F,(28+v*3.8F)/64F)
                .setOverlay(overlay).setLight(light)
                .setNormal(pose.last(),nx/length,ny/length,nz/length);
        }
        private void renderLeg(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color,
                               ModelPart part,int atlasU) {
            pose.pushPose();part.translateAndRotate(pose);
            int vertical=24,radial=32;
            for(int y=0;y<vertical;y++)for(int a=0;a<radial;a++){
                float y0=y*0.5F,y1=(y+1)*0.5F;
                float a0=a*((float)(Math.PI*2)/radial),a1=(a+1)*((float)(Math.PI*2)/radial);
                legVertex(pose,vertices,light,overlay,color,atlasU,y0,a0);
                legVertex(pose,vertices,light,overlay,color,atlasU,y1,a0);
                legVertex(pose,vertices,light,overlay,color,atlasU,y1,a1);
                legVertex(pose,vertices,light,overlay,color,atlasU,y0,a1);
            }
            pose.popPose();
        }
        private void legVertex(PoseStack pose,VertexConsumer vertices,int light,int overlay,int color,
                               int atlasU,float y,float angle) {
            int i=0;while(i<LEG_HEIGHTS.length-2 && y>LEG_HEIGHTS[i+1])i++;
            float t=(y-LEG_HEIGHTS[i])/(LEG_HEIGHTS[i+1]-LEG_HEIGHTS[i]);
            float rx=Mth.lerp(t,LEG_WIDTHS[i],LEG_WIDTHS[i+1]);
            float rz=Mth.lerp(t,LEG_DEPTHS[i],LEG_DEPTHS[i+1]);
            float nx=Mth.cos(angle),nz=Mth.sin(angle);
            vertices.addVertex(pose.last(),nx*rx/16F,y/16F,nz*rz/16F)
                .setColor(color).setUv((atlasU+(angle/(float)(Math.PI*2))*8)/64F,(40+y)/64F)
                .setOverlay(overlay).setLight(light).setNormal(pose.last(),nx,0,nz);
        }
        @Override public void setupAnim(Staff staff,float stride,float amount,float age,float yaw,float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            head.yRot=yaw*Mth.DEG_TO_RAD;
            head.xRot=pitch*Mth.DEG_TO_RAD;
            float walk=Mth.cos(stride*0.6662F)*amount;
            leftLeg.xRot=walk; rightLeg.xRot=-walk;
            leftArm.xRot=-walk*0.65F; rightArm.xRot=walk*0.65F;
            float step=Mth.sin(stride*0.48F)*Mth.clamp(amount,0,1);
            float pulse=Mth.abs(step);
            if(leftChest!=null) {
                float phase=age*0.055F+staff.variant()*0.8F;
                float groove=staff.role()==Staff.Role.DANCER?Mth.sin(phase):0;
                torso.yRot=groove*0.025F;
                torso.y=pulse*0.035F+groove*0.02F;
                leftChest.xRot=pulse*0.045F+step*0.015F+groove*0.018F;
                rightChest.xRot=pulse*0.045F-step*0.015F-groove*0.018F;
                leftChest.y+=pulse*0.035F+step*0.012F;
                rightChest.y+=pulse*0.035F-step*0.012F;
                hair.xRot=-pulse*0.02F;
                leftForearm.xRot=-0.2F-groove*0.06F;
                rightForearm.xRot=-0.2F+groove*0.06F;
                if(staff.role()==Staff.Role.DANCER) {
                    leftArm.zRot=0.3F-groove*0.06F;
                    rightArm.zRot=-0.3F-groove*0.06F;
                }
            }
        }
    }
}
