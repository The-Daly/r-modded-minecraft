package com.rmodded.guide;

import com.rmodded.RModded;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class LabTests {
    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void laboratorySite(GameTestHelper h) {
        var level=h.getLevel();
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var chunk=new ChunkPos(origin.x+10,origin.z-10);
        // Block loading alone does not guarantee server entity sections are active.
        // Keep these remote test chunks loaded and release only our own tickets.
        var forced=new java.util.ArrayList<ChunkPos>();
        for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
            var pos=new ChunkPos(chunk.x+x,chunk.z+z);
            if(level.setChunkForced(pos.x,pos.z,true)) forced.add(pos);
            level.getChunk(pos.x,pos.z);
        }
        h.runAfterDelay(40,()->{
          try {
            checkLaboratorySite(h,chunk);
          } finally {
            for(var pos:forced) level.setChunkForced(pos.x,pos.z,false);
          }
        });
    }

    private static void checkLaboratorySite(GameTestHelper h,ChunkPos chunk) {
        var level=h.getLevel();
        var rule=level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean previous=rule.get();
        rule.set(true,level.getServer());
        try {
            var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("laboratory"));
            h.assertTrue(site!=null,"Laboratory not registered");
            // Match the production site's surface placement rather than burying the
            // greenhouse at fixed Y=70 in a tall terrain-stack test world.
            int surface=70;
            for(int x=-LabSite.R;x<=LabSite.R;x++) for(int z=-LabSite.R;z<=LabSite.R;z++)
                surface=Math.max(surface,level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,chunk.getMiddleBlockX()+x,chunk.getMiddleBlockZ()+z));
            var center=new BlockPos(chunk.getMiddleBlockX(),surface,chunk.getMiddleBlockZ());
            var piece=new LabSite(center,0x1ab0L<<2);
            var ctx=StructurePieceSerializationContext.fromLevel(level);
            var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
            var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
            h.assertTrue(saved!=null && saved.isValid(),"Laboratory did not survive save");
            for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) level.getChunk(chunk.x+x,chunk.z+z);
            for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
                var pos=new ChunkPos(chunk.x+x,chunk.z+z);
                var box=new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ());
                saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,pos);
            }
            int crops=0, chests=0;
            var varieties=new HashSet<String>();
            int r=LabSite.R;
            for(var p:BlockPos.betweenClosed(center.offset(-r,0,-r),center.offset(r,6,r))) {
                var state=level.getBlockState(p);
                if(state.getBlock() instanceof CropBlock crop && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("rmodded")) {
                    crops++;
                    varieties.add(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
                    h.assertTrue(crop.isMaxAge(state),"Greenhouse crop not ripe");
                    h.assertTrue(level.getBlockState(p.below()).is(Blocks.FARMLAND),"Crop not on farmland");
                    h.assertTrue(state.canSurvive(level,p),"Crop cannot survive");
                }
                if(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                    && chest.getLootTable()!=null && chest.getLootTable().location().equals(RModded.id("chests/remmy_lab"))) {
                    chests++;
                    h.assertTrue(level.isEmptyBlock(p.above()),"Blocked chest lid");
                }
            }
            h.assertTrue(crops==LabSite.BEDS*6,"Expected "+LabSite.BEDS*6+" crops, found "+crops);
            h.assertTrue(varieties.size()>=3,"Greenhouse lacks variety: "+varieties);
            h.assertTrue(chests==2,"Expected two research chests, found "+chests);
            boolean water=false;
            for(var p:BlockPos.betweenClosed(center.offset(-r,0,-r),center.offset(r,0,r))) water|=level.getFluidState(p).isSource();
            h.assertTrue(water,"Beds are not watered");
            if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
                var area=new net.minecraft.world.phys.AABB(center).inflate(r+2);
                var found=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                    .filter(e->e.getTags().contains("rmodded:lab_anomaly") && area.contains(e.position())).toList();
                h.assertTrue(found.size()==LabSite.ANOMALIES,"Wrong anomaly count "+found.size());
                h.assertTrue(found.stream().allMatch(e->e instanceof net.minecraft.world.entity.Mob m && m.isPersistenceRequired()),"Anomaly may despawn");
                found.forEach(net.minecraft.world.entity.Entity::discard);
            }
        } finally {
            rule.set(previous,level.getServer());
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void laboratoryJournals(GameTestHelper h) {
        var level=h.getLevel();
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO).create(LootContextParamSets.CHEST);
        var table=level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,RModded.id("chests/remmy_lab")));
        var titles=new HashSet<String>();
        int rolls=400, books=0;
        var random=net.minecraft.util.RandomSource.create(17L);
        for(int i=0;i<rolls;i++) for(var stack:table.getRandomItems(params,random)) {
            if(!stack.is(Items.WRITTEN_BOOK)) continue;
            books++;
            var content=stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
            h.assertTrue(content!=null && content.pages().size()==2,"Journal must have two pages");
            titles.add(content.title().raw());
        }
        h.assertTrue(titles.equals(java.util.Set.of("Greenhouse Log 14","Bed Four","Containment Notice")),"Wrong journals "+titles);
        double rate=books/(double)rolls;
        h.assertTrue(rate>0.6 && rate<0.8,"Journal chance off: "+rate);
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void laboratoryOverworldSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var lab=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("laboratory"));
        var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("laboratories"));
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
                var start=lab.generate(registry,generator,biomes,random,level.getStructureManager(),seed,chunk,0,level,lab.biomes()::contains);
                if(start.isValid()) {
                    System.out.println("Laboratory natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                    found=true;
                }
            }
            h.assertTrue(found,"No valid laboratory candidate for seed "+seed);
        }
        h.succeed();
    }
}
