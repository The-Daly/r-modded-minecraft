package com.rmodded.ships;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.saveddata.maps.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import static com.rmodded.ships.Deck.*;

final class Equipment {
    static void cook(Deck d) {
        var box=d.furnace;
        var heat=d.heat;
        var level=d.ship.level();
        if(heat.get(0)>0) heat.set(0,heat.get(0)-1);
        var raw=box.getItem(0);
        var fuel=box.getItem(1);
        var out=box.getItem(2);
        if(raw.isEmpty() || (fuel.isEmpty() && heat.get(0)==0)) { heat.set(2,0); return; }
        var input=new SingleRecipeInput(raw);
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.SMELTING,input,level);
        if(recipe.isEmpty()) { heat.set(2,0); return; }
        var result=recipe.get().value().assemble(input,level.registryAccess());
        if(result.isEmpty() || (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out,result)
                || out.getCount()+result.getCount()>out.getMaxStackSize()))) { heat.set(2,0); return; }
        if(heat.get(0)==0) {
            int burn=fuel.getBurnTime(RecipeType.SMELTING);
            if(burn<=0) { heat.set(2,0); return; }
            var remainder=fuel.getCraftingRemainingItem();
            if(!remainder.isEmpty() && fuel.getCount()>1) return;
            heat.set(0,burn);
            heat.set(1,burn);
            fuel.shrink(1);
            if(fuel.isEmpty()) box.setItem(1,remainder);
        }
        heat.set(3,recipe.get().value().getCookingTime());
        heat.set(2,heat.get(2)+1);
        if(heat.get(2)>=heat.get(3)) {
            box.setItem(2,result.copyWithCount(out.getCount()+result.getCount()));
            raw.shrink(1);
            heat.set(2,0);
        }
    }
    static void light(Deck d) {
        if(d.has(LIGHT) && d.ship.level().isNight())
            for(var rider:d.ship.getPassengers()) if(rider instanceof Player p)
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,260,0,true,false));
    }
    static void fish(ItemFishedEvent event) {
        var p=event.getEntity();
        if(p.getVehicle() instanceof Vessel v && v.deck().has(ROD) && p.getRandom().nextInt(4)==0)
            event.getDrops().add(new ItemStack(Items.COD));
    }
    static void rest(Deck d,Player p) {
        var level=(ServerLevel)d.ship.level();
        if(level.dimension()!=Level.OVERWORLD || !level.isNight() ||
           !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) { tell(p,"Rest at night in the Overworld"); return; }
        long now=level.getGameTime();
        d.votes.put(p.getUUID(),now+300);
        for(var other:level.players()) if(!other.isSpectator() &&
            (!d.near(other) || d.votes.getOrDefault(other.getUUID(),-1L)<now)) {
            tell(p,"Everyone in the Overworld must use this berth within 15 seconds");
            return;
        }
        d.votes.clear();
        level.setDayTime((level.getDayTime()/24000+1)*24000);
    }
    static void fire(Deck d,Player p,ItemStack powder) {
        var level=(ServerLevel)d.ship.level();
        if(d.nextShot>level.getGameTime()) { tell(p,"Reloading"); return; }
        var ammo=p.getInventory().items.stream().filter(s->s.is(Items.IRON_NUGGET)).findFirst();
        if(ammo.isEmpty()) { tell(p,"Requires an iron nugget"); return; }
        ammo.get().consume(1,p);
        powder.consume(1,p);
        d.nextShot=level.getGameTime()+80;
        var start=d.ship.position().add(0,1.2,0);
        var aim=net.minecraft.world.phys.Vec3.directionFromRotation(0,d.ship.getYRot());
        var end=level.clip(new ClipContext(start,start.add(aim.scale(32)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getLocation();
        LivingEntity target=null;
        double closest=Double.MAX_VALUE;
        for(var mob:level.getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(1))) {
            if(mob instanceof Player || mob.isPassengerOfSameVehicle(d.ship) || !mob.isAlive()) continue;
            var hit=mob.getBoundingBox().inflate(0.2).clip(start,end);
            if(hit.isPresent() && start.distanceToSqr(hit.get())<closest) {
                target=mob;
                closest=start.distanceToSqr(hit.get());
            }
        }
        if(target!=null) target.hurt(level.damageSources().playerAttack(p),12F);
        level.playSound(null,d.ship.blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,1,1);
        level.sendParticles(ParticleTypes.SMOKE,start.x+aim.x,start.y,start.z+aim.z,12,0.2,0.2,0.2,0.05);
    }
    static void chart(Deck d,Player p,ItemStack blank) {
        var level=(ServerLevel)d.ship.level();
        if(level.dimension()!=Level.OVERWORLD || level.getGameTime()<d.nextMap) {
            tell(p,"Chart in the Overworld once per minute"); return;
        }
        d.nextMap=level.getGameTime()+1200;
        var pos=level.findNearestMapStructure(StructureTags.ON_TREASURE_MAPS,d.ship.blockPosition(),12,false);
        if(pos==null) { tell(p,"No treasure nearby. Try another coastline."); return; }
        var map=MapItem.create(level,pos.getX(),pos.getZ(),(byte)1,true,true);
        MapItem.renderBiomePreviewMap(level,map);
        MapItemSavedData.addTargetDecoration(map,pos,"+",MapDecorationTypes.RED_X);
        blank.consume(1,p);
        p.getInventory().placeItemBackInInventory(map);
    }
}
