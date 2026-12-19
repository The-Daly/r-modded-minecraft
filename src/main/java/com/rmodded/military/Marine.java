package com.rmodded.military;

import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import com.rmodded.guns.*;
import static com.rmodded.guns.Arsenal.*;
import net.minecraft.core.BlockPos;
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
    static final ResourceLocation AMERICAN=ResourceLocation.parse("rmodded:american");
    private ResourceLocation faction=AMERICAN;
    private MarineRole role=MarineRole.legacyKit(0);
    MarineRole role() { return role; }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        super.die(source);
        if(isDeadOrDying() && role==MarineRole.OFFICER && mood==Mood.HOSTILE
            && level() instanceof net.minecraft.server.level.ServerLevel server) {
            EncounterStorage.get(server).officerDefeated(squad,getUUID());
            if(vault!=null) openVault(server,vault);
        }
    }
    ResourceLocation faction() { return faction; }
    /** Headquarters commander: the vault gate this officer holds shut, or null. */
    private net.minecraft.world.level.levelgen.structure.BoundingBox vault;
    net.minecraft.world.level.levelgen.structure.BoundingBox vault() { return vault; }
    static final net.minecraft.resources.ResourceLocation COMMANDER_BONUS=com.rmodded.RModded.id("hq_commander");
    /** Bind this officer to a headquarters vault and harden it into a commander. */
    void command(net.minecraft.world.level.levelgen.structure.BoundingBox gate) {
        vault=java.util.Objects.requireNonNull(gate);
        applyCommanderBonus();
        setHealth(getMaxHealth());
        setCustomName(Component.translatable("marine.rmodded.commander",squadName(faction,mood)));
    }
    private void applyCommanderBonus() {
        var health=getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        var armor=getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
        if(health!=null && !health.hasModifier(COMMANDER_BONUS)) health.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
            COMMANDER_BONUS,60,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
        if(armor!=null && !armor.hasModifier(COMMANDER_BONUS)) armor.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
            COMMANDER_BONUS,6,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
    }
    /** Clears only gate blocks inside the box, so player builds and other blocks are never removed. */
    static int openVault(net.minecraft.server.level.ServerLevel level,net.minecraft.world.level.levelgen.structure.BoundingBox gate) {
        int opened=0;
        for(var p:BlockPos.betweenClosed(gate.minX(),gate.minY(),gate.minZ(),gate.maxX(),gate.maxY(),gate.maxZ())) {
            if(level.hasChunkAt(p) && level.getBlockState(p).is(Compound.GATE)) {
                level.setBlock(p,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                opened++;
            }
        }
        if(opened>0) level.playSound(null,gate.getCenter(),net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN,net.minecraft.sounds.SoundSource.BLOCKS,1.5F,0.6F);
        return opened;
    }
    void setFaction(ResourceLocation identity) {
        faction=java.util.Objects.requireNonNull(identity);
        getEntityData().set(FACTION,MarineFaction.index(faction));
    }
    /** Client-visible uniform index; unknown identities use the American baseline. */
    int factionIndex() { return getEntityData().get(FACTION); }
    private BlockPos exit;
    private long expires;
    private BlockPos post;
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> LOOK=
        net.minecraft.network.syncher.SynchedEntityData.defineId(Marine.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    // The server keeps this field at its default. Only the tracking viewer receives their colors.
    private static final EntityDataAccessor<Integer> BANDS =
        SynchedEntityData.defineId(Marine.class, EntityDataSerializers.INT);
    private final java.util.Map<ServerPlayer,Integer> viewers = new java.util.WeakHashMap<>();
    private static final int GREEN=0xff42ef69, RED=0xffff3636, GOLD=0xffffbf16, CLEAR=0xff51baff;

    int unitColor() {
        return switch (getEntityData().get(BANDS) >> 2) {
            case 0 -> 0xff00c3cd; // Harbor Watch
            case 1 -> 0xffa432ef; // Red Fleet
            case 2 -> 0xffff751e; // Gold Caps
            default -> factionIndex()==1?0xffa33b35:factionIndex()==2?0xffb5a074:0xff989898;
        };
    }

    int standingColor() {
        int value=getEntityData().get(BANDS);
        if (value<0) return 0xff989898;
        return switch (value & 3) {
            case 1 -> RED;
            case 2 -> GOLD;
            case 3 -> CLEAR;
            default -> GREEN;
        };
    }

    int bandsFor(Player viewer) {
        long status=state(viewer);
        int unit=AMERICAN.equals(faction) ? mood.ordinal() : 3;
        boolean expired=status>0 && level().getGameTime()>=status;
        int standing=mood==Mood.HOSTILE || status==ANGRY ? 1 :
            !toll() ? 0 : status==PAID ? 3 : expired ? 1 : 2;
        return (unit<<2) | standing;
    }

    private int sendBands(ServerPlayer viewer, int value) {
        viewer.connection.send(new ClientboundSetEntityDataPacket(getId(),
            java.util.List.of(SynchedEntityData.DataValue.create(BANDS,value))));
        return value;
    }

    @Override public void startSeenByPlayer(ServerPlayer viewer) {
        super.startSeenByPlayer(viewer);
        viewers.put(viewer,sendBands(viewer,bandsFor(viewer)));
    }

    @Override public void stopSeenByPlayer(ServerPlayer viewer) {
        viewers.remove(viewer);
        super.stopSeenByPlayer(viewer);
    }

    private static final EntityDataAccessor<Integer> FACTION=SynchedEntityData.defineId(Marine.class,EntityDataSerializers.INT);
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LOOK,0);
        b.define(BANDS,-1);
        b.define(FACTION,0);
    }
    int kit() { return getEntityData().get(LOOK)%4; }
    int trim() { return switch(getEntityData().get(LOOK)/4) {
        case 1 -> 0xffe9383d;
        case 2 -> 0xffffbe29;
        default -> 0xff35dabb;
    }; }
    private int cooldown=30;
    private int utility;
    private ItemStack stowedPrimary=ItemStack.EMPTY;
    private int utilityTicks;
    boolean hasUtility() { return utility!=0; }
    void reserveUtility(int type) { utility=type; setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY); }
    static Item loadout(Mood mood,int role) {
        return switch(role) {
            case 0 -> mood==Mood.TOLL?BRASS.get():BOWIE.get();
            case 1 -> switch(mood) {
                case FRIENDLY -> MUSKET.get();
                case HOSTILE -> SNIPER.get();
                case TOLL -> PISTOL.get();
            };
            case 2 -> mood==Mood.TOLL?BOWIE.get():BRASS.get();
            default -> switch(mood) { case HOSTILE -> SCATTER.get(); case FRIENDLY -> RIFLE.get(); case TOLL -> SIDEARM.get(); };
        };
    }

    // Faction-specific equipment entry point; preserve legacy kits until original assets are ready.
    static Item factionLoadout(ResourceLocation identity,Mood mood,int role) {
        return loadout(mood,role);
    }

    void guard(BlockPos home) {
        post=home;
        setPersistenceRequired();
    }
    boolean stationed() { return post!=null; }


    Marine(EntityType<? extends Marine> type,Level level) { super(type,level); }

    static Mood choose(int roll,boolean money) {
        return roll<40?Mood.FRIENDLY:roll<70?Mood.HOSTILE:money?Mood.TOLL:Mood.FRIENDLY;
    }
    void deploy(UUID id,Mood attitude,BlockPos goal,long until) {
        deploy(id,attitude,goal,until,random.nextInt(4));
    }
    void deploy(UUID id,Mood attitude,BlockPos goal,long until,int role) {
        squad=id; mood=attitude; exit=goal; expires=until;
        this.role=MarineRole.legacyKit(role);
        getEntityData().set(LOOK,mood.ordinal()*4+role);
        var weapon=new ItemStack(factionLoadout(faction,mood,role));
        reserveUtility(role==0?1:role==2?2:0);
        setItemSlot(EquipmentSlot.MAINHAND,weapon);
        setDropChance(EquipmentSlot.MAINHAND,mood==Mood.FRIENDLY?0:0.12F);
        setCustomName(squadName(faction,mood));
    }
    static Component squadName(ResourceLocation identity,Mood attitude) {
        var mood=attitude.name().toLowerCase(java.util.Locale.ROOT);
        return MarineFaction.index(identity)>0
            ?Component.translatable("marine.rmodded."+identity.getPath()+"."+mood)
            :Component.translatable("marine.rmodded."+mood);
    }
    /** Explicit class deployment for future faction encounters.
     * Existing patrol and camp callers continue using legacy deployment.
     */
    void deployClass(UUID id, ResourceLocation identity, Mood attitude, BlockPos goal, long until, MarineRole assignedRole, int visualKit) {
        java.util.Objects.requireNonNull(assignedRole);
        setFaction(identity);
        int kit=visualKit&3;
        deploy(id,attitude,goal,until,kit);
        role=assignedRole;
        setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(FactionEquipment.primary(faction,role,mood,kit)));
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
        tag.putInt("Kit",kit());
        tag.putInt("Utility",utility);
        if(!stowedPrimary.isEmpty()) {
            tag.put("StowedPrimary",stowedPrimary.save(registryAccess()));
            tag.putInt("UtilityTicks",utilityTicks);
        }
        tag.putUUID("Squad",squad);
        tag.putString("Mood",mood.name());
        tag.putString("Faction",faction.toString());
        tag.putString("Role",role.id);
        if(vault!=null) tag.putIntArray("VaultGate",new int[]{vault.minX(),vault.minY(),vault.minZ(),vault.maxX(),vault.maxY(),vault.maxZ()});
        tag.putLong("Until",expires);
        if(post!=null) tag.putLong("Post",post.asLong());
        if(exit!=null) tag.putLong("Exit",exit.asLong());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        utility=tag.getInt("Utility");
        if(getOffhandItem().getItem() instanceof Arsenal.Bomb) reserveUtility(getOffhandItem().is(Arsenal.SMOKE.get())?1:2);
        if(tag.contains("StowedPrimary")) {
            stowedPrimary=ItemStack.parseOptional(registryAccess(),tag.getCompound("StowedPrimary"));
            utilityTicks=Math.max(1,tag.getInt("UtilityTicks"));
        }
        if(tag.hasUUID("Squad")) squad=tag.getUUID("Squad");
        if(tag.contains("Mood")) {
            try { mood=Mood.valueOf(tag.getString("Mood")); }
            catch(IllegalArgumentException ignored) { mood=Mood.FRIENDLY; }
        }
        var savedFaction=ResourceLocation.tryParse(tag.getString("Faction"));
        setFaction(tag.getString("Faction").isEmpty() || savedFaction==null?AMERICAN:savedFaction);
        getEntityData().set(LOOK,mood.ordinal()*4+(tag.getInt("Kit")&3));
        role=MarineRole.fromId(tag.getString("Role"),MarineRole.legacyKit(kit()));
        var gate=tag.getIntArray("VaultGate");
        vault=gate.length==6?new net.minecraft.world.level.levelgen.structure.BoundingBox(gate[0],gate[1],gate[2],gate[3],gate[4],gate[5]):null;
        expires=tag.getLong("Until");
        if(tag.contains("Post")) guard(BlockPos.of(tag.getLong("Post")));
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
        if(cooldown>0) cooldown--;
        if(!stowedPrimary.isEmpty()) {
            if(--utilityTicks<=0) {
                if(getTarget() instanceof Player target && target.isAlive() && hasLineOfSight(target)) {
                    Charge.launch(level,this,getMainHandItem(),target.getEyePosition().subtract(getEyePosition()).normalize());
                    swing(InteractionHand.MAIN_HAND);
                }
                setItemSlot(EquipmentSlot.MAINHAND,stowedPrimary);
                stowedPrimary=ItemStack.EMPTY;
                cooldown=60;
            }
            return;
        }
        if(tickCount%5!=0) return;
        viewers.replaceAll((player,previous) -> {
            int current=bandsFor(player);
            return previous==current ? previous : sendBands(player,current);
        });
        if(hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)) {
            setTarget(null);
            getNavigation().stop();
            return;
        }
        Player attack=null;
        boolean waiting=false;
        for(var p:level.players()) {
            double d=distanceToSqr(p);
            int sight=getMainHandItem().is(Arsenal.SNIPER.get())?36:24;
            if(!eligible(p) || d>sight*sight || !hasLineOfSight(p)) continue;
            if(mood!=Mood.HOSTILE && state(p)!=ANGRY && d>12*12) continue;
            if(challenge(p)) {
                if(attack==null || d<distanceToSqr(attack)) attack=p;
            } else if(toll() && state(p)!=PAID) waiting=true;
        }
        if(attack!=getTarget()) {
            getNavigation().stop();
            setTarget(attack);
        }
        if(attack!=null) {
            if(role==MarineRole.OFFICER && mood==Mood.HOSTILE && !stationed()
                && exit!=null && expires>0 && tickCount%40==0 && isAlive()
                && MilitaryModule.EXPANDED_PATROLS.get() && MilitaryModule.REINFORCEMENTS.get())
                Patrols.reinforce(level,this,squad,exit,expires);
            double distance=distanceTo(attack);
            var aim=attack.getEyePosition().subtract(getEyePosition()).normalize();
            if(utility!=0 && cooldown==0 && distance>=5 && distance<=15 && random.nextInt(4)==0) {
                stowedPrimary=getMainHandItem().copy();
                if(!stowedPrimary.isEmpty()) {
                    setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(utility==1?SMOKE.get():FRAG.get()));
                    utility=0; utilityTicks=8; getNavigation().stop(); return;
                }
            }
            if(getMainHandItem().getItem() instanceof Arsenal.Gun gun && distance>2 && distance<=gun.range) {
                getNavigation().stop();
                getLookControl().setLookAt(attack,35,35);
                if(cooldown==0) {
                    gun.fire(level,this,aim,attack);
                    swing(InteractionHand.MAIN_HAND);
                    cooldown=gun.delay+24;
                }
            }
            return;
        }
        if(waiting) { getNavigation().stop(); return; }
        if(tickCount%20!=0) return;
        if(post!=null) {
            if(!blockPosition().closerThan(post,3)) getNavigation().moveTo(post.getX()+0.5,post.getY(),post.getZ()+0.5,0.78);
            return;
        }
        if(exit==null) return;
        var delta=Vec3.atBottomCenterOf(exit).subtract(position()).multiply(1,0,1);
        if(delta.lengthSqr()<9) { discard(); return; }
        var next=BlockPos.containing(position().add(delta.normalize().scale(Math.min(10,delta.length()))));
        if(!level.hasChunkAt(next)) return;
        var goal=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,next);
        getNavigation().moveTo(goal.getX()+0.5,goal.getY(),goal.getZ()+0.5,0.78);
    }
}

