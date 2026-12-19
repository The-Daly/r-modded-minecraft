package com.rmodded.guns;

import com.rmodded.RModded;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Scope view for scoped weapons: zoom and a scope overlay while sneaking in first person. */
@EventBusSubscriber(modid=RModded.MODID,value=Dist.CLIENT)
public final class GunsClient {
    private GunsClient() {}
    static final float ZOOM=0.3F;
    private static final ResourceLocation SCOPE=ResourceLocation.withDefaultNamespace("textures/misc/spyglass_scope.png");

    private static boolean scoping() {
        var mc=Minecraft.getInstance();
        return mc.player!=null && mc.options.getCameraType().isFirstPerson()
            && Arsenal.Gun.scoped(mc.player,mc.player.getMainHandItem());
    }

    @SubscribeEvent public static void fov(ComputeFovModifierEvent event) {
        if(scoping()) event.setNewFovModifier(event.getFovModifier()*ZOOM);
    }

    @SubscribeEvent public static void crosshair(RenderGuiLayerEvent.Pre event) {
        if(event.getName().equals(VanillaGuiLayers.CROSSHAIR) && scoping()) event.setCanceled(true);
    }

    @SubscribeEvent public static void overlay(RenderGuiEvent.Post event) {
        if(!scoping()) return;
        var g=event.getGuiGraphics();
        int w=g.guiWidth(), h=g.guiHeight();
        int size=Math.min(w,h);
        int x=(w-size)/2, y=(h-size)/2;
        g.blit(SCOPE,x,y,-90,0F,0F,size,size,size,size);
        g.fill(0,0,x,h,-90,0xFF000000);
        g.fill(x+size,0,w,h,-90,0xFF000000);
        g.fill(x,0,x+size,y,-90,0xFF000000);
        g.fill(x,y+size,x+size,h,-90,0xFF000000);
        // Fine reticle.
        int cx=w/2, cy=h/2;
        g.fill(cx-size/4,cy,cx+size/4,cy+1,0xCC000000);
        g.fill(cx,cy-size/4,cx+1,cy+size/4,0xCC000000);
    }
}
