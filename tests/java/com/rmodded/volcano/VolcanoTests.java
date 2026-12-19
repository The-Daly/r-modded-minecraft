package com.rmodded.volcano;

import com.rmodded.RModded;
import java.util.List;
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
public class VolcanoTests {
    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void coneRoundTrip(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var volcano=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("volcano"));
        h.assertTrue(volcano instanceof Volcano,"Structure not registered");
        h.assertTrue(registry.registryOrThrow(Registries.STRUCTURE_SET).containsKey(RModded.id("volcanoes")),"No placement");
        for(String recipe:List.of("cinderite_smelting","cinderite_blasting","cinderite_pickaxe"))
            h.assertTrue(level.getRecipeManager().byKey(RModded.id(recipe)).isPresent(),recipe);
        // Use a fixed site away from the other tests. The test server uses a flat world.
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x+10,origin.z+10);
        var center=new BlockPos(chunk.getMiddleBlockX(),80,chunk.getMiddleBlockZ());
        var start=new StructureStart(volcano,chunk,0,new PiecesContainer(List.of(new Cone(center,110,7,10))));
        var context=StructurePieceSerializationContext.fromLevel(level);
        var restored=StructureStart.loadStaticStart(context,start.createTag(context,chunk),level.getSeed());
        h.assertTrue(restored!=null && restored.isValid(),"Structure did not reload");
        for(int x=-3;x<=3;x++) for(int z=-3;z<=3;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            var box=new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ());
            restored.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,pos);
        }
        h.assertTrue(level.getBlockState(center).is(Blocks.LAVA),"Missing lake");
        h.assertTrue(level.getBlockState(center.above(110)).isAir(),"Blocked crater");
        h.assertTrue(level.getBlockState(center.offset(14,112,0)).is(Blocks.CAMPFIRE),"No smoke");
        for(int dir:new int[]{-1,1}) for(int r=36;r<=53;r++) {
            var p=center.offset(dir*r,(r-36)*(dir<0?7:10)/17,0);
            h.assertTrue(level.getBlockState(p).is(Blocks.POLISHED_BLACKSTONE) && level.isEmptyBlock(p.above(2)),"Blocked tunnel");
        }
        h.assertTrue(level.getBlockState(center.offset(-14,117,-14)).is(Blocks.SHROOMLIGHT),"Missing citadel tower");
        h.assertTrue(level.getBlockState(center.offset(-9,111,-2)).isAir(),"Blocked summit entrance");
        // Every column above the basal pool must be free of liquid sources, not just the crater center.
        for(int x=-50;x<=50;x++) for(int z=-50;z<=50;z++) for(int y=1;y<=110;y++)
            h.assertTrue(!level.getBlockState(center.offset(x,y,z)).is(Blocks.LAVA),"Lava escaped above the basin");
        int ore=0;
        for(int x=-44;x<=44;x++) for(int z=-44;z<=44;z++) for(int y=-2;y<=15;y++)
            if(level.getBlockState(center.offset(x,y,z)).is(VolcanoModule.ORE.get())) ore++;
        h.assertTrue(ore>0,"No Cinderite");
        System.out.println("Volcano test: "+ore+" Cinderite ore blocks across 49 chunks");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void overworldSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var volcano=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("volcano"));
        var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("volcanoes"));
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
            var start=volcano.generate(registry,generator,biomes,random,level.getStructureManager(),
                    seed,chunk,0,level,volcano.biomes()::contains);
            if(start.isValid()) {
                System.out.println("Volcano natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                found=true;
            }
        }
        h.assertTrue(found,"No valid Overworld volcano candidate for seed "+seed);
        }
        h.succeed();
    }
}
