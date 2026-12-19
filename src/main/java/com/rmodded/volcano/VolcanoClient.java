package com.rmodded.volcano;

import com.rmodded.RModded;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VolcanoClient {
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(VolcanoModule.ASH_MARSHAL.get(),Renderer::new);
    }
    private static HumanoidModel<AshMarshal> model() {
        var mesh=HumanoidModel.createMesh(CubeDeformation.NONE,0);
        var head=mesh.getRoot().getChild("head");
        for(int side:new int[]{-1,1}) {
            head.addOrReplaceChild("horn"+side,CubeListBuilder.create().texOffs(0,48)
                .addBox(-1.5F,-5,-1.5F,3,5,3).texOffs(12,48).addBox(-0.5F,-7,-0.5F,1,2,1),
                PartPose.offsetAndRotation(side*3,-7,0,0,0,side*0.45F));
            mesh.getRoot().getChild(side<0?"right_arm":"left_arm").addOrReplaceChild("spike",
                CubeListBuilder.create().texOffs(20,48).addBox(-1,-4,-1,2,4,2),
                PartPose.offsetAndRotation(side*1.5F,-1,0,0,0,side*0.45F));
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh,64,64).bakeRoot());
    }
    private static final class Renderer extends HumanoidMobRenderer<AshMarshal,HumanoidModel<AshMarshal>> {
        Renderer(EntityRendererProvider.Context ctx) { super(ctx,model(),0.6F); }
        @Override public ResourceLocation getTextureLocation(AshMarshal mob) {
            return RModded.id("textures/entity/ash_marshal.png");
        }
        @Override protected void scale(AshMarshal mob,PoseStack pose,float partial) {
            pose.scale(1.23F,1.23F,1.23F);
        }
    }
}
