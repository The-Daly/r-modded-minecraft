package com.rmodded.towns;

import com.mojang.blaze3d.vertex.PoseStack;
import com.rmodded.RModded;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Only changes adult villager visuals, not trading, AI, hitboxes or network data. */
@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CivilianClient {
    @SubscribeEvent public static void render(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityType.VILLAGER, Renderer::new);
    }

    static final class Renderer extends MobRenderer<Villager,HumanoidModel<Villager>> {
        private final VillagerRenderer vanilla;
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx,new CivilianModel(),0.5F);
            vanilla=new VillagerRenderer(ctx);
        }
        @Override public void render(Villager v,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
            if(v.isBaby()) vanilla.render(v,yaw,partial,pose,buffers,light);
            else super.render(v,yaw,partial,pose,buffers,light);
        }
        @Override public ResourceLocation getTextureLocation(Villager v) {
            return v.isBaby()?vanilla.getTextureLocation(v):
                RModded.id("textures/entity/civilian/"+CivilianWardrobe.kit(v)+".png");
        }
    }
}
