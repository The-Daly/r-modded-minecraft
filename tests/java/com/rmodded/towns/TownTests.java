package com.rmodded.towns;

import com.rmodded.RModded;
import java.util.List;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class TownTests {
    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void townPlans(GameTestHelper h) {
        var level=h.getLevel();
        var town=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("town"));
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        for(int plan:new int[]{0,24}) for(var style:District.Style.values()) {
            int i=style.ordinal();
            var chunk=new ChunkPos(origin.x+4*i,origin.z-9-plan/6);
            var center=new BlockPos(chunk.getMiddleBlockX(),75,chunk.getMiddleBlockZ());
            var start=new StructureStart(town,chunk,0,new PiecesContainer(List.of(new District(center,style,i+4+plan,new int[4],30,4))));
            var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
            h.assertTrue(saved!=null && saved.isValid(),"Could not load "+style);
            for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
                var pos=new ChunkPos(chunk.x+x,chunk.z+z);
                var box=new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ());
                saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,pos);
            }
            var vendors=level.getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class,
                new net.minecraft.world.phys.AABB(center).inflate(17,3,17),v->v.isNoAi() && v.hasCustomName());
            h.assertTrue(vendors.size()==2,"Expected two market stalls "+style+" got "+vendors.size());
            int caches=0;
            for(int x=-17;x<=17;x++) for(int z=-17;z<=17;z++) {
                var p=center.offset(x,1,z);
                if(level.getBlockState(p).is(Blocks.CHEST)) {
                    caches++;
                    h.assertTrue(level.isEmptyBlock(p.above()),"Blocked chest "+style);
                    var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(p);
                    h.assertTrue(chest.getLootTable()!=null && chest.getLootTable().location().equals(
                        RModded.id("chests/"+style.name().toLowerCase(java.util.Locale.ROOT))),"Wrong loot "+style);
                }
            }
            h.assertTrue(caches==(i<2?1:2),"Wrong cache count "+style);
            var landmark=List.of(plan==0?Blocks.RED_WOOL:Blocks.YELLOW_WOOL,Blocks.CAMPFIRE,Blocks.ANVIL,Blocks.ENCHANTING_TABLE).get(i);
            h.assertTrue(level.getBlockState(center.above(i==0?4:1)).is(landmark),"Missing landmark "+style);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void organicPlans(GameTestHelper h) {
        var fingerprints=new java.util.HashSet<TownPlan.Plan>();
        for(int n=0;n<64;n++) for(int radius:new int[]{30,48}) {
            var plan=TownPlan.create(n*391,-n*257,n,radius);
            h.assertTrue(plan.equals(TownPlan.create(n*391,-n*257,n,radius)),"Non-deterministic layout");
            h.assertTrue(plan.lots().size()>=4,"Too few residences");
            fingerprints.add(plan);
            for(var a:plan.lots()) {
                h.assertTrue(Math.abs(a.x())+a.width()+1<radius && Math.abs(a.z())+4<radius,"Lot outside district");
                for(var b:plan.lots()) if(a!=b)
                    h.assertTrue(Math.abs(a.x()-b.x())>a.width()+b.width()+2 ||
                        Math.abs(a.z()-b.z())>8,"Overlapping roof footprints");
            }
        }
        h.assertTrue(fingerprints.size()>100,"Layouts are repetitive");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void civilianWardrobe(GameTestHelper h) {
        var professions=List.of(net.minecraft.world.entity.npc.VillagerProfession.FARMER,
            net.minecraft.world.entity.npc.VillagerProfession.ARMORER,
            net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN,
            net.minecraft.world.entity.npc.VillagerProfession.CLERIC,
            net.minecraft.world.entity.npc.VillagerProfession.NITWIT,
            net.minecraft.world.entity.npc.VillagerProfession.NONE);
        var kits=new java.util.HashSet<Integer>();
        for(int i=0;i<professions.size();i++) for(int n=0;n<90;n++) {
            var id=new java.util.UUID(0,n);
            int kit=CivilianWardrobe.kit(professions.get(i),id);
            h.assertTrue(kit/3==i && kit==CivilianWardrobe.kit(professions.get(i),id),"Unstable civilian kit");
            kits.add(kit);
        }
        h.assertTrue(kits.size()==18,"Missing wardrobe variations");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void clearedQuarter(GameTestHelper h) {
        var level=h.getLevel();
        var center=h.absolutePos(BlockPos.ZERO).offset(160,50,160);
        var district=new District(center,District.Style.TIMBER,0,new int[4],48);
        var tree=center.offset(40,0,40);
        for(int i=1;i<=32;i++) level.setBlock(tree.above(i),Blocks.SPRUCE_LOG.defaultBlockState(),2);
        level.setBlock(tree.above(33),Blocks.SPRUCE_LEAVES.defaultBlockState(),2);
        var chunk=new ChunkPos(tree);
        var box=new BoundingBox(chunk.getMinBlockX(),-64,chunk.getMinBlockZ(),chunk.getMaxBlockX(),319,chunk.getMaxBlockZ());
        district.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,chunk,BlockPos.ZERO);
        h.assertTrue(level.getBlockState(tree.above(32)).isAir(),"Tall forest trunk not cleared");
        h.assertTrue(level.getBlockState(tree.above(33)).isAir(),"Tall canopy not cleared");
        h.assertTrue(district.getBoundingBox().getXSpan()==97,"Large town width");
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void townRarity(GameTestHelper h) {
        var level=h.getLevel();
        int[] counts=new int[4];
        for(int i=0;i<100;i++) counts[District.choose(i).ordinal()]++;
        h.assertTrue(java.util.Arrays.equals(counts,new int[]{45,35,15,5}),"Wrong town distribution");
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        var random=net.minecraft.util.RandomSource.create(19421);
        for(var style:District.Style.values()) {
            var key=ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/"+style.name().toLowerCase(java.util.Locale.ROOT)));
            var table=level.getServer().reloadableRegistries().getLootTable(key);
            int wins=0;
            for(int i=0;i<2000;i++) {
                var items=table.getRandomItems(params,random);
                h.assertTrue(!items.isEmpty(),"Empty supplies");
                if(items.stream().anyMatch(s->s.is(Items.DIAMOND)||s.is(Items.GOLDEN_APPLE)||s.is(Items.SADDLE))) wins++;
            }
            System.out.println(style+" bonuses per 2000 = "+wins);
            h.assertTrue(Math.abs(wins-new int[]{160,240,700,1100}[style.ordinal()])<85,"Wrong odds "+style);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void structureBiomeCoverage(GameTestHelper h) {
        var registry=h.getLevel().registryAccess();
        var biomes=registry.registryOrThrow(Registries.BIOME);
        boolean bop=biomes.keySet().stream().anyMatch(id->id.getNamespace().equals("biomesoplenty"));
        for(String id:List.of("town","outpost","volcano")) {
            var structure=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id(id));
            h.assertTrue(structure!=null,"Missing structure "+id);
            var eligible=structure.biomes().stream().flatMap(holder->holder.unwrapKey().stream())
                .map(key->key.location()).toList();
            h.assertTrue(eligible.stream().anyMatch(key->key.getNamespace().equals("minecraft")),"Lost vanilla habitat "+id);
            long modded=eligible.stream().filter(key->key.getNamespace().equals("biomesoplenty")).count();
            System.out.println("Biome coverage "+id+": "+eligible.size()+" total, "+modded+" Biomes O Plenty");
            if(bop) h.assertTrue(modded>0,"No Biomes O Plenty habitat for "+id);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void townOverworldSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var town=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("town"));
        var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("towns"));
        var spread=(RandomSpreadStructurePlacement)set.placement();
        var biomes=MultiNoiseBiomeSource.createFromPreset(registry.registryOrThrow(
                Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator=new NoiseBasedChunkGenerator(biomes,settings);
        for(long seed:new long[]{170126L,824913L,419207L}) {
        boolean found=false;
        var random=RandomState.create(settings.value(),registry.lookupOrThrow(Registries.NOISE),seed);
        for(int x=-6;x<=6 && !found;x++) for(int z=-6;z<=6 && !found;z++) {
            var chunk=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
            var start=town.generate(registry,generator,biomes,random,level.getStructureManager(),
                    seed,chunk,0,level,town.biomes()::contains);
            if(start.isValid()) {
                System.out.println("Town natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                found=true;
            }
        }
        h.assertTrue(found,"No valid Overworld town candidate for seed "+seed);
        }
        h.succeed();
    }
}
