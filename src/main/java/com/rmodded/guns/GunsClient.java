package com.rmodded.guns;

import com.rmodded.RModded;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;

/** First-person aim, recoil and attached field sleeves. No network or save state. */
@EventBusSubscriber(modid=RModded.MODID,value=Dist.CLIENT)
public final class GunsClient {
    private GunsClient() {}
    private static final ResourceLocation SLEEVES=RModded.id("textures/entity/combat_sleeves.png");
    private static ItemStack previous=ItemStack.EMPTY;
    private static boolean cooling;
    private static float recoil,previousRecoil;

    private static boolean aiming() {
        var mc=Minecraft.getInstance();
        return mc.player!=null && mc.options.getCameraType().isFirstPerson()
            && mc.screen==null && mc.options.keyUse.isDown() && mc.player.getMainHandItem().getItem() instanceof Arsenal.Gun;
    }
    private static boolean scoping() {
        var mc=Minecraft.getInstance();
        return aiming() && Arsenal.Gun.hasScope(mc.player.getMainHandItem());
    }
    private static float kick(ItemStack item) {
        if(item.is(Arsenal.DEAGLE.get()) || item.is(Arsenal.SNIPER.get()) || item.is(Arsenal.M14.get())) return 2.2F;
        if(item.is(Arsenal.M249.get()) || item.is(Arsenal.M60.get())) return 0.7F;
        if(item.is(Arsenal.SCATTER.get()) || item.is(Arsenal.MUSKET.get())) return 2.6F;
        return item.is(Arsenal.GLOCK.get()) || item.is(Arsenal.SIDEARM.get()) ? 1.3F : 1.0F;
    }

    @SubscribeEvent public static void input(InputEvent.InteractionKeyMappingTriggered event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.gameMode==null || mc.player.isSpectator() || mc.screen!=null
            || !(mc.player.getMainHandItem().getItem() instanceof Arsenal.Gun)) return;
        if(event.isUseItem()) { event.setCanceled(true); event.setSwingHand(false); }
        if(event.isAttack()) {
            event.setCanceled(true); event.setSwingHand(false);
            var item=mc.player.getMainHandItem();
            if(!mc.player.getCooldowns().isOnCooldown(item.getItem()))
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
        }
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.isPaused()) { previous=ItemStack.EMPTY; cooling=false; recoil=previousRecoil=0; return; }
        var item=mc.player.getMainHandItem();
        boolean now=item.getItem() instanceof Arsenal.Gun && mc.player.getCooldowns().isOnCooldown(item.getItem());
        previousRecoil=recoil;
        recoil*=0.72F;
        if(recoil<0.01F) recoil=0;
        // Cooldowns come from the server after an accepted shot. Switching to a cooling gun must not kick.
        if(now && !cooling && previous.getItem()==item.getItem() && mc.options.getCameraType().isFirstPerson()) {
            float amount=kick(item)*(aiming()?0.72F:1F);
            recoil=Math.min(5F,recoil+amount);
            mc.player.setXRot(Math.max(-90F,mc.player.getXRot()-amount));
        }
        cooling=now;
        previous=item.copy();
    }

    @SubscribeEvent public static void fov(ComputeFovModifierEvent event) {
        if(aiming()) event.setNewFovModifier(event.getFovModifier()*(scoping()?0.30F:0.82F));
    }

    @SubscribeEvent public static void hand(RenderHandEvent event) {
        if(event.getHand()!=InteractionHand.MAIN_HAND || !(event.getItemStack().getItem() instanceof Arsenal.Gun)) return;
        if(scoping()) { event.setCanceled(true); return; }
        var mc=Minecraft.getInstance();
        if(mc.player==null) return;
        float sign=mc.player.getMainArm()==HumanoidArm.RIGHT?1F:-1F;
        var pose=event.getPoseStack();
        if(aiming()) pose.translate(-sign*0.39F,0.10F,-0.19F);
        float motion=previousRecoil+(recoil-previousRecoil)*event.getPartialTick();
        pose.translate(0,-motion*0.018F,motion*0.022F);
        pose.mulPose(Axis.XP.rotationDegrees(motion*2.4F));
    }

    @SubscribeEvent public static void arm(RenderArmEvent event) {
        var player=event.getPlayer();
        var hand=event.getArm()==player.getMainArm()?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
        var item=player.getItemInHand(hand);
        if(!(item.getItem() instanceof Arsenal.Gun) && !item.is(Arsenal.BOWIE.get())
            && !item.is(Arsenal.BRASS.get()) && !item.is(Arsenal.FRAG.get()) && !item.is(Arsenal.SMOKE.get())) return;
        if(!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        var sleeve=event.getArm()==HumanoidArm.RIGHT?renderer.getModel().rightSleeve:renderer.getModel().leftSleeve;
        // Outer geometry follows the same vanilla hand pose and preserves the player's skin beneath it.
        var pose=event.getPoseStack();
        pose.pushPose();
        sleeve.render(pose,event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(SLEEVES)),
            event.getPackedLight(),OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @SubscribeEvent public static void crosshair(RenderGuiLayerEvent.Pre event) {
        if(event.getName().equals(VanillaGuiLayers.CROSSHAIR) && scoping()) event.setCanceled(true);
    }

    @SubscribeEvent public static void overlay(RenderGuiEvent.Post event) {
        if(!scoping()) return;
        var g=event.getGuiGraphics();
        int w=g.guiWidth(), h=g.guiHeight(), size=Math.min(w,h);
        int x=(w-size)/2, y=(h-size)/2;
        int cx=w/2, cy=h/2, radius=Math.max(1,size*43/100);
        // Draw an opaque circular housing only outside the lens. The center remains the live world.
        for(int row=0;row<h;row++) {
            int dy=row-cy;
            if(Math.abs(dy)>=radius) { g.fill(0,row,w,row+1,0xFF101114); continue; }
            int half=(int)Math.sqrt((double)radius*radius-(double)dy*dy);
            g.fill(0,row,cx-half,row+1,0xFF101114);
            g.fill(cx+half,row,w,row+1,0xFF101114);
        }
        g.fill(cx-size/4,cy,cx+size/4,cy+1,0xCC000000);
        g.fill(cx,cy-size/4,cx+1,cy+size/4,0xCC000000);
    }
}

