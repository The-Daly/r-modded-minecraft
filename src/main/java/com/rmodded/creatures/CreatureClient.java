package com.rmodded.creatures;

import com.rmodded.RModded;
import com.rmodded.client.model.gen.CreatureLayers;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RModded.MODID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class CreatureClient {
    private static final ModelLayerLocation BOOM = new ModelLayerLocation(RModded.id("boomling"),"main");
    private static final ModelLayerLocation TROLL = new ModelLayerLocation(RModded.id("troll"),"main");

    private static final ModelLayerLocation GREMLIN = new ModelLayerLocation(RModded.id("gremlin"),"main");
    private static final ModelLayerLocation FOREST = new ModelLayerLocation(RModded.id("forest_gnome"),"main");
    private static final ModelLayerLocation MAGMA = new ModelLayerLocation(RModded.id("magma_gnome"),"main");
    private static final ModelLayerLocation WISP = new ModelLayerLocation(RModded.id("ember_wisp"),"main");
    private static final ModelLayerLocation GARGOYLE = new ModelLayerLocation(RModded.id("gargoyle"),"main");
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GREMLIN,CreatureLayers::gremlin);
        event.registerLayerDefinition(FOREST,CreatureLayers::gnome);
        event.registerLayerDefinition(MAGMA,CreatureLayers::gnome);
        event.registerLayerDefinition(WISP,CreatureLayers::emberWisp);
        event.registerLayerDefinition(GARGOYLE,CreatureLayers::gargoyle);
        event.registerLayerDefinition(BOOM,CreatureLayers::boomling);
        event.registerLayerDefinition(TROLL,CreatureLayers::troll);
    }

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CreaturesModule.PEBBLE.get(),net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
        event.registerEntityRenderer(CreaturesModule.GREMLIN.get(), ctx ->
            new MobRenderer<Gremlin,Walker<Gremlin>>(ctx,new Walker<>(ctx.bakeLayer(GREMLIN)),0.225F) {
                @Override public ResourceLocation getTextureLocation(Gremlin mob) {
                    return RModded.id("textures/entity/gremlin.png");
                }
            });
        event.registerEntityRenderer(CreaturesModule.FOREST.get(), ctx ->
            new MobRenderer<Gnome,Walker<Gnome>>(ctx,new Walker<>(ctx.bakeLayer(FOREST)),0.25F) {
                @Override public ResourceLocation getTextureLocation(Gnome mob) {
                    return RModded.id("textures/entity/forest_gnome.png");
                }
            });
        event.registerEntityRenderer(CreaturesModule.MAGMA.get(), ctx ->
            new MobRenderer<Gnome,Walker<Gnome>>(ctx,new Walker<>(ctx.bakeLayer(MAGMA)),0.25F) {
                @Override public ResourceLocation getTextureLocation(Gnome mob) {
                    return RModded.id("textures/entity/magma_gnome.png");
                }
            });
        event.registerEntityRenderer(CreaturesModule.WISP.get(), ctx ->
            new MobRenderer<SkyHunter,Walker<SkyHunter>>(ctx,new Walker<>(ctx.bakeLayer(WISP)),0.3F) {
                @Override public ResourceLocation getTextureLocation(SkyHunter mob) {
                    return RModded.id("textures/entity/ember_wisp.png");
                }
            });
        event.registerEntityRenderer(CreaturesModule.GARGOYLE.get(), ctx ->
            new MobRenderer<SkyHunter,Walker<SkyHunter>>(ctx,new Walker<>(ctx.bakeLayer(GARGOYLE)),0.45F) {
                @Override public ResourceLocation getTextureLocation(SkyHunter mob) {
                    return RModded.id("textures/entity/gargoyle.png");
                }
            });
        event.registerEntityRenderer(CreaturesModule.BOOMLING.get(), ctx ->
            new MobRenderer<Boomling,Walker<Boomling>>(ctx,new Walker<>(ctx.bakeLayer(BOOM)),0.3F) {
                @Override public ResourceLocation getTextureLocation(Boomling mob) {
                    return RModded.id("textures/entity/boomling.png");
                }
            });
        event.registerEntityRenderer(CreaturesModule.TROLL.get(), ctx ->
            new MobRenderer<Troll,Walker<Troll>>(ctx,new Walker<>(ctx.bakeLayer(TROLL)),0.72F) {
                @Override public ResourceLocation getTextureLocation(Troll mob) {
                    return RModded.id("textures/entity/troll.png");
                }
            });
    }

    private static final class Walker<T extends Monster> extends HierarchicalModel<T> {
        private final ModelPart root;
        Walker(ModelPart root) { this.root=root; }
        @Override public ModelPart root() { return root; }
        @Override public void setupAnim(T mob,float stride,float amount,float age,float yaw,float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            if(mob instanceof SkyHunter hunter) {
                if(hunter.statue()) return;
                float beat=0.45F*Mth.sin(age*0.55F);
                root.getChild("left_wing").zRot+=beat;
                root.getChild("right_wing").zRot-=beat;
            }
            root.getChild("head").yRot=yaw*Mth.DEG_TO_RAD;
            root.getChild("head").xRot=pitch*Mth.DEG_TO_RAD;
            if(!root.hasChild("left_leg")) return;
            float swing=Mth.cos(stride*0.6662F)*amount;
            root.getChild("left_leg").xRot=swing;
            root.getChild("right_leg").xRot=-swing;
            root.getChild("left_arm").xRot=-swing*0.75F;
            root.getChild("right_arm").xRot=swing*0.75F-Mth.sin(attackTime*Mth.PI)*1.8F;
        }
    }
}
