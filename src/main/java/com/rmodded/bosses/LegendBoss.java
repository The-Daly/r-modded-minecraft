package com.rmodded.bosses;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Shared boss framework for Legends & Dungeons.
 * Bosses are bound to an arena home: they never despawn, are pulled back when dragged out,
 * and fully reset when no player is near. Every player who dealt real damage and is
 * still close receives their own reward roll, so co-op kills never split loot.
 */
public abstract class LegendBoss extends Monster {
    /** Players beyond this many blocks stop seeing the boss bar and cannot claim rewards. */
    public static final int BAR_RANGE=48, REWARD_RANGE=64;
    /** Share of the boss's max health a player must deal to earn a reward. */
    public static final float MIN_SHARE=0.05F;
    public static final int RESET_TICKS=200;

    private final ServerBossEvent bar;
    private BlockPos home;
    private int phase;
    private int idle;
    private final Map<UUID,Float> damage=new HashMap<>();

    protected LegendBoss(EntityType<? extends LegendBoss> type,Level level,BossEvent.BossBarColor color) {
        super(type,level);
        bar=new ServerBossEvent(getDisplayName(),color,BossEvent.BossBarOverlay.NOTCHED_10);
        setPersistenceRequired();
    }

    /** How far the boss may be pulled from home before it returns. */
    protected abstract int leash();
    /** Loot table rolled once per rewarded participant. */
    protected abstract ResourceKey<net.minecraft.world.level.storage.loot.LootTable> rewardTable();
    /** Revival Money range per participant, by tier (DEVELOPMENT.md: early 5-15). */
    public abstract int[] money();
    /** Called once when health first falls to or below the phase threshold. */
    protected void enterPhase(int phase) {}
    /** Health fractions at which phases begin, highest first. */
    protected float[] phases() { return new float[]{0.5F,0.25F}; }
    /** Arena reset hook for summoned adds and similar state. */
    protected void onReset() {}

    public BlockPos home() { return home; }
    public void bind(BlockPos home) { this.home=home.immutable(); }
    public int phase() { return phase; }
    public Map<UUID,Float> damageDealt() { return damage; }

    /** Bosses from spawn eggs or commands treat the spot they appear on as their arena. */
    @Override public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
            net.minecraft.world.DifficultyInstance difficulty,net.minecraft.world.entity.MobSpawnType reason,
            net.minecraft.world.entity.SpawnGroupData data) {
        var result=super.finalizeSpawn(level,difficulty,reason,data);
        if(home==null) bind(blockPosition());
        return result;
    }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean canChangeDimensions(Level from,Level to) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source) { return false; }

    @Override public boolean hurt(DamageSource source,float amount) {
        float before=getHealth();
        boolean hurt=super.hurt(source,amount);
        if(hurt && source.getEntity() instanceof Player p && !p.isCreative())
            damage.merge(p.getUUID(),Math.max(0,before-getHealth()),Float::sum);
        return hurt;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth()/getMaxHealth());
        var thresholds=phases();
        while(phase<thresholds.length && getHealth()<=getMaxHealth()*thresholds[phase]) {
            phase++;
            enterPhase(phase);
        }
        if(home==null || !(level() instanceof ServerLevel level)) return;
        if(distanceToSqr(home.getCenter())>(double)leash()*leash()) {
            teleportTo(home.getX()+0.5,home.getY(),home.getZ()+0.5);
            getNavigation().stop();
        }
        boolean near=level.players().stream().anyMatch(p->!p.isSpectator() && p.distanceToSqr(this)<BAR_RANGE*BAR_RANGE);
        idle=near?0:idle+1;
        if(idle>=RESET_TICKS) reset();
    }

    /** Full heal, phase and damage records cleared, back to the arena centre. */
    public void reset() {
        idle=0;
        phase=0;
        damage.clear();
        setHealth(getMaxHealth());
        setTarget(null);
        if(home!=null) teleportTo(home.getX()+0.5,home.getY(),home.getZ()+0.5);
        onReset();
    }

    @Override public void tick() {
        super.tick();
        if(!(level() instanceof ServerLevel level)) return;
        if(tickCount%10==0) {
            for(var p:java.util.List.copyOf(bar.getPlayers()))
                if(!p.isAlive() || p.level()!=level || p.distanceToSqr(this)>BAR_RANGE*BAR_RANGE) bar.removePlayer(p);
            for(var p:level.players())
                if(p.distanceToSqr(this)<=BAR_RANGE*BAR_RANGE && !bar.getPlayers().contains(p)) bar.addPlayer(p);
        }
    }

    @Override public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if(level() instanceof ServerLevel level && isDeadOrDying()) rewardParticipants(level);
    }

    /** Each qualifying participant gets an independent roll delivered to them. Returns how many were rewarded. */
    public int rewardParticipants(ServerLevel level) {
        return rewardParticipants(level,id->level.getPlayerByUUID(id));
    }
    /** As above, resolving participants through the given lookup (tests pass mock players). */
    public int rewardParticipants(ServerLevel level,java.util.function.Function<UUID,Player> lookup) {
        int rewarded=0;
        float needed=getMaxHealth()*MIN_SHARE;
        var table=level.getServer().reloadableRegistries().getLootTable(rewardTable());
        var range=money();
        for(var entry:damage.entrySet()) {
            if(entry.getValue()<needed) continue;
            var p=lookup.apply(entry.getKey());
            if(p==null || !p.isAlive() || p.distanceToSqr(this)>REWARD_RANGE*REWARD_RANGE) continue;
            var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,p.position())
                .withParameter(LootContextParams.THIS_ENTITY,p).create(LootContextParamSets.CHEST);
            for(var stack:table.getRandomItems(params)) give(p,stack);
            int amount=range[0]+random.nextInt(range[1]-range[0]+1);
            var money=BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse("morecreeps:money"));
            give(p,new ItemStack(money.orElse(Items.EMERALD),amount));
            p.displayClientMessage(Component.translatable("boss.rmodded.reward",getDisplayName()),false);
            rewarded++;
        }
        damage.clear();
        return rewarded;
    }
    private static void give(Player p,ItemStack stack) {
        if(!p.getInventory().add(stack)) p.drop(stack,false);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if(home!=null) tag.putLong("ArenaHome",home.asLong());
        tag.putInt("Phase",phase);
        var list=new ListTag();
        damage.forEach((id,amount)->{
            var e=new CompoundTag();
            e.putUUID("Player",id);
            e.putFloat("Damage",amount);
            list.add(e);
        });
        tag.put("Participants",list);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home=tag.contains("ArenaHome")?BlockPos.of(tag.getLong("ArenaHome")):null;
        phase=tag.getInt("Phase");
        damage.clear();
        for(var e:tag.getList("Participants",10)) {
            var c=(CompoundTag)e;
            if(c.hasUUID("Player")) damage.put(c.getUUID("Player"),c.getFloat("Damage"));
        }
        if(hasCustomName()) bar.setName(getDisplayName());
    }
    @Override public void setCustomName(Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }
    static ResourceKey<net.minecraft.world.level.storage.loot.LootTable> table(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE,com.rmodded.RModded.id(path));
    }
}
