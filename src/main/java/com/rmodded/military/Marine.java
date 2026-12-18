package com.rmodded.military;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class Marine extends PathfinderMob {
    enum Mood { FRIENDLY, HOSTILE, TOLL }
    static final ResourceLocation MONEY=ResourceLocation.parse("morecreeps:money");
    static final int GROUP_RADIUS=16, GRACE=300;
    private static final int PAID=-1, ANGRY=-2;
    private static final String RECORDS="rmodded:patrols";
    private UUID squad=getUUID();
    private Mood mood=Mood.FRIENDLY;
    private BlockPos exit;
    private long expires;

    Marine(EntityType<? extends Marine> type,Level level) { super(type,level); }

    static Mood choose(int roll,boolean money) {
        return roll<40?Mood.FRIENDLY:roll<70?Mood.HOSTILE:money?Mood.TOLL:Mood.FRIENDLY;
    }
    void deploy(UUID id,Mood attitude,BlockPos goal,long until) {
        squad=id; mood=attitude; exit=goal; expires=until;
        int trim=switch(mood) {
            case FRIENDLY -> 0x36c8a1;
            case HOSTILE -> 0xd63235;
            case TOLL -> 0xf5b932;
        };
        uniform(EquipmentSlot.HEAD,Items.LEATHER_HELMET,trim);
        uniform(EquipmentSlot.CHEST,Items.LEATHER_CHESTPLATE,0x172a52);
        uniform(EquipmentSlot.LEGS,Items.LEATHER_LEGGINGS,0x26334b);
        uniform(EquipmentSlot.FEET,Items.LEATHER_BOOTS,0x372721);
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.STONE_SWORD));
        setDropChance(EquipmentSlot.MAINHAND,0);
        setCustomName(Component.translatable("marine.rmodded."+mood.name().toLowerCase(java.util.Locale.ROOT)));
    }
    private void uniform(EquipmentSlot slot,Item item,int color) {
        var stack=new ItemStack(item);
        stack.set(DataComponents.DYED_COLOR,new DyedItemColor(color,false));
        setItemSlot(slot,stack);
        setDropChance(slot,0);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.05,true));
        goalSelector.addGoal(2,new LookAtPlayerGoal(this,Player.class,8));
    }
    @Override protected boolean shouldDespawnInPeaceful() { return true; }
    @Override public boolean removeWhenFarAway(double d) { return d>128*128; }
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putUUID("Squad",squad);
        tag.putString("Mood",mood.name());
        tag.putLong("Until",expires);
        if(exit!=null) tag.putLong("Exit",exit.asLong());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if(tag.hasUUID("Squad")) squad=tag.getUUID("Squad");
        if(tag.contains("Mood")) mood=Mood.valueOf(tag.getString("Mood"));
        expires=tag.getLong("Until");
        if(tag.contains("Exit")) exit=BlockPos.of(tag.getLong("Exit"));
    }

    // A single record per squad on each player survives split chunks and reconnects.
    long state(Player p) {
        var record=p.getPersistentData().getCompound(RECORDS).getCompound(squad.toString());
        return record.getLong("Until")>level().getGameTime()?record.getLong("State"):0;
    }
    private void remember(Player p,long state) {
        var data=p.getPersistentData();
        var records=data.getCompound(RECORDS);
        long now=level().getGameTime();
        records.getAllKeys().removeIf(key->records.getCompound(key).getLong("Until")<=now);
        var record=new CompoundTag();
        record.putLong("Until",expires==0?now+6000:expires);
        record.putLong("State",state);
        records.put(squad.toString(),record);
        data.put(RECORDS,records);
    }
    private boolean toll() { return mood==Mood.TOLL && BuiltInRegistries.ITEM.containsKey(MONEY); }
    private static boolean eligible(Player p) { return p.isAlive() && !p.isCreative() && !p.isSpectator(); }
    private void demand(Player p) {
        p.displayClientMessage(Component.translatable("marine.rmodded.demand",MilitaryModule.PRICE.get(),GROUP_RADIUS),false);
    }
    boolean challenge(Player p) {
        if(!eligible(p)) return false;
        long state=state(p);
        if(state==ANGRY || mood==Mood.HOSTILE) return true;
        if(!toll() || state==PAID) return false;
        long now=level().getGameTime();
        if(state==0) {
            remember(p,now+GRACE);
            demand(p);
        } else if(now>=state) return true;
        return false;
    }

    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand) {
        if(level().isClientSide) return InteractionResult.SUCCESS;
        return interactWithSquad(p,hand,level().players());
    }
    InteractionResult interactWithSquad(Player p,InteractionHand hand,Iterable<? extends Player> nearby) {
        if(!eligible(p) || hand!=InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if(toll() && state(p)==0) {
            challenge(p);
            return InteractionResult.CONSUME;
        }
        if(state(p)==PAID) {
            p.displayClientMessage(Component.translatable("marine.rmodded.paid"),true);
        } else if(challenge(p)) {
            p.displayClientMessage(Component.translatable("marine.rmodded.refused"),true);
        } else if(!toll()) {
            p.displayClientMessage(Component.translatable("marine.rmodded.greeting"),true);
        } else {
            int price=MilitaryModule.PRICE.get();
            var cash=p.getItemInHand(hand);
            if(cash.is(BuiltInRegistries.ITEM.get(MONEY)) && cash.getCount()>=price) {
                cash.shrink(price);
                cover(p);
                for(var other:nearby)
                    if(other!=p && other.level()==level() && eligible(other) && other.distanceToSqr(p)<=GROUP_RADIUS*GROUP_RADIUS) cover(other);
                for(var member:level().getEntitiesOfClass(Marine.class,getBoundingBox().inflate(96)))
                    if(member.squad.equals(squad) && member.getTarget() instanceof Player target && member.state(target)==PAID)
                        member.setTarget(null);
            } else demand(p);
        }
        return InteractionResult.CONSUME;
    }
    private void cover(Player p) {
        remember(p,PAID);
        p.displayClientMessage(Component.translatable("marine.rmodded.paid"),false);
    }
    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource source,boolean byPlayer) {
        super.dropCustomDeathLoot(level,source,byPlayer);
        if(byPlayer && mood!=Mood.FRIENDLY && random.nextInt(3)==0)
            BuiltInRegistries.ITEM.getOptional(MONEY).ifPresent(item->spawnAtLocation(new ItemStack(item,1+random.nextInt(2))));
    }
    @Override public boolean hurt(DamageSource source,float amount) {
        boolean hit=super.hurt(source,amount);
        if(hit && !level().isClientSide && source.getEntity() instanceof Player p && eligible(p)) remember(p,ANGRY);
        return hit;
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        var level=(ServerLevel)level();
        if(expires>0 && level.getGameTime()>=expires) { discard(); return; }
        if(tickCount%5!=0) return;
        Player attack=null;
        boolean waiting=false;
        for(var p:level.players()) {
            double d=distanceToSqr(p);
            if(!eligible(p) || d>24*24 || !hasLineOfSight(p)) continue;
            if(mood!=Mood.HOSTILE && state(p)!=ANGRY && d>12*12) continue;
            if(challenge(p)) {
                if(attack==null || d<distanceToSqr(attack)) attack=p;
            } else if(toll() && state(p)!=PAID) waiting=true;
        }
        if(attack!=getTarget()) {
            getNavigation().stop();
            setTarget(attack);
        }
        if(attack!=null) return;
        if(waiting) { getNavigation().stop(); return; }
        if(exit==null || tickCount%20!=0) return;
        var delta=Vec3.atBottomCenterOf(exit).subtract(position()).multiply(1,0,1);
        if(delta.lengthSqr()<9) { discard(); return; }
        var next=BlockPos.containing(position().add(delta.normalize().scale(Math.min(10,delta.length()))));
        if(!level.hasChunkAt(next)) return;
        var goal=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,next);
        getNavigation().moveTo(goal.getX()+0.5,goal.getY(),goal.getZ()+0.5,0.78);
    }
}
