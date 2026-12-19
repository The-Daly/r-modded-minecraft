package com.rmodded.guns;

import net.minecraft.core.registries.Registries;

import com.rmodded.RModded;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.registries.*;

public final class Arsenal {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    public static final DeferredHolder<EntityType<?>,EntityType<Charge>> CHARGE=TYPES.register("fleet_charge",()->
        EntityType.Builder.<Charge>of(Charge::new,MobCategory.MISC).sized(0.25F,0.25F).clientTrackingRange(6).build("rmodded:fleet_charge"));
    public static void init(net.neoforged.bus.api.IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
    }
    static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RModded.MODID);
    public static final DeferredItem<Item> ROUND=ITEMS.register("fleet_round",()->new Item(new Item.Properties()));
    public static final DeferredItem<Item> LIGHT=ITEMS.register("light_round",()->new Item(new Item.Properties())),
        MEDIUM=ITEMS.register("medium_round",()->new Item(new Item.Properties())),
        HEAVY=ITEMS.register("heavy_round",()->new Item(new Item.Properties()));
    public static final DeferredItem<SwordItem> BOWIE=blade("bowie",4,-2.1F), BRASS=blade("brass_knuckles",2,-1.3F);
    public static final DeferredItem<Gun> PISTOL=gun("flintlock",22,8,28,1), MUSKET=gun("musket",42,12,50,1),
        SCATTER=gun("blunderbuss",12,14,56,7), SNIPER=gun("longwatch",72,18,80,1),
        SIDEARM=gun("harrier",26,6,12,1), RIFLE=gun("sentinel",48,9,20,1);
    public static final DeferredItem<Gun> GLOCK=modern("glock",26,2,8,3000,LIGHT),
        DEAGLE=modern("desert_eagle",32,6,18,3000,HEAVY),
        UMP=modern("ump45",30,2,5,5000,LIGHT),
        AK74U=modern("ak74u",38,3,6,6000,MEDIUM),
        AK47=modern("ak47",48,3,7,6000,MEDIUM),
        M16=modern("m16",54,3,6,6000,MEDIUM),
        M14=modern("m14",64,6,18,4000,HEAVY),
        M249=modern("m249",48,3,4,10000,MEDIUM),
        M60=modern("m60",52,6,9,10000,HEAVY);
    private static DeferredItem<Gun> modern(String id,int range,int power,int delay,int durability,DeferredItem<Item> ammo) {
        return ITEMS.register(id,()->new Gun(range,power,delay,1,durability,ammo));
    }
    public static final DeferredItem<Bomb> FRAG=ITEMS.register("burst_grenade",Bomb::new),
        SMOKE=ITEMS.register("smoke_bomb",Bomb::new);
    public static final DeferredItem<Item> HE_ROCKET=ITEMS.register("he_rocket",()->new Item(new Item.Properties().stacksTo(16))),
        FIRE_ROCKET=ITEMS.register("incendiary_rocket",()->new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Launcher> RPG=ITEMS.register("rpg",Launcher::new);

    private static DeferredItem<SwordItem> blade(String id,int power,float speed) {
        return ITEMS.register(id,()->new SwordItem(Tiers.IRON,new Item.Properties()
            .attributes(SwordItem.createAttributes(Tiers.IRON,power,speed))));
    }
    private static DeferredItem<Gun> gun(String id,int range,int power,int delay,int pellets) {
        return ITEMS.register(id,()->new Gun(range,power,delay,pellets));
    }
    public static final class Gun extends Item {
        public final int range,power,delay,pellets;
        private final DeferredItem<Item> ammo;
        Gun(int range,int power,int delay,int pellets) { this(range,power,delay,pellets,0,ROUND); }
        Gun(int range,int power,int delay,int pellets,int durability,DeferredItem<Item> ammo) {
            super(durability>0?new Properties().durability(durability):new Properties().stacksTo(1));
            this.ammo=ammo;
            this.range=range; this.power=power; this.delay=delay; this.pellets=pellets;
        }
        @Override public boolean isValidRepairItem(ItemStack stack,ItemStack material) {
            return stack.isDamageableItem() && material.is(Items.IRON_INGOT);
        }
        @Override public InteractionResultHolder<ItemStack> use(Level world,Player p,InteractionHand hand) {
            var gun=p.getItemInHand(hand);
            if(world instanceof ServerLevel level) {
                if(p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(gun);
                var rounds=p.getInventory().items.stream().filter(s->s.is(ammo.get())).findFirst();
                if(rounds.isEmpty() && !p.isCreative()) {
                    p.displayClientMessage(Component.translatable("guns.rmodded.empty"),true);
                    return InteractionResultHolder.fail(gun);
                }
                rounds.ifPresent(s->s.consume(1,p));
                boolean aimed=scoped(p,gun);
                fire(level,p,p.getLookAngle(),null,aimed?SCOPE_RANGE:1,aimed?SCOPE_DAMAGE:1);
                if(gun.isDamageableItem() && !p.isCreative()) gun.hurtAndBreak(1,p,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);
                for(var type:new Gun[]{PISTOL.get(),MUSKET.get(),SCATTER.get(),SNIPER.get(),SIDEARM.get(),RIFLE.get(),GLOCK.get(),DEAGLE.get(),UMP.get(),AK74U.get(),AK47.get(),M16.get(),M14.get(),M249.get(),M60.get()})
                    p.getCooldowns().addCooldown(type,delay);
            }
            return InteractionResultHolder.sidedSuccess(gun,world.isClientSide);
        }
        public void fire(ServerLevel level,LivingEntity shooter,Vec3 direction,Player intended) {
            fire(level,shooter,direction,intended,1,1);
        }
        /** Scoped weapons: sneak to aim down the scope for longer range and harder hits. */
        public static final double SCOPE_RANGE=1.5;
        public static final float SCOPE_DAMAGE=1.25F;
        public static boolean hasScope(ItemStack stack) {
            return stack.is(SNIPER.get()) || stack.is(M14.get());
        }
        public static boolean scoped(LivingEntity user,ItemStack stack) {
            return hasScope(stack) && user.isShiftKeyDown();
        }
        public void fire(ServerLevel level,LivingEntity shooter,Vec3 direction,Player intended,double rangeScale,float damageScale) {
            int range=(int)Math.round(this.range*rangeScale);
            float power=this.power*damageScale;
            var start=shooter.getEyePosition();
            level.playSound(null,shooter.blockPosition(),SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS,1.3F,range>40?0.55F:0.9F);
            var damage=new java.util.HashMap<LivingEntity,Float>();
            for(int i=0;i<pellets;i++) {
                var rng=shooter.getRandom();
                var dir=i==0?direction:direction.add(rng.nextGaussian()*0.12,rng.nextGaussian()*0.09,rng.nextGaussian()*0.12).normalize();
                var end=level.clip(new ClipContext(start,start.add(dir.scale(range)),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,shooter)).getLocation();
                LivingEntity nearest=null;
                double best=start.distanceToSqr(end);
                for(var victim:level.getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(1))) {
                    if(victim==shooter || !victim.isAlive() || victim.isSpectator()) continue;
                    var hit=victim.getBoundingBox().clip(start,end);
                    if(hit.isPresent() && start.distanceToSqr(hit.get())<best) {
                        nearest=victim;
                        best=start.distanceToSqr(hit.get());
                    }
                }
                if(nearest!=null && (intended==null || nearest==intended)
                    && (!(shooter instanceof Player a && nearest instanceof Player b) || a.canHarmPlayer(b)))
                    damage.merge(nearest,(float)power/pellets,Float::sum);
                if(i==0) for(double dist=1;dist<Math.sqrt(best);dist+=1.5) {
                    var point=start.add(dir.scale(dist));
                    level.sendParticles(ParticleTypes.SMOKE,point.x,point.y,point.z,1,0,0,0,0);
                }
            }
            var source=shooter instanceof Player p?level.damageSources().playerAttack(p):level.damageSources().mobAttack(shooter);
            damage.forEach((target,amount)->target.hurt(source,intended==null?amount:amount*0.45F));
        }
    }
    /** Shoulder launcher: fires the rocket in the off hand, else the first HE then incendiary rocket found.
     * Rockets never break blocks, so bases and towns stay intact.
     */
    public static final class Launcher extends Item {
        public static final int DURABILITY=500, RELOAD=60;
        Launcher() { super(new Properties().durability(DURABILITY)); }
        @Override public boolean isValidRepairItem(ItemStack stack,ItemStack material) { return material.is(Items.IRON_INGOT); }
        public static ItemStack pickRocket(Player p) {
            var off=p.getOffhandItem();
            if(off.is(HE_ROCKET.get()) || off.is(FIRE_ROCKET.get())) return off;
            for(var kind:new Item[]{HE_ROCKET.get(),FIRE_ROCKET.get()})
                for(var s:p.getInventory().items) if(s.is(kind)) return s;
            return ItemStack.EMPTY;
        }
        @Override public InteractionResultHolder<ItemStack> use(Level world,Player p,InteractionHand hand) {
            var launcher=p.getItemInHand(hand);
            if(world instanceof ServerLevel level) {
                if(p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(launcher);
                var rocket=pickRocket(p);
                if(rocket.isEmpty() && !p.isCreative()) {
                    p.displayClientMessage(Component.translatable("guns.rmodded.no_rocket"),true);
                    return InteractionResultHolder.fail(launcher);
                }
                var load=rocket.isEmpty()?new ItemStack(HE_ROCKET.get()):rocket.copyWithCount(1);
                Charge.rocket(level,p,load,p.getLookAngle());
                if(!p.isCreative()) rocket.shrink(1);
                level.playSound(null,p.blockPosition(),SoundEvents.FIREWORK_ROCKET_LAUNCH,SoundSource.PLAYERS,1.6F,0.5F);
                if(!p.isCreative()) launcher.hurtAndBreak(1,p,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);
                p.getCooldowns().addCooldown(this,RELOAD);
            }
            return InteractionResultHolder.sidedSuccess(launcher,world.isClientSide);
        }
    }
    public static final class Bomb extends Item {
        Bomb() { super(new Properties().stacksTo(16)); }
        @Override public InteractionResultHolder<ItemStack> use(Level world,Player p,InteractionHand hand) {
            var stack=p.getItemInHand(hand);
            if(world instanceof ServerLevel level) {
                Charge.launch(level,p,stack,p.getLookAngle());
                stack.consume(1,p);
                p.getCooldowns().addCooldown(this,30);
            }
            return InteractionResultHolder.sidedSuccess(stack,world.isClientSide);
        }
    }
}
