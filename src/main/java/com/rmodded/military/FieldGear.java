package com.rmodded.military;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.component.DataComponents;

// Accessories follow the animated head and torso. The synced coat selects the silhouette.
final class FieldGear extends RenderLayer<Marine,HumanoidModel<Marine>> {
    private static final RenderType CLOTH=RenderType.entityCutoutNoCull(
        com.rmodded.RModded.id("textures/entity/field_cloth.png"));
    private final ModelPart scarf=box(-4.15f,-2,-4.45f,8.3f,2.75f,8.9f);
    private final ModelPart patch=box(-3.1f,-4.4f,-4.35f,2.6f,2.3f,0.6f);
    private final ModelPart band=box(-4.65f,-7,-4.65f,9.3f,2,9.3f);
    private final ModelPart peak=box(-4.7f,-5,-7,9.4f,1,3);
    private final ModelPart brim=box(-5.6f,-5,-5.6f,11.2f,1,11.2f);
    private final ModelPart crown=box(-4.2f,-10,-4.2f,8.4f,1.6f,8.4f);
    private final ModelPart pack=box(-3.5f,2,3,7,8,4);
    private final ModelPart flap=box(-3.7f,2,6.9f,7.4f,3,0.7f);
    private final ModelPart roll=box(-5,-0.5f,3,10,2.5f,4.5f);
    private final ModelPart pouch=box(-4,7,3,5,4,2);
    private final ModelPart buckle=box(-1,4,7.6f,2,2,0.4f);
    private final ModelPart belt=box(-4.2f,9,-3.25f,8.4f,1.5f,0.6f);
    private final ModelPart straps=box(-3.5f,0,-3.2f,1.25f,9,0.6f);
    private final ModelPart badge=box(1.25f,2,-3.4f,2,1,0.6f);

    FieldGear(MilitaryClient.Renderer parent) { super(parent); }
    private static ModelPart box(float x,float y,float z,float w,float h,float d) {
        var mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part",CubeListBuilder.create().texOffs(0,0).addBox(x,y,z,w,h,d),PartPose.ZERO);
        return LayerDefinition.create(mesh,64,64).bakeRoot();
    }
    @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Marine m,
            float walk,float speed,float partial,float bob,float yaw,float pitch) {
        if(m.isInvisible()) return;
        int kit=m.kit();
        int trim=m.trim();
        var vertex=buffers.getBuffer(CLOTH);
        int overlay=OverlayTexture.NO_OVERLAY;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        // Stable facial details also distinguish soldiers wearing the same kit at forts.
        switch(Math.floorMod(m.getUUID().hashCode(),3)) {
            case 1 -> scarf.render(pose,vertex,light,overlay,0xff5d6554);
            case 2 -> patch.render(pose,vertex,light,overlay,0xff211b19);
        }
        band.render(pose,vertex,light,overlay,0xff676a4f);
        (kit==1?brim:peak).render(pose,vertex,light,overlay,0xff5b604a);
        if(kit==3 || kit==2) crown.render(pose,vertex,light,overlay,0xff737356);
        pose.popPose();
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        belt.render(pose,vertex,light,overlay,0xff352722);
        badge.render(pose,vertex,light,overlay,trim);
        if(kit==0 || kit==3) pouch.render(pose,vertex,light,overlay,0xff575940);
        else {
            pack.render(pose,vertex,light,overlay,kit==1?0xff57583f:0xff565a43);
            flap.render(pose,vertex,light,overlay,0xff393f34);
            buckle.render(pose,vertex,light,overlay,0xffa69a77);
            if(kit==2) roll.render(pose,vertex,light,overlay,0xff969478);
            straps.render(pose,vertex,light,overlay,0xff4c5544);
            pose.translate(5.75/16,0,0);
            straps.render(pose,vertex,light,overlay,0xff614633);
        }
        pose.popPose();
    }
}
