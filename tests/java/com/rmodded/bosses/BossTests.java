package com.rmodded.bosses;

import com.rmodded.RModded;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class BossTests {
    private static HollowGuardian boss(GameTestHelper h,BlockPos home) {
        var boss=BossesModule.HOLLOW_GUARDIAN.get().create(h.getLevel());
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        h.getLevel().addFreshEntity(boss);
        return boss;
    }
    private static Player player(GameTestHelper h,BlockPos at) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        p.moveTo(at.getBottomCenter());
        return p;
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void templeArena(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("forest_temple"));
        h.assertTrue(site!=null,"Forest temple not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x-12,origin.z-12);
        var center=new BlockPos(chunk.getMiddleBlockX(),75,chunk.getMiddleBlockZ());
        var piece=new TemplePiece(center,0x7e3bL<<2);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Temple did not survive save");
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/temple_cache")),"Secret cache missing");
        h.assertTrue(level.getBlockState(cache.above()).is(Blocks.MOSSY_COBBLESTONE),"Cache not hidden under a loose block");
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var bosses=level.getEntitiesOfClass(HollowGuardian.class,new net.minecraft.world.phys.AABB(center).inflate(20));
            if(bosses.isEmpty()) bosses=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof HollowGuardian g && g.distanceToSqr(center.getCenter())<400).map(e->(HollowGuardian)e).toList();
            h.assertTrue(bosses.size()==1,"Expected one guardian, found "+bosses.size());
            var g=bosses.getFirst();
            h.assertTrue(piece.at(0,1,0).equals(g.home()),"Guardian not bound to the dais");
            h.assertTrue(!g.removeWhenFarAway(100000) && g.isPersistenceRequired(),"Guardian may despawn");
            g.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void bossLeashAndReset(GameTestHelper h) {
        var home=h.absolutePos(new BlockPos(2,1,2));
        var g=boss(h,home);
        try {
            g.teleportTo(home.getX()+40,home.getY(),home.getZ());
            g.aiStep();
            h.assertTrue(g.distanceToSqr(home.getCenter())<4,"Guardian not pulled back to its arena");
            var attacker=player(h,home.offset(3,0,0));
            g.hurt(h.getLevel().damageSources().playerAttack(attacker),60);
            h.assertTrue(g.damageDealt().getOrDefault(attacker.getUUID(),0F)>50,"Damage not tracked");
            g.setHealth(g.getMaxHealth()*0.4F);
            g.aiStep();
            h.assertTrue(g.phase()==1 && g.liveAdds()==3,"Phase one did not call 3 adds: phase "+g.phase()+" adds "+g.liveAdds());
            h.assertTrue(g.callAdds(h.getLevel(),10)==1 && g.liveAdds()==HollowGuardian.MAX_ADDS,"Adds not bounded");
            g.setHealth(g.getMaxHealth()*0.2F);
            g.aiStep();
            h.assertTrue(g.phase()==2,"Did not enrage");
            var copy=BossesModule.HOLLOW_GUARDIAN.get().create(h.getLevel());
            copy.load(g.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(copy.phase()==2 && home.equals(copy.home()) && copy.damageDealt().size()==1,"Encounter state lost on reload");
            copy.discard();
            g.reset();
            h.assertTrue(g.getHealth()==g.getMaxHealth() && g.phase()==0 && g.damageDealt().isEmpty() && g.liveAdds()==0,"Reset incomplete");
        } finally {
            h.getLevel().getEntitiesOfClass(com.rmodded.creatures.Gnome.class,g.getBoundingBox().inflate(16)).forEach(e->e.discard());
            g.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void rootSlam(GameTestHelper h) {
        var home=h.absolutePos(new BlockPos(2,1,2));
        var g=boss(h,home);
        var near=player(h,home.offset(3,0,0));
        var far=player(h,home.offset(9,0,0));
        int hit=g.slam(h.getLevel(),List.of(near,far));
        h.assertTrue(hit==1,"Slam should hit exactly the near player, hit "+hit);
        h.assertTrue(near.getHealth()<near.getMaxHealth() && near.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"Near player not slammed");
        h.assertTrue(far.getHealth()==far.getMaxHealth() && !far.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"Far player was hit");
        h.assertTrue(HollowGuardian.SLAM_WINDUP>=20,"Slam needs at least a second of warning");
        g.discard();
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void perPlayerRewards(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(2,1,2));
        var g=boss(h,home);
        var sam=player(h,home.offset(2,0,0));
        var sean=player(h,home.offset(-2,0,0));
        var bystander=player(h,home.offset(0,0,2));
        var src=level.damageSources();
        g.hurt(src.playerAttack(sam),40);
        g.invulnerableTime=0;
        g.hurt(src.playerAttack(sean),40);
        g.invulnerableTime=0;
        g.hurt(src.playerAttack(bystander),2);
        Map<UUID,Player> who=Map.of(sam.getUUID(),sam,sean.getUUID(),sean,bystander.getUUID(),bystander);
        int rewarded=g.rewardParticipants(level,who::get);
        h.assertTrue(rewarded==2,"Expected two rewarded players, got "+rewarded);
        var heart=BossesModule.HOLLOW_HEART.get();
        h.assertTrue(sam.getInventory().countItem(heart)==1 && sean.getInventory().countItem(heart)==1,"Each fighter needs their own trophy");
        h.assertTrue(bystander.getInventory().countItem(heart)==0,"Token damage earned a reward");
        h.assertTrue(g.rewardParticipants(level,who::get)==0,"Rewards paid twice");
        g.discard();
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void templeOverworldSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var temple=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("forest_temple"));
        var spread=(RandomSpreadStructurePlacement)registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("forest_temples")).placement();
        var biomes=MultiNoiseBiomeSource.createFromPreset(registry.registryOrThrow(
                Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator=new NoiseBasedChunkGenerator(biomes,settings);
        for(long seed:new long[]{170126L,824913L,419207L}) {
            boolean found=false;
            var random=RandomState.create(settings.value(),registry.lookupOrThrow(Registries.NOISE),seed);
            for(int x=-6;x<=6 && !found;x++) for(int z=-6;z<=6 && !found;z++) {
                var chunk=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
                var start=temple.generate(registry,generator,biomes,random,level.getStructureManager(),seed,chunk,0,level,temple.biomes()::contains);
                if(start.isValid()) {
                    System.out.println("Forest temple natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                    found=true;
                }
            }
            h.assertTrue(found,"No forest temple candidate for seed "+seed);
        }
        h.succeed();
    }
}
