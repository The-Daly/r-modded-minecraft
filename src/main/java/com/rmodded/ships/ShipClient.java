package com.rmodded.ships;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rmodded.RModded;
import com.rmodded.client.model.gen.ShipLayers;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ShipClient {
    private static final ModelLayerLocation SMALL=new ModelLayerLocation(RModded.id("sloop"),"main");
    private static final ModelLayerLocation LARGE=new ModelLayerLocation(RModded.id("galleon"),"main");
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SMALL,ShipLayers::sloop);
        event.registerLayerDefinition(LARGE,ShipLayers::galleon);
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ShipsModule.SLOOP.get(),ctx->new Renderer<>(ctx,SMALL,"sloop"));
        event.registerEntityRenderer(ShipsModule.GALLEON.get(),ctx->new Renderer<>(ctx,LARGE,"galleon"));
    }
    private static final class Renderer<T extends Boat> extends EntityRenderer<T> {
        private final ModelPart root,mask;
        private final ResourceLocation texture;
        Renderer(EntityRendererProvider.Context ctx,ModelLayerLocation layer,String name) {
            super(ctx);
            root=ctx.bakeLayer(layer);
            mask=root.getChild("water_patch");
            texture=RModded.id("textures/entity/"+name+".png");
        }
        @Override public ResourceLocation getTextureLocation(T ship) { return texture; }
        @Override public void render(T ship,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
            pose.pushPose();
            var deck=((Deck.Vessel)ship).deck();
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            for(int i=0;i<Deck.GEAR.length;i++) if(deck.has(i)) {
                pose.pushPose();
                if(i<6) {
                    var pos=deck.seat(i);
                    pose.translate(pos.x*2,0.4+pos.y*2,pos.z*2);
                    pose.scale(1.15F,1.15F,1.15F);
                } else {
                    if(i==Deck.FLAG) pose.translate(0,deck.first==1?6.8:5.4,0);
                    else pose.translate((i%2==0?-1:1)*0.84,1.36,(i-10)*0.38);
                    float scale=i==Deck.FLAG?1.15F:0.32F;
                    pose.scale(scale,scale,scale);
                }
                var item=i==Deck.FLAG?deck.flag():Deck.GEAR[i].getDefaultInstance();
                net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(item,
                    net.minecraft.world.item.ItemDisplayContext.FIXED,i==Deck.LIGHT?LightTexture.FULL_BRIGHT:light,
                    OverlayTexture.NO_OVERLAY,pose,buffers,ship.level(),ship.getId());
                pose.popPose();
            }
            pose.popPose();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180F-yaw));
            pose.translate(0,3.2,0);
            pose.scale(-2,-2,2);
            mask.visible=false;
            root.render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),light,OverlayTexture.NO_OVERLAY);
            mask.visible=true;
            if(!ship.isUnderWater()) mask.render(pose,buffers.getBuffer(RenderType.waterMask()),light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(ship,yaw,partial,pose,buffers,light);
        }
    }
}
