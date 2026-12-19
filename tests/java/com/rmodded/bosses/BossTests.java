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
import net.minecraft.world.entity.EntityType;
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
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void groundedDungeonTerrain(GameTestHelper h) {
        var level=h.getLevel();
        var center=h.absolutePos(new BlockPos(0,32,0));
        var bounds=new BoundingBox(center.getX()-2,center.getY()-6,center.getZ()-2,
            center.getX()+2,center.getY()+4,center.getZ()+2);
        var clip=new BoundingBox(bounds.minX(),bounds.minY(),bounds.minZ(),
            center.getX(),bounds.maxY(),bounds.maxZ());
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
            level.setBlock(center.offset(x,-6,z),Blocks.STONE.defaultBlockState(),2);
            for(int y=-5;y<=4;y++)level.setBlock(center.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
        }
        var expansion=new DungeonExpansion(level,bounds,clip,center::offset,true);
        expansion.ridge(0,0,2,2,3,Blocks.COBBLESTONE,Blocks.MOSS_BLOCK);
        for(int y=-5;y<0;y++)
            h.assertTrue(level.getBlockState(center.offset(0,y,0)).is(Blocks.COBBLESTONE),"Floating ridge foundation");
        h.assertTrue(level.isEmptyBlock(center.offset(1,-1,0)),"Foundation escaped current clip");
        h.assertTrue(level.getBlockState(center.offset(0,-6,0)).is(Blocks.STONE),"Natural support replaced");
        h.succeed();
    }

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
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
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
        h.assertTrue(level.getBlockState(piece.at(-17,6,13)).is(Blocks.SHROOMLIGHT),"V3 templeArena signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(12,15,-13)).is(Blocks.DARK_OAK_LOG),"V10 elder tree branch missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(10,17,-13)).is(Blocks.AZALEA_LEAVES),"Elder tree canopy missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(10,17,-13)).getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT),"Elder tree canopy may decay");
        h.assertTrue(level.getBlockEntity(piece.at(-12,1,-11)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -12,1,-11");
        h.assertTrue(level.getBlockEntity(piece.at(12,1,14)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 12,1,14");
        var outer=piece.at(-36,1,28);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(14,1,34);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-32,1,27);
        if(!level.getBlockState(interior).is(Blocks.SPRUCE_PLANKS)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.SPRUCE_PLANKS),"V6 interior signature missing after serialization");
        var facade=piece.at(35,3,18);
        if(!level.getBlockState(facade).is(Blocks.GREEN_STAINED_GLASS)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.GREEN_STAINED_GLASS),"V8 facade signature missing after serialization");
        var landscape=piece.at(-42,1,16);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.MOSSY_STONE_BRICKS),"V9 landscape supply floor missing");
        var crown=piece.at(-12,13,-11);
        if(!level.getBlockState(crown).is(Blocks.SHROOMLIGHT)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.SHROOMLIGHT),"V10 core silhouette signature missing after serialization");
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
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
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
        for(var pair:new String[][]{{"forest_temple","forest_temples"},{"goblin_stronghold","goblin_strongholds"},{"desert_pyramid","desert_pyramids"},{"ruined_castle","ruined_castles"},{"ice_palace","ice_palaces"},{"abandoned_mine","abandoned_mines"},{"volcanic_fortress","volcanic_fortresses"},{"haunted_warship","haunted_warships"},{"military_bunker","military_bunkers"}}) {
        var temple=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id(pair[0]));
        var spread=(RandomSpreadStructurePlacement)registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id(pair[1])).placement();
        var biomes=MultiNoiseBiomeSource.createFromPreset(registry.registryOrThrow(
                Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator=new NoiseBasedChunkGenerator(biomes,settings);
        for(long seed:new long[]{170126L,824913L,419207L}) {
            boolean found=false;
            var random=RandomState.create(settings.value(),registry.lookupOrThrow(Registries.NOISE),seed);
            // Rare desert sites require a broader search; visit near rings first and retain the same validity criteria.
            int limit=pair[0].equals("desert_pyramid")?12:6;
            for(int ring=0;ring<=limit&&!found;ring++) for(int x=-ring;x<=ring&&!found;x++) for(int z=-ring;z<=ring&&!found;z++) {
                if(Math.max(Math.abs(x),Math.abs(z))!=ring) continue;
                var chunk=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
                var start=temple.generate(registry,generator,biomes,random,level.getStructureManager(),seed,chunk,0,level,temple.biomes()::contains);
                if(start.isValid()) {
                    System.out.println(pair[0]+" natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                    found=true;
                }
            }
            h.assertTrue(found,"No "+pair[0]+" candidate for seed "+seed);
        }
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void dungeonBiomeThemes(GameTestHelper h) {
        if(!net.neoforged.fml.ModList.get().isLoaded("biomesoplenty")) { h.succeed(); return; }
        var registry=h.getLevel().registryAccess();
        var biomes=registry.registryOrThrow(Registries.BIOME);
        var structures=registry.registryOrThrow(Registries.STRUCTURE);
        String[][] themes={{"forest_temple","rainforest"},{"goblin_stronghold","ominous_woods"},
            {"desert_pyramid","dryland"},{"ruined_castle","highland"},{"ice_palace","tundra"},
            {"abandoned_mine","crag"},{"volcanic_fortress","volcanic_plains"},{"military_bunker","grassland"}};
        for(var pair:themes) {
            var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("biomesoplenty",pair[1]);
            var biome=biomes.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.BIOME,id));
            var dungeon=structures.get(RModded.id(pair[0]));
            h.assertTrue(dungeon!=null && dungeon.biomes().contains(biome),"BOP theme excluded: "+pair[0]+" / "+id);
        }
        var ocean=biomes.getHolderOrThrow(net.minecraft.world.level.biome.Biomes.DEEP_OCEAN);
        var ship=structures.get(RModded.id("haunted_warship"));
        h.assertTrue(ship.biomes().contains(ocean),"Haunted warship lost deep ocean");
        var plains=biomes.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.BIOME,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("biomesoplenty","grassland")));
        h.assertTrue(!ship.biomes().contains(plains),"Haunted warship should not generate in inland grasslands");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void goblinHall(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("goblin_stronghold"));
        h.assertTrue(site!=null,"Goblin stronghold not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x+12,origin.z-12);
        // Remote chunks must be tracked as entities, not only loaded as block data.
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var surface=new BlockPos(chunk.getMiddleBlockX(),90,chunk.getMiddleBlockZ());
        var piece=new HoldPiece(surface,0x6017L<<3);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Stronghold did not survive save");
        h.assertTrue(piece.surface().equals(surface),"Surface anchor drifted");
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(-7,-17,2)).is(Blocks.DEEPSLATE_BRICKS),"V3 goblinHall signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(6,-15,5)).is(Blocks.AIR),"V3 goblinHall signature geometry missing after save and placement");
        for(int y=HoldPiece.FLOOR+1;y<=0;y++)
            h.assertTrue(level.getBlockState(piece.at(0,y,HoldPiece.SHAFT_Z)).is(Blocks.SCAFFOLDING),"Shaft broken at y "+y);
        h.assertTrue(level.getBlockEntity(piece.at(-8,-17,6)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -8,-17,6");
        h.assertTrue(level.getBlockEntity(piece.at(9,-17,8)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 9,-17,8");
        var outer=piece.at(-35,-17,0);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(15,1,25);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-39,-17,3);
        if(!level.getBlockState(interior).is(Blocks.DARK_OAK_PLANKS)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.DARK_OAK_PLANKS),"V6 interior signature missing after serialization");
        var facade=piece.at(18,7,18);
        if(!level.getBlockState(facade).is(Blocks.DEEPSLATE_BRICK_SLAB)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.DEEPSLATE_BRICK_SLAB),"V8 facade signature missing after serialization");
        var landscape=piece.at(-6,1,39);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.COARSE_DIRT),"V9 landscape supply floor missing");
        var crown=piece.at(-2,8,9);
        if(!level.getBlockState(crown).is(Blocks.DEEPSLATE_BRICKS)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.DEEPSLATE_BRICKS),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/hold_cache")),"Hidden cache missing");
        h.assertTrue(level.getBlockState(piece.crack()).is(Blocks.CRACKED_DEEPSLATE_BRICKS),"No cracked brick in front of the cache");
        for(var d:net.minecraft.core.Direction.values()) {
            var n=cache.relative(d);
            if(n.equals(piece.crack())) continue;
            h.assertTrue(level.getBlockState(n).isSolidRender(level,n),"Cache exposed on side "+d);
        }
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var kings=level.getEntitiesOfClass(GoblinKing.class,new net.minecraft.world.phys.AABB(piece.throne()).inflate(8));
            if(kings.isEmpty()) kings=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof GoblinKing k && k.distanceToSqr(surface.getCenter())<40*40).map(e->(GoblinKing)e).toList();
            h.assertTrue(kings.size()==1,"Expected one king, found "+kings.size());
            h.assertTrue(piece.throne().equals(kings.getFirst().home()),"King not bound to the throne");
            kings.forEach(GoblinKing::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void goblinGuard(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(2,1,2));
        var king=BossesModule.GOBLIN_KING.get().create(level);
        king.moveTo(home.getBottomCenter());
        king.bind(home);
        level.addFreshEntity(king);
        try {
            var attacker=player(h,home.offset(2,0,0));
            h.assertTrue(!king.guarded(),"Guarded before phase one");
            king.setHealth(king.getMaxHealth()*0.45F);
            king.aiStep();
            h.assertTrue(king.phase()==1 && king.liveAdds()==4 && king.guarded(),"Phase one should call 4 gremlins and guard");
            float before=king.getHealth();
            king.hurt(level.damageSources().playerAttack(attacker),20);
            float guardedLoss=before-king.getHealth();
            h.assertTrue(Math.abs(guardedLoss-20*GoblinKing.GUARDED)<1.5F,"Guard did not reduce damage: "+guardedLoss);
            h.assertTrue(king.warCry(level,10)==2 && king.liveAdds()==GoblinKing.MAX_ADDS,"War cry not bounded");
            level.getEntitiesOfClass(com.rmodded.creatures.Gremlin.class,king.getBoundingBox().inflate(16)).forEach(e->e.discard());
            h.assertTrue(!king.guarded(),"Still guarded with no gremlins");
            king.invulnerableTime=0;
            before=king.getHealth();
            king.hurt(level.damageSources().playerAttack(attacker),20);
            h.assertTrue(before-king.getHealth()>guardedLoss*2,"Unguarded damage not restored");
            var near=player(h,home.offset(3,0,0));
            var far=player(h,home.offset(12,0,0));
            h.assertTrue(king.treasureDash(near) && near.getHealth()<near.getMaxHealth(),"Dash missed a close target");
            h.assertTrue(!king.treasureDash(far) && far.getHealth()==far.getMaxHealth(),"Dash hit a distant target");
        } finally {
            level.getEntitiesOfClass(com.rmodded.creatures.Gremlin.class,king.getBoundingBox().inflate(16)).forEach(e->e.discard());
            king.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void pharaohTomb(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("desert_pyramid"));
        h.assertTrue(site!=null,"Desert pyramid not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x-12,origin.z+12);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var center=new BlockPos(chunk.getMiddleBlockX(),70,chunk.getMiddleBlockZ());
        var piece=new PyramidPiece(center,0x9a7aL<<4);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Pyramid did not survive save");
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(-18,5,12)).is(Blocks.CUT_SANDSTONE),"V3 pharaohTomb signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(5,9,18)).is(Blocks.GOLD_BLOCK),"V3 pharaohTomb signature geometry missing after save and placement");
        for(int z=PyramidPiece.HALL+1;z<=PyramidPiece.R;z++)
            h.assertTrue(level.isEmptyBlock(piece.at(0,1,z)) && level.isEmptyBlock(piece.at(0,2,z)),"Entrance corridor blocked at "+z);
        h.assertTrue(level.isEmptyBlock(piece.at(0,1,0)),"Tomb hall not hollow");
        h.assertTrue(level.getBlockEntity(piece.at(-12,1,16)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -12,1,16");
        h.assertTrue(level.getBlockEntity(piece.at(12,1,16)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 12,1,16");
        var outer=piece.at(-35,1,24);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(17,1,41);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-31,2,20);
        if(!level.getBlockState(interior).is(Blocks.DECORATED_POT)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.DECORATED_POT),"V6 interior signature missing after serialization");
        var facade=piece.at(-47,4,25);
        if(!level.getBlockState(facade).is(Blocks.CHISELED_SANDSTONE)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.CHISELED_SANDSTONE),"V8 facade signature missing after serialization");
        var landscape=piece.at(-36,1,45);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.SMOOTH_SANDSTONE),"V9 landscape supply floor missing");
        var crown=piece.at(0,16,0);
        if(!level.getBlockState(crown).is(Blocks.GOLD_BLOCK)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.GOLD_BLOCK),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/pyramid_cache")),"Burial cache missing");
        for(var d:net.minecraft.core.Direction.values()) {
            var n=cache.relative(d);
            if(n.equals(piece.marker())) continue;
            h.assertTrue(level.getBlockState(n).isSolidRender(level,n),"Cache exposed on side "+d);
        }
        h.assertTrue(level.getBlockState(piece.marker()).is(Blocks.CHISELED_RED_SANDSTONE),"Missing cache marker");
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof ForgottenPharaoh f && f.distanceToSqr(center.getCenter())<30*30).map(e->(ForgottenPharaoh)e).toList();
            h.assertTrue(found.size()==1 && piece.sarcophagus().equals(found.getFirst().home()),"Expected one pharaoh on the dais");
            found.forEach(ForgottenPharaoh::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void pharaohAbilities(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(2,1,2));
        var boss=BossesModule.FORGOTTEN_PHARAOH.get().create(level);
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        level.addFreshEntity(boss);
        try {
            var near=player(h,home.offset(3,0,0));
            var mid=player(h,home.offset(8,0,0));
            var far=player(h,home.offset(14,0,0));
            h.assertTrue(boss.sandCurse(level,List.of(near,mid,far))==2 && near.hasEffect(MobEffects.BLINDNESS)
                && mid.hasEffect(MobEffects.BLINDNESS) && !far.hasEffect(MobEffects.BLINDNESS),"Curse radius wrong");
            boss.setHealth(boss.getMaxHealth()*0.45F);
            boss.aiStep();
            h.assertTrue(boss.phase()==1 && boss.liveAdds()==3,"Phase one should raise 3 servants");
            h.assertTrue(boss.raiseServants(level,10)==1 && boss.liveAdds()==ForgottenPharaoh.MAX_ADDS,"Servants not bounded");
            boss.setHealth(boss.getMaxHealth()*0.2F);
            boss.aiStep();
            h.assertTrue(boss.phase()==2,"Life drain phase not reached");
            float before=boss.getHealth();
            float nearBefore=near.getHealth();
            int drained=boss.lifeDrain(level,List.of(near,mid));
            h.assertTrue(drained==1 && near.getHealth()<nearBefore && mid.getHealth()==mid.getMaxHealth(),"Drain radius wrong");
            h.assertTrue(boss.getHealth()>before,"Drain did not heal the pharaoh");
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            boss.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void knightCastle(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("ruined_castle"));
        h.assertTrue(site!=null,"Ruined castle not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x+14,origin.z+14);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var center=new BlockPos(chunk.getMiddleBlockX(),72,chunk.getMiddleBlockZ());
        var piece=new CastlePiece(center,0x4c57L<<3);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Castle did not survive save");
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(0,8,14)).is(Blocks.STONE_BRICKS),"V3 knightCastle signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(-18,9,-10)).is(Blocks.IRON_BARS),"V3 knightCastle signature geometry missing after save and placement");
        for(int z=CastlePiece.WALL;z>=0;z--) h.assertTrue(level.isEmptyBlock(piece.at(0,1,z)),"Gate path blocked at "+z);
        h.assertTrue(level.getBlockEntity(piece.at(-13,1,4)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -13,1,4");
        h.assertTrue(level.getBlockEntity(piece.at(5,1,-11)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 5,1,-11");
        var outer=piece.at(-42,1,28);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(22,7,52);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-46,2,30);
        if(!level.getBlockState(interior).is(Blocks.DECORATED_POT)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.DECORATED_POT),"V6 interior signature missing after serialization");
        var facade=piece.at(41,8,-5);
        if(!level.getBlockState(facade).is(Blocks.RED_STAINED_GLASS)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.RED_STAINED_GLASS),"V8 facade signature missing after serialization");
        var landscape=piece.at(-18,1,59);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.COBBLESTONE),"V9 landscape supply floor missing");
        var crown=piece.at(11,22,-14);
        if(!level.getBlockState(crown).is(Blocks.LANTERN)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.LANTERN),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/castle_cache")),"Tower cache missing");
        for(var d:net.minecraft.core.Direction.values())
            h.assertTrue(level.getBlockState(cache.relative(d)).isSolidRender(level,cache.relative(d)),"Cache exposed on side "+d);
        h.assertTrue(level.getBlockState(piece.marker()).is(Blocks.MOSSY_COBBLESTONE),"Missing tower marker");
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof FallenKnight k && k.distanceToSqr(center.getCenter())<30*30).map(e->(FallenKnight)e).toList();
            h.assertTrue(found.size()==1 && piece.throne().equals(found.getFirst().home()),"Expected one knight at the throne");
            found.forEach(FallenKnight::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void knightAbilities(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(2,1,2));
        var knight=BossesModule.FALLEN_KNIGHT.get().create(level);
        knight.moveTo(home.getBottomCenter());
        knight.bind(home);
        level.addFreshEntity(knight);
        try {
            var attacker=player(h,home.offset(2,0,0));
            float before=knight.getHealth();
            knight.hurt(level.damageSources().playerAttack(attacker),20);
            float open=before-knight.getHealth();
            knight.raiseGuard();
            h.assertTrue(knight.guarding(),"Guard not raised");
            knight.invulnerableTime=0;
            before=knight.getHealth();
            knight.hurt(level.damageSources().playerAttack(attacker),20);
            float guarded=before-knight.getHealth();
            h.assertTrue(guarded<open*0.25F,"Shield Wall did not cut damage: open "+open+" guarded "+guarded);
            for(int i=0;i<FallenKnight.GUARD_TICKS;i++) knight.aiStep();
            h.assertTrue(!knight.guarding(),"Guard never dropped");
            var near=player(h,home.offset(3,0,0));
            var far=player(h,home.offset(8,0,0));
            h.assertTrue(knight.cleave(level,List.of(near,far))==1 && near.getHealth()<near.getMaxHealth()
                && far.getHealth()==far.getMaxHealth(),"Cleave radius wrong");
            knight.setHealth(knight.getMaxHealth()*0.45F);
            knight.aiStep();
            h.assertTrue(knight.phase()==1 && knight.liveAdds()==3 && knight.guarding(),"Phase one should raise 3 soldiers and guard");
            h.assertTrue(knight.raiseFallen(level,10)==1 && knight.liveAdds()==FallenKnight.MAX_ADDS,"Soldiers not bounded");
            h.assertTrue(knight.money()[0]==15 && knight.money()[1]==35,"Intermediate tier money range");
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Skeleton.class,knight.getBoundingBox().inflate(16)).forEach(e->e.discard());
            knight.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void frostPalace(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("ice_palace"));
        h.assertTrue(site!=null,"Ice palace not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x-14,origin.z-14);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var center=new BlockPos(chunk.getMiddleBlockX(),72,chunk.getMiddleBlockZ());
        var piece=new PalacePiece(center,0x1ce5L<<3);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Palace did not survive save");
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(6,3,2)).is(Blocks.LIGHT_BLUE_STAINED_GLASS),"V3 frostPalace signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(0,29,-6)).is(Blocks.BLUE_ICE),"V10 frostPalace spire extension missing after save and placement");
        for(int z=PalacePiece.HALL;z>=0;z--) h.assertTrue(level.isEmptyBlock(piece.at(0,1,z)),"Arch path blocked at "+z);
        int melt=0;
        for(var p:BlockPos.betweenClosed(center.offset(-PalacePiece.R,0,-PalacePiece.R),center.offset(PalacePiece.R,20,PalacePiece.R)))
            if(level.getBlockState(p).is(Blocks.ICE)) melt++;
        h.assertTrue(melt==0,"Palace uses meltable ice");
        int valuables=0;
        for(var p:BlockPos.betweenClosed(center.offset(-PalacePiece.R,0,-PalacePiece.R),center.offset(PalacePiece.R,20,PalacePiece.R)))
            if(level.getBlockState(p).is(Blocks.DIAMOND_BLOCK)) valuables++;
        h.assertTrue(valuables==0,"Palace exposes free diamond blocks");
        h.assertTrue(level.getBlockEntity(piece.at(-15,1,-3)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -15,1,-3");
        h.assertTrue(level.getBlockEntity(piece.at(15,1,-3)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 15,1,-3");
        var outer=piece.at(-34,1,21);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(18,1,32);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-38,2,18);
        if(!level.getBlockState(interior).is(Blocks.BLUE_ICE)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.BLUE_ICE),"V6 interior signature missing after serialization");
        var facade=piece.at(47,4,16);
        if(!level.getBlockState(facade).is(Blocks.LIGHT_BLUE_STAINED_GLASS)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.LIGHT_BLUE_STAINED_GLASS),"V8 facade signature missing after serialization");
        var landscape=piece.at(-23,1,55);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.QUARTZ_BLOCK),"V9 landscape supply floor missing");
        var crown=piece.at(0,36,-6);
        if(!level.getBlockState(crown).is(Blocks.SEA_LANTERN)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.SEA_LANTERN),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/palace_cache")),"Spire cache missing");
        for(var d:net.minecraft.core.Direction.values())
            h.assertTrue(level.getBlockState(cache.relative(d)).isSolidRender(level,cache.relative(d)),"Cache exposed on side "+d);
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof FrostMatriarch m && m.distanceToSqr(center.getCenter())<30*30).map(e->(FrostMatriarch)e).toList();
            h.assertTrue(found.size()==1 && piece.throne().equals(found.getFirst().home()),"Expected one matriarch at the throne");
            found.forEach(FrostMatriarch::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void frostAbilities(GameTestHelper h) {
        var level=h.getLevel();
        // Open air beyond the 3x3 test enclosure, so its barrier walls do not block line of sight.
        var home=h.absolutePos(new BlockPos(24,1,24));
        level.getChunk(home);
        var boss=BossesModule.FROST_MATRIARCH.get().create(level);
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        level.addFreshEntity(boss);
        try {
            var target=player(h,home.offset(8,0,0));
            boss.markLance(level,target);
            h.assertTrue(boss.releaseLance(level,target) && target.getHealth()<target.getMaxHealth(),"Lance missed a visible target");
            var hidden=player(h,home.offset(0,0,8));
            boss.markLance(level,hidden);
            for(int y=0;y<=3;y++) for(int x=-1;x<=1;x++) level.setBlock(home.offset(x,y,4),Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(!boss.releaseLance(level,hidden) && hidden.getHealth()==hidden.getMaxHealth(),"Lance hit through cover");
            for(int y=0;y<=3;y++) for(int x=-1;x<=1;x++) level.setBlock(home.offset(x,y,4),Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(!boss.releaseLance(level,target),"Unmarked lance fired");
            var near=player(h,home.offset(-6,0,0));
            var far=player(h,home.offset(-15,0,0));
            h.assertTrue(boss.blizzard(level,List.of(near,far))==1 && near.getTicksFrozen()>0 && far.getTicksFrozen()==0,"Blizzard radius wrong");
            boss.setHealth(boss.getMaxHealth()*0.45F);
            boss.aiStep();
            h.assertTrue(boss.phase()==1 && boss.liveAdds()==3,"Phase one should call 3 strays");
            h.assertTrue(boss.callStrays(level,10)==1 && boss.liveAdds()==FrostMatriarch.MAX_ADDS,"Strays not bounded");
            boss.setHealth(boss.getMaxHealth()*0.2F);
            boss.aiStep();
            h.assertTrue(boss.iceArmor(),"Ice armor not active");
            var melee=player(h,home.offset(1,0,0));
            float before=boss.getHealth();
            boss.hurt(level.damageSources().playerAttack(melee),20);
            float meleeLoss=before-boss.getHealth();
            boss.invulnerableTime=0;
            var arrow=net.minecraft.world.entity.EntityType.ARROW.create(level);
            before=boss.getHealth();
            boss.hurt(level.damageSources().arrow(arrow,melee),20);
            float rangedLoss=before-boss.getHealth();
            h.assertTrue(rangedLoss>meleeLoss*1.5F,"Ice armor should favour ranged: melee "+meleeLoss+" ranged "+rangedLoss);
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Stray.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            boss.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void broodMine(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("abandoned_mine"));
        h.assertTrue(site!=null,"Abandoned mine not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x+16,origin.z);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var surface=new BlockPos(chunk.getMiddleBlockX(),95,chunk.getMiddleBlockZ());
        var piece=new MinePiece(surface,0xb200dL<<3);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid() && piece.surface().equals(surface),"Mine did not survive save");
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(-6,-21,2)).is(Blocks.TUFF),"V3 broodMine signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(0,-21,5)).is(Blocks.RAIL),"V3 broodMine signature geometry missing after save and placement");
        for(int y=MinePiece.FLOOR+1;y<=0;y++)
            h.assertTrue(level.getBlockState(piece.at(0,y,MinePiece.SHAFT_Z)).is(Blocks.SCAFFOLDING),"Shaft broken at y "+y);
        h.assertTrue(level.getBlockEntity(piece.at(8,-21,7)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 8,-21,7");
        h.assertTrue(level.getBlockEntity(piece.at(-8,-21,7)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -8,-21,7");
        var outer=piece.at(32,-21,0);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(-21,1,26);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-37,-21,25);
        if(!level.getBlockState(interior).is(Blocks.BARREL)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.BARREL),"V6 interior signature missing after serialization");
        var facade=piece.at(-25,8,18);
        if(!level.getBlockState(facade).is(Blocks.STONE_BRICK_WALL)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.STONE_BRICK_WALL),"V8 facade signature missing after serialization");
        var landscape=piece.at(11,1,39);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.GRAVEL),"V9 landscape supply floor missing");
        var crown=piece.at(-3,10,6);
        if(!level.getBlockState(crown).is(Blocks.SPRUCE_STAIRS)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.SPRUCE_STAIRS),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/mine_cache")),"Miner's cache missing");
        for(var d:net.minecraft.core.Direction.values()) {
            var n=cache.relative(d);
            if(n.equals(piece.crack())) continue;
            h.assertTrue(level.getBlockState(n).isSolidRender(level,n),"Cache exposed on side "+d);
        }
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof Broodmother b && b.distanceToSqr(surface.getCenter())<45*45).map(e->(Broodmother)e).toList();
            h.assertTrue(found.size()==1 && piece.nest().equals(found.getFirst().home()),"Expected one broodmother at the nest");
            found.forEach(Broodmother::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void broodAbilities(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(-24,1,24)).atY(110);
        var chunk=new ChunkPos(home);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=2;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        // Isolate the arena from generated terrain and neighboring GameTests.
        for(var pos:BlockPos.betweenClosed(home.offset(-5,-1,-5),home.offset(15,4,5))) {
            if(pos.getY()==home.getY()-1) level.setBlock(pos,Blocks.STONE.defaultBlockState(),3);
            else level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        }
        var boss=BossesModule.BROODMOTHER.get().create(level);
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        level.addFreshEntity(boss);
        try {
            var near=player(h,home.offset(4,0,0));
            var blocked=player(h,home.offset(0,0,4));
            var far=player(h,home.offset(14,0,0));
            level.setBlock(blocked.blockPosition(),Blocks.GLASS.defaultBlockState(),3);
            h.assertTrue(boss.webSnare(level,List.of(near,blocked,far))==1 && boss.activeWebs()==1,"Snare should web only the near player");
            h.assertTrue(level.getBlockState(near.blockPosition()).is(Blocks.COBWEB),"Web not placed");
            h.assertTrue(level.getBlockState(blocked.blockPosition()).is(Blocks.GLASS),"Snare overwrote a block");
            h.assertTrue(boss.clearWebs(level,false)==0,"Web cleared before it expired");
            h.assertTrue(boss.clearWebs(level,true)==1 && level.isEmptyBlock(near.blockPosition()) && boss.activeWebs()==0,"Web not removed");
            level.setBlock(blocked.blockPosition(),Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(boss.venomSpit(near) && near.hasEffect(MobEffects.POISON),"Venom missed in sight");
            h.assertTrue(!boss.venomSpit(player(h,home.offset(30,0,0))),"Venom reached beyond range");
            h.assertTrue(!boss.canBeAffected(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON,40)),"Broodmother should resist poison");
            boss.setHealth(boss.getMaxHealth()*0.45F);
            boss.aiStep();
            h.assertTrue(boss.phase()==1 && boss.liveAdds()==4,"Phase one should hatch 4 spiderlings");
            h.assertTrue(boss.hatch(level,10)==2 && boss.liveAdds()==Broodmother.MAX_ADDS,"Hatching not bounded");
            float before=boss.getHealth();
            for(int i=0;i<20;i++) boss.aiStep();
            h.assertTrue(boss.getHealth()>before,"Spiderlings did not heal her");
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.CaveSpider.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            before=boss.getHealth();
            for(int i=0;i<20;i++) boss.aiStep();
            h.assertTrue(boss.getHealth()==before,"Healed with no spiderlings alive");
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.CaveSpider.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            boss.discard();
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void titanFortress(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("volcanic_fortress"));
        h.assertTrue(site!=null,"Volcanic fortress not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x-16,origin.z);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var center=new BlockPos(chunk.getMiddleBlockX(),72,chunk.getMiddleBlockZ());
        var piece=new FortressPiece(center,0xf0e7L<<3);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Fortress did not survive save");
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(-11,10,-13)).is(Blocks.SHROOMLIGHT),"V3 titanFortress signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(13,27,-11)).is(Blocks.MAGMA_BLOCK),"V3 titanFortress signature geometry missing after save and placement");
        int lava=0;
        int r=FortressPiece.R;
        for(var p:BlockPos.betweenClosed(center.offset(-r,-FortressPiece.FOUNDATION,-r),center.offset(r,20,r))) {
            var state=level.getBlockState(p);
            h.assertTrue(!state.is(Blocks.FIRE),"Fire in the fortress at "+p);
            if(state.is(Blocks.LAVA)) {
                lava++;
                for(var d:new net.minecraft.core.Direction[]{net.minecraft.core.Direction.DOWN,net.minecraft.core.Direction.NORTH,
                        net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.EAST,net.minecraft.core.Direction.WEST})
                    h.assertTrue(level.getBlockState(p.relative(d)).isSolidRender(level,p.relative(d)),"Lava can spread from "+p+" "+d);
            }
        }
        h.assertTrue(lava==4,"Expected four sealed vents, found "+lava);
        for(int z=FortressPiece.WALL+2;z>=0;z--) h.assertTrue(level.isEmptyBlock(piece.at(0,1,z)),"Gate path blocked at "+z);
        h.assertTrue(level.getBlockEntity(piece.at(-12,1,8)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -12,1,8");
        h.assertTrue(level.getBlockEntity(piece.at(12,1,10)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 12,1,10");
        var outer=piece.at(-39,1,25);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(23,1,44);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-33,1,23);
        if(!level.getBlockState(interior).is(Blocks.SMITHING_TABLE)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.SMITHING_TABLE),"V6 interior signature missing after serialization");
        var facade=piece.at(53,4,-16);
        if(!level.getBlockState(facade).is(Blocks.IRON_BARS)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.IRON_BARS),"V8 facade signature missing after serialization");
        var landscape=piece.at(42,1,13);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.POLISHED_BLACKSTONE),"V9 landscape supply floor missing");
        var crown=piece.at(13,31,-11);
        if(!level.getBlockState(crown).is(Blocks.SHROOMLIGHT)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.SHROOMLIGHT),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/fortress_cache")),"Forge cache missing");
        for(var d:net.minecraft.core.Direction.values())
            h.assertTrue(level.getBlockState(cache.relative(d)).isSolidRender(level,cache.relative(d)),"Cache exposed on side "+d);
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof CinderTitan t && t.distanceToSqr(center.getCenter())<30*30).map(e->(CinderTitan)e).toList();
            h.assertTrue(found.size()==1 && piece.forge().equals(found.getFirst().home()),"Expected one titan at the forge");
            found.forEach(CinderTitan::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void titanAbilities(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(24,1,-24));
        level.getChunk(home);
        var boss=BossesModule.CINDER_TITAN.get().create(level);
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        level.addFreshEntity(boss);
        try {
            var stays=player(h,home.offset(6,0,0));
            var dodges=player(h,home.offset(-6,0,0));
            var far=player(h,home.offset(20,0,0));
            h.assertTrue(boss.markEruption(level,List.of(stays,dodges,far))==2,"Eruption should mark players within range only");
            dodges.moveTo(home.offset(-6,0,5).getBottomCenter());
            int hit=boss.detonate(level,List.of(stays,dodges,far));
            h.assertTrue(hit==1 && stays.getHealth()<stays.getMaxHealth() && stays.getRemainingFireTicks()>0,"Standing player not hit");
            h.assertTrue(dodges.getHealth()==dodges.getMaxHealth(),"Dodging player was hit");
            h.assertTrue(boss.marks().isEmpty(),"Marks not cleared");
            var close=player(h,home.offset(3,0,0));
            var wide=player(h,home.offset(10,0,0));
            h.assertTrue(boss.shockwave(level,List.of(close,wide))==1 && wide.getHealth()==wide.getMaxHealth(),"Shockwave radius wrong");
            boss.setHealth(boss.getMaxHealth()*0.45F);
            boss.aiStep();
            h.assertTrue(boss.phase()==1 && boss.liveAdds()==3,"Phase one should call 3 wisps");
            h.assertTrue(boss.callWisps(level,10)==1 && boss.liveAdds()==CinderTitan.MAX_ADDS,"Wisps not bounded");
            h.assertTrue(boss.money()[0]==35 && boss.money()[1]==70 && boss.fireImmune(),"Advanced tier money or fire immunity wrong");
        } finally {
            level.getEntitiesOfClass(com.rmodded.creatures.SkyHunter.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            boss.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void admiralShip(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("haunted_warship"));
        h.assertTrue(site!=null,"Haunted warship not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x,origin.z+16);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var center=new BlockPos(chunk.getMiddleBlockX(),88,chunk.getMiddleBlockZ());
        var piece=new GhostPiece(center,0x6a05L<<2);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid() && piece.center().equals(center),"Ghost ship did not survive save");
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(-15,4,-3)).is(Blocks.CYAN_STAINED_GLASS),"V3 admiralShip signature geometry missing after save and placement");
        h.assertTrue(level.getBlockState(piece.at(16,13,0)).is(Blocks.STRIPPED_DARK_OAK_LOG),"V3 admiralShip signature geometry missing after save and placement");
        for(int side:new int[]{-1,1}) {
            h.assertTrue(level.getBlockState(piece.at(0,GhostPiece.DECK-2,side*(GhostPiece.HALF_WIDTH+2))).isSolid(),"Missing boarding step");
            h.assertTrue(level.isEmptyBlock(piece.at(0,GhostPiece.DECK+1,side*GhostPiece.HALF_WIDTH)),"Rail gap blocked");
        }
        h.assertTrue(level.getBlockEntity(piece.at(-16,4,1)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -16,4,1");
        h.assertTrue(level.getBlockEntity(piece.at(14,4,1)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 14,4,1");
        var outer=piece.at(-30,4,2);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(-18,4,20);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-33,5,-3);
        if(!level.getBlockState(interior).is(Blocks.DECORATED_POT)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.DECORATED_POT),"V6 interior signature missing after serialization");
        var facade=piece.at(-35,13,0);
        if(!level.getBlockState(facade).is(Blocks.GRAY_STAINED_GLASS)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.GRAY_STAINED_GLASS),"V8 facade signature missing after serialization");
        var landscape=piece.at(35,4,2);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.DARK_OAK_PLANKS),"V9 landscape supply floor missing");
        var crown=piece.at(26,22,9);
        if(!level.getBlockState(crown).is(Blocks.DARK_OAK_FENCE)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.DARK_OAK_FENCE),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/ghost_ship_cache")),"Hold cache missing");
        for(var d:net.minecraft.core.Direction.values())
            h.assertTrue(level.getBlockState(cache.relative(d)).isSolidRender(level,cache.relative(d)),"Cache exposed on side "+d);
        h.assertTrue(level.getBlockState(piece.marker()).is(Blocks.MOSSY_COBBLESTONE),"Missing deck marker");
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof DrownedAdmiral a && a.distanceToSqr(center.getCenter())<35*35).map(e->(DrownedAdmiral)e).toList();
            h.assertTrue(found.size()==1 && piece.quarterdeck().equals(found.getFirst().home()),"Expected one admiral on the quarterdeck");
            found.forEach(DrownedAdmiral::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void admiralAbilities(GameTestHelper h) {
        var level=h.getLevel();
        var home=h.absolutePos(new BlockPos(-24,1,-24));
        level.getChunk(home);
        var boss=BossesModule.DROWNED_ADMIRAL.get().create(level);
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        level.addFreshEntity(boss);
        try {
            var kiter=player(h,home.offset(15,0,0));
            h.assertTrue(boss.hookable(kiter),"Distant player should be hookable");
            boss.readyAnchor(level,kiter);
            h.assertTrue(boss.throwAnchor(kiter) && kiter.distanceToSqr(boss)<5*5 && kiter.getHealth()<kiter.getMaxHealth(),"Anchor did not drag the kiter in");
            var close=player(h,home.offset(2,0,0));
            h.assertTrue(!boss.hookable(close),"Players inside 6 blocks should not be hooked");
            var hiding=player(h,home.offset(0,0,12));
            boss.readyAnchor(level,hiding);
            for(int y=0;y<=3;y++) for(int x=-1;x<=1;x++) level.setBlock(home.offset(x,y,5),Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(!boss.throwAnchor(hiding) && hiding.distanceToSqr(home.getCenter())>100,"Anchor reached through cover");
            for(int y=0;y<=3;y++) for(int x=-1;x<=1;x++) level.setBlock(home.offset(x,y,5),Blocks.AIR.defaultBlockState(),3);
            var near=player(h,home.offset(-8,0,0));
            var far=player(h,home.offset(-20,0,0));
            h.assertTrue(boss.cursedFog(level,List.of(near,far))==1 && near.hasEffect(MobEffects.DARKNESS) && !far.hasEffect(MobEffects.DARKNESS),"Fog radius wrong");
            boss.setHealth(boss.getMaxHealth()*0.45F);
            boss.aiStep();
            h.assertTrue(boss.phase()==1 && boss.liveAdds()==3,"Phase one should call 3 drowned");
            h.assertTrue(boss.callCrew(level,10)==2 && boss.liveAdds()==DrownedAdmiral.MAX_ADDS,"Crew not bounded");
            boss.setAirSupply(0);
            boss.aiStep();
            h.assertTrue(boss.getAirSupply()==boss.getMaxAirSupply() && boss.money()[0]==35,"Admiral should never drown and pay advanced tier");
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Drowned.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            boss.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void bossSpawnEggs(GameTestHelper h) {
        var level=h.getLevel();
        h.assertTrue(BossesModule.SPAWN_EGGS.size()==9,"Every boss needs a spawn egg");
        var seen=new java.util.HashSet<net.minecraft.world.entity.EntityType<?>>();
        int n=0;
        for(var egg:BossesModule.SPAWN_EGGS) {
            var stack=new net.minecraft.world.item.ItemStack(egg.get());
            var type=egg.get().getType(stack);
            h.assertTrue(seen.add(type),"Two eggs share "+type);
            var at=h.absolutePos(new BlockPos(30+n*6,1,30));
            n++;
            level.getChunk(at);
            var mob=type.spawn(level,stack,null,at,net.minecraft.world.entity.MobSpawnType.SPAWN_EGG,true,false);
            h.assertTrue(mob instanceof LegendBoss,"Egg did not spawn a boss: "+type);
            var boss=(LegendBoss)mob;
            h.assertTrue(boss.home()!=null && boss.home().closerThan(at,2),"Egg boss not bound to its spawn spot");
            h.assertTrue(!boss.removeWhenFarAway(100000),"Egg boss may despawn");
            boss.discard();
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void commanderBunker(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("military_bunker"));
        h.assertTrue(site!=null,"Military bunker not registered");
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x,origin.z-16);
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(20, () -> {
        try {
        var center=new BlockPos(chunk.getMiddleBlockX(),72,chunk.getMiddleBlockZ());
        var piece=new BunkerPiece(center,0xb0c4L<<3);
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
        var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
        h.assertTrue(saved!=null && saved.isValid(),"Bunker did not survive save");
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(piece.at(4,18,-9)).is(Blocks.IRON_BARS),"V3 commanderBunker signature geometry missing after save and placement");
        for(int z=BunkerPiece.WALL;z>=-1;z--) h.assertTrue(level.isEmptyBlock(piece.at(0,1,z)),"Gate path blocked at "+z);
        int cover=0;
        for(var p:BlockPos.betweenClosed(center.offset(-12,1,-12),center.offset(12,2,12))) if(level.getBlockState(p).is(Blocks.BROWN_WOOL)) cover++;
        h.assertTrue(cover>=24,"Yard lacks sandbag cover: "+cover);
        h.assertTrue(level.getBlockEntity(piece.at(-10,1,-5)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at -10,1,-5");
        h.assertTrue(level.getBlockEntity(piece.at(11,1,10)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity supply && supply.getLootTable()!=null,"V3 exploration loot missing at 11,1,10");
        var outer=piece.at(-38,1,23);
        if(!(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(outer);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(outer) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v4Supply && v4Supply.getLootTable()!=null,"V4 outer district supply missing");
        var scenic=piece.at(17,1,24);
        if(!(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(scenic);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(scenic) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v5Supply && v5Supply.getLootTable()!=null,"V5 scenic supply missing");
        h.assertTrue(level.isEmptyBlock(scenic.above()),"V5 scenic supply lid obstructed");
        var interior=piece.at(-31,-11,-3);
        if(!level.getBlockState(interior).is(Blocks.GRAY_CONCRETE)) {
            var pos=new ChunkPos(interior);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(interior).is(Blocks.GRAY_CONCRETE),"V6 interior signature missing after serialization");
        var facade=piece.at(-46,3,25);
        if(!level.getBlockState(facade).is(Blocks.TINTED_GLASS)) {
            var pos=new ChunkPos(facade);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(facade).is(Blocks.TINTED_GLASS),"V8 facade signature missing after serialization");
        var landscape=piece.at(-28,1,51);
        if(!(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity)) {
            var pos=new ChunkPos(landscape);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockEntity(landscape) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity v9Supply && v9Supply.getLootTable()!=null,"V9 landscape supply missing");
        h.assertTrue(level.isEmptyBlock(landscape.above()),"V9 landscape supply lid obstructed");
        h.assertTrue(level.getBlockState(landscape.below()).is(Blocks.GRAY_CONCRETE),"V9 landscape supply floor missing");
        var crown=piece.at(-10,9,-5);
        if(!level.getBlockState(crown).is(Blocks.SMOOTH_STONE_SLAB)) {
            var pos=new ChunkPos(crown);
            level.getChunk(pos.x,pos.z);
            saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,
                new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ()),pos);
        }
        h.assertTrue(level.getBlockState(crown).is(Blocks.SMOOTH_STONE_SLAB),"V10 core silhouette signature missing after serialization");
        var cache=piece.cache();
        h.assertTrue(level.getBlockEntity(cache) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c
            && c.getLootTable()!=null && c.getLootTable().location().equals(RModded.id("chests/bunker_cache")),"Strongroom cache missing");
        for(var d:net.minecraft.core.Direction.values())
            h.assertTrue(level.getBlockState(cache.relative(d)).isSolidRender(level,cache.relative(d)),"Cache exposed on side "+d);
        if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
            var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                .filter(e->e instanceof IronCommander k && k.distanceToSqr(center.getCenter())<30*30).map(e->(IronCommander)e).toList();
            h.assertTrue(found.size()==1 && piece.post().equals(found.getFirst().home()),"Expected one commander at his post");
            found.forEach(IronCommander::discard);
        }
        } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
        }
        h.succeed();
        });
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=200)
    public static void commanderAbilities(GameTestHelper h) {
        var level=h.getLevel();
        // High above the test's own (ticking) chunk, like coverAndSmoke: clear air and visible entities.
        var home=h.absolutePos(BlockPos.ZERO).atY(150);
        var boss=BossesModule.IRON_COMMANDER.get().create(level);
        boss.moveTo(home.getBottomCenter());
        boss.bind(home);
        level.addFreshEntity(boss);
        try {
            // Gun raycasts only see entities in the world, so use real mobs as targets.
            java.util.function.Function<BlockPos,net.minecraft.world.entity.animal.IronGolem> dummy=at->{
                var g=EntityType.IRON_GOLEM.create(level); g.moveTo(at.getBottomCenter()); g.setNoAi(true); level.addFreshEntity(g); return g; };
            var open=dummy.apply(home.offset(10,0,0));
            boss.shoot(level,open);
            h.assertTrue(open.getHealth()<open.getMaxHealth(),"Open shot missed");
            var covered=dummy.apply(home.offset(0,0,10));
            for(int y=0;y<=3;y++) for(int x=-1;x<=1;x++) level.setBlock(home.offset(x,y,5),Blocks.STONE.defaultBlockState(),3);
            boss.shoot(level,covered);
            h.assertTrue(covered.getHealth()==covered.getMaxHealth(),"Shot went through cover");
            open.discard(); covered.discard();
            for(int y=0;y<=3;y++) for(int x=-1;x<=1;x++) level.setBlock(home.offset(x,y,5),Blocks.AIR.defaultBlockState(),3);
            var target=player(h,home.offset(-10,0,0));
            boss.callArtillery(level,target);
            var mark=boss.strike();
            h.assertTrue(mark!=null && mark.distanceTo(target.position())<=2,"Flare not beside the target");
            var onMark=player(h,BlockPos.containing(mark));
            onMark.moveTo(mark);
            var clear=player(h,home.offset(-10,0,9));
            int hit=boss.shell(level,List.of(onMark,clear));
            h.assertTrue(hit==1 && onMark.getHealth()<onMark.getMaxHealth() && clear.getHealth()==clear.getMaxHealth(),"Artillery radius wrong");
            h.assertTrue(boss.strike()==null && boss.shell(level,List.of(onMark))==0,"Shell landed twice");
            boss.setHealth(boss.getMaxHealth()*0.45F);
            boss.aiStep();
            h.assertTrue(boss.phase()==1 && boss.liveAdds()==3,"Phase one should bring 3 conscripts");
            h.assertTrue(boss.reinforce(level,10)==2 && boss.liveAdds()==IronCommander.MAX_ADDS,"Reinforcements not bounded");
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.Pillager.class,boss.getBoundingBox().inflate(16)).forEach(e->e.discard());
            boss.discard();
        }
        h.succeed();
    }
}
