package com.rmodded.mutations;

import com.rmodded.RModded;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Regional REMMY mutations: hidden contaminated regions where some natural spawns
 * grow larger, tougher and faster, and drop peppers. Only vanilla animals and monsters
 * are affected, so other mods' creatures and bosses are left alone.
 */
public final class MutationsModule {
    private MutationsModule() {}
    public static final String TAG="rmodded:mutated";
    static final ResourceLocation BONUS=RModded.id("mutation");
    /** Region cell size in blocks; contamination is decided per cell from the world seed. */
    public static final int CELL=256;
    static final String[] PEPPERS={"bell","jalapeno","frost","ghost","volcano"};

    private static final ModConfigSpec.Builder CONFIG=new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue ENABLED=CONFIG.define("mutationsEnabled",true);
    static final ModConfigSpec.IntValue REGION_PERCENT=CONFIG.defineInRange("contaminatedRegionPercent",8,0,100);
    static final ModConfigSpec.DoubleValue REGION_CHANCE=CONFIG.defineInRange("mutationChanceInRegion",0.15,0,1);
    static final ModConfigSpec.DoubleValue WILD_CHANCE=CONFIG.defineInRange("mutationChanceElsewhere",0.01,0,1);
    static final ModConfigSpec.DoubleValue LAB_CHANCE=CONFIG.defineInRange("mutationChanceAtLaboratories",0.4,0,1);

    public static void init(IEventBus modBus,ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER,CONFIG.build(),"rmodded-mutations-server.toml");
        NeoForge.EVENT_BUS.addListener(MutationsModule::spawn);
        NeoForge.EVENT_BUS.addListener(MutationsModule::drops);
    }

    /** Pure and deterministic: same world seed and cell always give the same answer. */
    public static boolean contaminated(long worldSeed,int blockX,int blockZ,int percent) {
        long cx=Math.floorDiv(blockX,CELL), cz=Math.floorDiv(blockZ,CELL);
        long h=worldSeed^0x52454D4D59L^(cx*0x9E3779B97F4A7C15L)^(cz*0xC2B2AE3D27D4EB4FL);
        h^=h>>>31; h*=0xBF58476D1CE4E5B9L; h^=h>>>29; h*=0x94D049BB133111EBL; h^=h>>>32;
        return Math.floorMod(h,100L)<percent;
    }

    public static boolean eligible(Mob mob) {
        if(!(mob instanceof Monster || mob instanceof Animal)) return false;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        return id.getNamespace().equals("minecraft") && !mob.getTags().contains(TAG);
    }

    static boolean atLaboratory(ServerLevel level,BlockPos pos) {
        var lab=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("laboratory"));
        return lab!=null && level.structureManager().getStructureWithPieceAt(pos,lab).isValid();
    }

    public static double chance(ServerLevel level,BlockPos pos,boolean checkLab) {
        if(checkLab && atLaboratory(level,pos)) return LAB_CHANCE.get();
        return contaminated(level.getSeed(),pos.getX(),pos.getZ(),REGION_PERCENT.get())?REGION_CHANCE.get():WILD_CHANCE.get();
    }

    private static void spawn(FinalizeSpawnEvent event) {
        if(!ENABLED.get() || event.isSpawnCancelled()) return;
        var type=event.getSpawnType();
        if(type!=MobSpawnType.NATURAL && type!=MobSpawnType.CHUNK_GENERATION) return;
        var mob=event.getEntity();
        if(!eligible(mob)) return;
        var level=event.getLevel().getLevel();
        // Structure lookups are only safe outside chunk generation.
        double p=chance(level,BlockPos.containing(event.getX(),event.getY(),event.getZ()),type==MobSpawnType.NATURAL);
        if(mob.getRandom().nextDouble()<p) mutate(mob);
    }

    /** Grows the mob, raises health, damage and speed, and names it. Safe to call once; tagged afterwards. */
    public static void mutate(Mob mob) {
        if(mob.getTags().contains(TAG)) return;
        mob.addTag(TAG);
        add(mob,Attributes.SCALE,0.35);
        add(mob,Attributes.MAX_HEALTH,1.0);
        add(mob,Attributes.ATTACK_DAMAGE,0.5);
        add(mob,Attributes.MOVEMENT_SPEED,0.15);
        add(mob,Attributes.KNOCKBACK_RESISTANCE,0.5);
        mob.setHealth(mob.getMaxHealth());
        mob.setCustomName(Component.translatable("mutation.rmodded.name",mob.getType().getDescription()));
    }
    private static void add(Mob mob,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,double amount) {
        var instance=mob.getAttribute(attribute);
        if(instance==null || instance.hasModifier(BONUS)) return;
        instance.addPermanentModifier(new AttributeModifier(BONUS,amount,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private static void drops(LivingDropsEvent event) {
        if(!(event.getEntity() instanceof Mob mob) || !mob.getTags().contains(TAG)) return;
        for(var stack:loot(mob.getRandom())) {
            event.getDrops().add(new ItemEntity(mob.level(),mob.getX(),mob.getY(),mob.getZ(),stack));
        }
    }

    /** Mutated drops: usually a pepper, sometimes seeds of the same strain. */
    public static java.util.List<ItemStack> loot(RandomSource random) {
        var out=new java.util.ArrayList<ItemStack>();
        String strain=PEPPERS[random.nextInt(PEPPERS.length)];
        if(random.nextFloat()<0.6F) BuiltInRegistries.ITEM.getOptional(RModded.id(strain+"_pepper")).ifPresent(i->out.add(new ItemStack(i,1+random.nextInt(2))));
        if(random.nextFloat()<0.2F) BuiltInRegistries.ITEM.getOptional(RModded.id(strain+"_pepper_seeds")).ifPresent(i->out.add(new ItemStack(i)));
        return out;
    }
}
