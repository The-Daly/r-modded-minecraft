package com.rmodded.guns;

import com.rmodded.RModded;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import org.joml.Quaternionf;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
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
    private static ItemStack previous=ItemStack.EMPTY;
    private static boolean cooling;
    private static float recoil,previousRecoil;
    private static int lastAttempt=Integer.MIN_VALUE;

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
        if(item.is(Arsenal.DEAGLE.get()) || item.is(Arsenal.SNIPER.get()) || item.is(Arsenal.M14.get())) return .85F;
        if(item.is(Arsenal.M249.get()) || item.is(Arsenal.M60.get())) return .32F;
        if(item.is(Arsenal.SCATTER.get()) || item.is(Arsenal.MUSKET.get())) return .95F;
        return item.is(Arsenal.GLOCK.get()) || item.is(Arsenal.SIDEARM.get()) ? .56F : .48F;
    }

    @SubscribeEvent public static void input(InputEvent.InteractionKeyMappingTriggered event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.gameMode==null || mc.player.isSpectator() || mc.screen!=null
            || !(mc.player.getMainHandItem().getItem() instanceof Arsenal.Gun)) return;
        if(event.isUseItem()) { event.setCanceled(true); event.setSwingHand(false); }
        if(event.isAttack()) {
            event.setCanceled(true); event.setSwingHand(false);
            fireOnce(mc);
        }
    }

    private static void fireOnce(Minecraft mc) {
        if(mc.player==null || mc.gameMode==null || mc.player.isSpectator() || mc.screen!=null) return;
        var item=mc.player.getMainHandItem();
        if(!(item.getItem() instanceof Arsenal.Gun) || mc.player.getCooldowns().isOnCooldown(item.getItem())) return;
        int now=mc.player.tickCount;
        if(lastAttempt!=Integer.MIN_VALUE && now>=lastAttempt && now-lastAttempt<2) return;
        lastAttempt=now;
        mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.isPaused()) { previous=ItemStack.EMPTY; cooling=false; recoil=previousRecoil=0; lastAttempt=Integer.MIN_VALUE; return; }
        var item=mc.player.getMainHandItem();
        boolean now=item.getItem() instanceof Arsenal.Gun && mc.player.getCooldowns().isOnCooldown(item.getItem());
        boolean changed=previous.getItem()!=item.getItem();
        if(changed || !mc.options.getCameraType().isFirstPerson()) recoil=previousRecoil=0F;
        else {
            previousRecoil=recoil;
            float impulse=0F;
            // Server-accepted shot feedback. No carryover onto another item.
            if(now && !cooling) {
                impulse=kick(item)*(aiming()?0.65F:1F);
                mc.player.setXRot(Math.max(-90F,mc.player.getXRot()-ViewmodelMotion.camera(impulse)));
            }
            recoil=ViewmodelMotion.step(recoil,impulse);
        }
        cooling=now;
        previous=item.copy();
        if(mc.options.keyAttack.isDown()) fireOnce(mc);
    }

    @SubscribeEvent public static void fov(ComputeFovModifierEvent event) {
        if(aiming()) event.setNewFovModifier(event.getFovModifier()*(scoping()?0.30F:0.82F));
    }

    @SubscribeEvent public static void hand(RenderHandEvent event) {
        if(scoping()) { event.setCanceled(true); return; }
        if(event.getHand()!=InteractionHand.MAIN_HAND) {
            var player=Minecraft.getInstance().player;
            if(player!=null && player.getMainHandItem().getItem() instanceof Arsenal.Gun
                    && player.getOffhandItem().isEmpty()) event.setCanceled(true);
            return;
        }
        var stack=event.getItemStack();
        boolean gun=stack.getItem() instanceof Arsenal.Gun;
        if(!gun && !stack.is(Arsenal.BOWIE.get()) && !stack.is(Arsenal.BRASS.get()) && !(stack.getItem() instanceof Arsenal.Bomb)) return;
        var mc=Minecraft.getInstance();
        if(mc.player==null) return;
        float sign=mc.player.getMainArm()==HumanoidArm.RIGHT?1F:-1F;
        var pose=event.getPoseStack();
        event.setCanceled(true);
        pose.pushPose();
        if(gun && aiming()) pose.translate(-sign*0.39F,0.10F,-0.19F);
        // Move the shared root into position first; rotate around the held item,
        // not the camera. Both arm children and item use this bounded transform.
        pose.translate(sign*0.56F,-0.52F-event.getEquipProgress()*0.6F,-0.72F);
        float motion=ViewmodelMotion.sample(previousRecoil,recoil,event.getPartialTick());
        if(gun) {
            pose.translate(0,ViewmodelMotion.vertical(motion),ViewmodelMotion.rearward(motion));
            pose.mulPose(Axis.XP.rotationDegrees(ViewmodelMotion.pitch(motion)));
        }
        if(!gun) pose.mulPose(Axis.XP.rotationDegrees(-35F*event.getSwingProgress()));
        if(mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer renderer
                && !mc.player.isInvisible()) {
            var profile=ViewmodelGrip.forItem(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
            drawAnchoredArm(renderer,event,mc,sign,sign,profile.primary(),true);
            if(gun && mc.player.getOffhandItem().isEmpty() && profile.support()!=null) {
                drawAnchoredArm(renderer,event,mc,-sign,sign,profile.support(),false);
            }
        }
        mc.getItemRenderer().renderStatic(mc.player,stack,sign>0?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
            sign<0,pose,event.getMultiBufferSource(),mc.level,event.getPackedLight(),OverlayTexture.NO_OVERLAY,mc.player.getId());
        pose.popPose();
    }

    private static void drawAnchoredArm(PlayerRenderer renderer,RenderHandEvent event,Minecraft mc,
            float side,float handedness,ViewmodelGrip.Point hand,boolean primary) {
        var pose=event.getPoseStack();
        var axis=ViewmodelGrip.axis(hand,primary,handedness);
        pose.pushPose();
        pose.translate(hand.x()*handedness,hand.y(),hand.z());
        pose.mulPose(new Quaternionf().rotationTo(0F,1F,0F,axis.x(),axis.y(),axis.z()));
        // The vanilla hand endpoint is 12 model pixels from the model origin.
        // Keep the original player's arm and sleeve UVs. One skin render per arm.
        float scale=primary?.56F:.53F;
        pose.scale(scale,scale,scale);
        pose.translate(side*6F/16F,-12F/16F,0F);
        if(side>0) renderer.renderRightHand(pose,event.getMultiBufferSource(),event.getPackedLight(),mc.player);
        else renderer.renderLeftHand(pose,event.getMultiBufferSource(),event.getPackedLight(),mc.player);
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

