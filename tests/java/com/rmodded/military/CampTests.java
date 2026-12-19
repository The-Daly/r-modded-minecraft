package com.rmodded.military;

import com.rmodded.RModded;
import java.util.List;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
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
public class CampTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void uniforms(GameTestHelper h) {
        for(var mood:Marine.Mood.values()) for(int kit=0;kit<4;kit++) {
            var m=MilitaryModule.MARINE.get().create(h.getLevel());
            m.deploy(java.util.UUID.randomUUID(),mood,null,0,kit);
            m.guard(BlockPos.ZERO);
            var copy=MilitaryModule.MARINE.get().create(h.getLevel());
            copy.load(m.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            var weapon=copy.getMainHandItem();
            h.assertTrue(copy.kit()==kit && copy.stationed() && copy.isPersistenceRequired(),"Lost uniform or post");
            h.assertTrue(weapon.is(Marine.loadout(mood,kit)),"Wrong weapon "+mood);
            h.assertTrue(copy.role()==MarineRole.legacyKit(kit),"Lost legacy role");
            for(var slot:net.minecraft.world.entity.EquipmentSlot.values()) {
                var stack=copy.getItemBySlot(slot);
                h.assertTrue(stack.isEmpty() || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("rmodded"),"Vanilla gear");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void encounterExpiration(GameTestHelper h) {
        var storage=new EncounterStorage();
        var roaming=java.util.UUID.randomUUID();
        var permanent=java.util.UUID.randomUUID();
        var legacy=java.util.UUID.randomUUID();
        var officer=java.util.UUID.randomUUID();
        var registries=h.getLevel().registryAccess();
        h.assertTrue(storage.register(roaming,officer,12,false,6000),"Roaming registration failed");
        h.assertTrue(storage.register(permanent,officer,12,true,6000),"Permanent registration failed");
        h.assertTrue(storage.register(legacy,officer,12),"Legacy registration failed");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(storage.pruneExpired(5999)==0,"Premature expiration");
        h.assertTrue(storage.pruneExpired(6000)==1,"Deadline expiration failed");
        h.assertTrue(storage.reserve(roaming,1)==0,"Expired encounter still active");
        h.assertTrue(storage.pruneExpired(12000)==0,"Protected records removed");
        h.assertTrue(storage.reserve(permanent,1)==1 && storage.reserve(legacy,1)==1,"Protected budget lost");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(storage.reserve(roaming,1)==0,"Expired record restored");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void encounterStorage(GameTestHelper h) {
        var storage=new EncounterStorage();
        var id=java.util.UUID.randomUUID();
        var officer=java.util.UUID.randomUUID();
        var other=java.util.UUID.randomUUID();
        var registries=h.getLevel().registryAccess();
        h.assertTrue(storage.register(id,officer,20),"Registration failed");
        h.assertTrue(!storage.register(id,other,40),"Duplicate registration accepted");
        h.assertTrue(storage.reserve(id,6)==6 && storage.reserve(other,1)==0,"Invalid reservation");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(!storage.officerDefeated(id,other),"Wrong officer accepted");
        h.assertTrue(storage.reserve(id,40)==14,"Budget reset after serialization");
        h.assertTrue(storage.officerDefeated(id,officer),"Officer not recognized");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(!storage.register(id,officer,20) && storage.reserve(id,1)==0,"Completed encounter reopened");
        h.assertTrue(!storage.removeRoaming(id,other),"Wrong officer removed encounter");
        h.assertTrue(storage.removeRoaming(id,officer),"Matching roaming cleanup failed");
        h.assertTrue(!storage.removeRoaming(id,officer) && storage.reserve(id,1)==0,"Removed encounter still active");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(!storage.removeRoaming(id,officer),"Removed encounter restored");
        h.assertTrue(storage.register(id,officer,12,true),"Permanent registration failed");
        h.assertTrue(!storage.removeRoaming(id,officer),"Permanent encounter removed");
        h.assertTrue(storage.officerDefeated(id,officer),"Permanent completion failed");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(!storage.removeRoaming(id,officer),"Permanent retention lost after reload");
        h.assertTrue(!storage.register(id,officer,12,true) && storage.reserve(id,1)==0,"Permanent completion lost");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void encounterRecord(GameTestHelper h) {
        var id=java.util.UUID.randomUUID();
        var officer=java.util.UUID.randomUUID();
        var record=new EncounterRecord(id,officer,new EncounterBudget(20));
        record.budget().reserve(5);
        record=EncounterRecord.load(record.save());
        h.assertTrue(record.id().equals(id) && record.officer().equals(officer),"Encounter identity lost");
        h.assertTrue(record.budget().remaining()==15,"Budget lost");
        h.assertTrue(!record.officerDefeated(id) && !record.budget().completed(),"Unrelated entity completed encounter");
        h.assertTrue(record.officerDefeated(officer),"Officer not recognized");
        record=EncounterRecord.load(record.save());
        h.assertTrue(record.budget().completed() && record.budget().reserve(1)==0,"Completed record reopened");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void waveAuthorization(GameTestHelper h) {
        var storage=new EncounterStorage();
        var id=java.util.UUID.randomUUID();
        var officer=java.util.UUID.randomUUID();
        var other=java.util.UUID.randomUUID();
        var registries=h.getLevel().registryAccess();
        h.assertTrue(storage.register(id,officer,8,false,6000),"Registration failed");
        h.assertTrue(storage.reserveWave(id,other,4,4,100,200)==0,"Wrong officer authorized");
        h.assertTrue(storage.reserveWave(other,officer,4,4,100,200)==0,"Unknown encounter authorized");
        h.assertTrue(storage.reserveWave(id,officer,4,4,100,200)==4,"Valid wave rejected");
        storage=EncounterStorage.load(storage.save(new net.minecraft.nbt.CompoundTag(),registries),registries);
        h.assertTrue(storage.reserveWave(id,officer,4,4,299,200)==0,"Saved cooldown bypassed");
        h.assertTrue(storage.reserveWave(id,officer,4,4,6000,200)==0,"Expired encounter authorized");
        h.assertTrue(storage.officerDefeated(id,officer),"Completion failed");
        h.assertTrue(storage.reserveWave(id,officer,4,4,300,200)==0,"Completed encounter authorized");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void waveCooldown(GameTestHelper h) {
        var budget=new EncounterBudget(12);
        h.assertTrue(budget.reserveWave(4,0,100,200)==0,"Full population allowed wave");
        h.assertTrue(budget.reserveWave(4,2,100,200)==2,"Population bound ignored");
        h.assertTrue(budget.reserveWave(4,4,299,200)==0,"Cooldown bypassed");
        budget=EncounterBudget.load(budget.save());
        h.assertTrue(budget.reserveWave(4,4,299,200)==0,"Cooldown lost after serialization");
        h.assertTrue(budget.reserveWave(4,4,300,200)==4,"Wave blocked at deadline");
        h.assertTrue(budget.remaining()==6,"Incorrect remaining budget");
        budget.complete();
        h.assertTrue(budget.reserveWave(4,4,500,200)==0,"Completed encounter allowed wave");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void encounterBudget(GameTestHelper h) {
        var budget=new EncounterBudget(20);
        h.assertTrue(budget.reserve(6)==6 && budget.remaining()==14,"Incorrect reservation");
        h.assertTrue(budget.reserve(-1)==0 && budget.remaining()==14,"Negative reservation changed budget");
        budget=EncounterBudget.load(budget.save());
        h.assertTrue(budget.remaining()==14 && !budget.completed(),"Budget failed round trip");
        h.assertTrue(budget.reserve(30)==14 && budget.reserve(1)==0,"Budget exceeded");
        var completed=new EncounterBudget(20);
        completed.complete();
        completed=EncounterBudget.load(completed.save());
        h.assertTrue(completed.completed() && completed.remaining()==0 && completed.reserve(1)==0,"Completion failed round trip");
        h.assertTrue(new EncounterBudget(-5).remaining()==0 && new EncounterBudget(100).remaining()==40,"Invalid bounds");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void patrolPlacement(GameTestHelper h) {
        var origin=new net.minecraft.core.BlockPos(0,64,0);
        for(var axis:net.minecraft.core.Direction.Plane.HORIZONTAL) {
            for(int count=4;count<=16;count++) {
                var positions=new java.util.HashSet<net.minecraft.core.BlockPos>();
                for(int i=0;i<count;i++) {
                    var pos=Patrols.placementColumn(origin,axis,i,true);
                    h.assertTrue(positions.add(pos),"Duplicate spawn column");
                    h.assertTrue(pos.getY()==origin.getY() && pos.distSqr(origin)<=104,"Expanded placement outside expected bounds");
                }
            }
            for(int i=0;i<4;i++)
                h.assertTrue(Patrols.placementColumn(origin,axis,i,false).equals(origin.relative(axis,2*i)),"Legacy placement changed");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void patrolCompositions(GameTestHelper h) {
        var random=net.minecraft.util.RandomSource.create(824913L);
        for(var variant:PatrolVariant.values()) {
            for(int i=0;i<100;i++) {
                var roles=PatrolComposition.create(variant,random);
                h.assertTrue(roles.size()>=variant.minimum && roles.size()<=variant.maximum,"Roster outside bounds");
                h.assertTrue(roles.stream().filter(role->role==MarineRole.OFFICER).count()==(variant.officer?1:0),"Incorrect officer count");
                h.assertTrue(roles.contains(MarineRole.RIFLEMAN) && roles.contains(MarineRole.SCOUT),"Missing core roles");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void patrolVariants(GameTestHelper h) {
        int standard=0,heavy=0,command=0;
        for(int roll=0;roll<100;roll++) {
            var variant=PatrolVariant.choose(roll);
            h.assertTrue(variant.minimum<=variant.maximum,"Invalid population bounds");
            h.assertTrue(variant.officer==(variant==PatrolVariant.COMMAND),"Unexpected officer");
            switch(variant) {
                case STANDARD -> standard++;
                case HEAVY -> heavy++;
                case COMMAND -> command++;
            }
        }
        h.assertTrue(standard==65 && heavy==25 && command==10,"Unexpected patrol distribution");
        for(int percent=0;percent<=100;percent++) {
            int officers=0;
            for(int roll=0;roll<100;roll++)
                if(PatrolVariant.choose(roll,percent).officer) officers++;
            h.assertTrue(officers==percent,"Incorrect configured officer probability");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void classDeployment(GameTestHelper h) {
        for(var role:MarineRole.values()) {
            var marine=MilitaryModule.MARINE.get().create(h.getLevel());
            marine.deployClass(java.util.UUID.randomUUID(),Marine.AMERICAN,Marine.Mood.HOSTILE,null,0,role,3);
            h.assertTrue(marine.role()==role,"Wrong deployed role");
            h.assertTrue(marine.getMainHandItem().is(FactionEquipment.primary(Marine.AMERICAN,role,Marine.Mood.HOSTILE,3)),"Wrong deployed equipment");
            var copy=MilitaryModule.MARINE.get().create(h.getLevel());
            copy.load(marine.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(copy.role()==role && copy.faction().equals(Marine.AMERICAN),"Lost deployed identity");
            h.assertTrue(copy.getMainHandItem().is(marine.getMainHandItem().getItem()),"Lost deployed equipment");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void factionEquipment(GameTestHelper h) {
        var unknown=net.minecraft.resources.ResourceLocation.parse("rmodded:future_faction");
        for(var role:MarineRole.values()) for(var mood:Marine.Mood.values()) {
            var item=FactionEquipment.primary(Marine.AMERICAN,role,mood,1);
            h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("rmodded"),"Non-custom equipment");
            h.assertTrue(item==FactionEquipment.primary(Marine.AMERICAN,role,Marine.Mood.FRIENDLY,1),"Disposition changed faction profile");
            for(int kit=0;kit<4;kit++)
                h.assertTrue(FactionEquipment.primary(unknown,role,mood,kit)==Marine.loadout(mood,kit),"Unknown faction lost legacy fallback");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void rolePersistence(GameTestHelper h) {
        var marine=MilitaryModule.MARINE.get().create(h.getLevel());
        marine.deploy(java.util.UUID.randomUUID(),Marine.Mood.FRIENDLY,null,0,1);
        var saved=marine.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        for(var role:MarineRole.values()) {
            saved.putString("Role",role.id);
            marine.load(saved);
            h.assertTrue(marine.role()==role,"Lost role "+role);
            h.assertTrue(marine.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getString("Role").equals(role.id),"Role not saved");
        }
        saved.remove("Role");
        marine.load(saved);
        h.assertTrue(marine.role()==MarineRole.legacyKit(1),"Missing legacy role fallback");
        saved.putString("Role","unknown");
        marine.load(saved);
        h.assertTrue(marine.role()==MarineRole.legacyKit(1),"Missing invalid role fallback");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void factionPersistence(GameTestHelper h) {
        var marine=MilitaryModule.MARINE.get().create(h.getLevel());
        marine.deploy(java.util.UUID.randomUUID(),Marine.Mood.HOSTILE,null,0,1);
        var saved=marine.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        h.assertTrue(saved.getString("Faction").equals("rmodded:american"),"Missing default faction");
        var copy=MilitaryModule.MARINE.get().create(h.getLevel());
        saved.putString("Faction","rmodded:future_faction");
        copy.load(saved);
        h.assertTrue(copy.faction().toString().equals("rmodded:future_faction"),"Lost faction identity");
        h.assertTrue(copy.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getString("Mood").equals("HOSTILE"),"Faction changed disposition");
        saved.remove("Faction");
        copy.load(saved);
        h.assertTrue(copy.faction().equals(Marine.AMERICAN),"Legacy save lost default faction");
        saved.putString("Faction","invalid faction!");
        saved.putString("Mood","UNKNOWN");
        copy.load(saved);
        h.assertTrue(copy.faction().equals(Marine.AMERICAN),"Invalid faction fallback failed");
        h.assertTrue(copy.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getString("Mood").equals("FRIENDLY"),"Invalid mood fallback failed");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void campPlans(GameTestHelper h) {
        var level=h.getLevel();
        var rule=level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean previous=rule.get();
        try {
            rule.set(true,level.getServer());
            checkSites(h);
        } finally {
            rule.set(previous,level.getServer());
        }
        h.succeed();
    }
    private static void checkSites(GameTestHelper h) {
        var level=h.getLevel();
        var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("outpost"));
        var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
        var ctx=StructurePieceSerializationContext.fromLevel(level);
        for(boolean fort:new boolean[]{false,true}) {
            var chunk=new ChunkPos(origin.x+(fort?5:0),origin.z+5);
            var center=new BlockPos(chunk.getMiddleBlockX(),75,chunk.getMiddleBlockZ());
            var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(new Camp(center,fort,fort?7:2))));
            var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
            h.assertTrue(saved!=null && saved.isValid(),"Missing camp");
            for(int x=-1;x<=1;x++) for(int z=-1;z<=1;z++) {
                var pos=new ChunkPos(chunk.x+x,chunk.z+z);
                var box=new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ());
                saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,pos);
            }
            int caches=0, armories=0;
            for(int x=-16;x<=16;x++) for(int z=-16;z<=16;z++) {
                var p=center.offset(x,1,z);
                if(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
                    caches++;
                    h.assertTrue(level.isEmptyBlock(p.above()),"Blocked lid");
                    if(chest.getLootTable().location().equals(RModded.id("chests/naval_armory"))) {
                        armories++;
                        chest.unpackLootTable(null);
                        boolean gun=false,gear=false;
                        for(int i=0;i<27;i++) gun|=chest.getItem(i).getItem() instanceof com.rmodded.guns.Arsenal.Gun;
                        h.assertTrue(gun,"Missing custom gun");
                        for(int i=0;i<27;i++) gear|=chest.getItem(i).isEnchanted();
                        h.assertTrue(gear,"Armory missing enchantment");
                    } else h.assertTrue(!chest.isEmpty(),"Empty supplies");
                }
            }
            h.assertTrue(caches==(fort?5:1) && armories==(fort?2:0),"Incorrect loot distribution");
            h.assertTrue(level.getBlockState(center.above()).is(Blocks.CAMPFIRE),"Missing fire");
            if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
                var guards=level.getEntitiesOfClass(Marine.class,new net.minecraft.world.phys.AABB(center).inflate(17),Marine::stationed);
                h.assertTrue(guards.size()==(fort?7:2),"Wrong sentry count "+guards.size());
                guards.forEach(Marine::discard);
            }
        }
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=400)
    public static void outpostOverworldSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var outpost=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("outpost"));
        var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("outposts"));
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
            var start=outpost.generate(registry,generator,biomes,random,level.getStructureManager(),
                    seed,chunk,0,level,outpost.biomes()::contains);
            if(start.isValid()) {
                System.out.println("Outpost natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                found=true;
            }
        }
        h.assertTrue(found,"No valid Overworld outpost candidate for seed "+seed);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void regionalFactions(GameTestHelper h) {
        for(var faction:MarineFaction.KNOWN) {
            h.assertTrue(MarineFaction.byIndex(MarineFaction.index(faction)).equals(faction),"Faction index round trip failed");
            var seen=new java.util.HashSet<net.minecraft.world.item.Item>();
            for(var role:MarineRole.values()) {
                var item=FactionEquipment.primary(faction,role,Marine.Mood.HOSTILE,1);
                h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("rmodded"),"Non-custom faction equipment");
                seen.add(item);
            }
            h.assertTrue(seen.size()>=4,"Faction loadout lacks variety");
            for(var mood:Marine.Mood.values()) {
                var name=Marine.squadName(faction,mood).getContents();
                h.assertTrue(name instanceof net.minecraft.network.chat.contents.TranslatableContents t
                    && net.minecraft.locale.Language.getInstance().has(t.getKey()),"Missing squad name for "+faction+" "+mood);
            }
        }
        h.assertTrue(MarineFaction.index(ResourceLocation.parse("rmodded:future_faction"))==0,"Unknown faction must render as baseline");
        h.assertTrue(MarineFaction.textureStem(0).equals("marine_"),"American textures changed");
        var counts=new java.util.HashMap<String,Integer>();
        for(int roll=0;roll<100;roll++) for(int region=0;region<3;region++) {
            var f=MarineFaction.choose(region==1,region==2,roll);
            h.assertTrue(MarineFaction.KNOWN.contains(f),"Unknown regional faction");
            counts.merge(region+":"+f.getPath(),1,Integer::sum);
        }
        h.assertTrue(counts.getOrDefault("0:american",0)==70,"Temperate patrols should stay mostly American");
        h.assertTrue(counts.getOrDefault("1:russian_expeditionary",0)==55,"Cold regions favour the expeditionary force");
        h.assertTrue(counts.getOrDefault("2:free_company",0)==50,"Dry regions favour the free company");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void factionDeploymentSync(GameTestHelper h) {
        for(var faction:MarineFaction.KNOWN) for(var role:MarineRole.values()) {
            var marine=MilitaryModule.MARINE.get().create(h.getLevel());
            marine.deployClass(java.util.UUID.randomUUID(),faction,Marine.Mood.TOLL,null,0,role,2);
            h.assertTrue(marine.factionIndex()==MarineFaction.index(faction),"Uniform index not synced");
            h.assertTrue(marine.getMainHandItem().is(FactionEquipment.primary(faction,role,Marine.Mood.TOLL,2)),"Wrong faction equipment");
            var copy=MilitaryModule.MARINE.get().create(h.getLevel());
            copy.load(marine.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            h.assertTrue(copy.faction().equals(faction) && copy.factionIndex()==marine.factionIndex(),"Faction lost after reload");
            h.assertTrue(copy.getMainHandItem().is(marine.getMainHandItem().getItem()),"Equipment lost after reload");
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=600)
    public static void headquartersCompound(GameTestHelper h) {
        var level=h.getLevel();
        var rule=level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean previous=rule.get();
        rule.set(true,level.getServer());
        try {
            var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("headquarters"));
            h.assertTrue(site!=null,"Headquarters structure not registered");
            var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
            var chunk=new ChunkPos(origin.x+12,origin.z+12);
            var center=new BlockPos(chunk.getMiddleBlockX(),80,chunk.getMiddleBlockZ());
            var piece=new Compound(center,0x5eedL<<4);
            var ctx=StructurePieceSerializationContext.fromLevel(level);
            var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
            var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
            h.assertTrue(saved!=null && saved.isValid(),"Headquarters did not survive save");
            // Fully load every chunk first so guards spawned into it are tracked like in real generation.
            for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) level.getChunk(chunk.x+x,chunk.z+z);
            for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
                var pos=new ChunkPos(chunk.x+x,chunk.z+z);
                var box=new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ());
                saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,pos);
            }
            var gate=piece.gate();
            int sealed=0;
            for(var p:BlockPos.betweenClosed(gate.minX(),gate.minY(),gate.minZ(),gate.maxX(),gate.maxY(),gate.maxZ()))
                if(level.getBlockState(p).is(Compound.GATE)) sealed++;
            h.assertTrue(sealed==9,"Vault gate not sealed: "+sealed);
            int vaults=0;
            for(var p:BlockPos.betweenClosed(center.offset(-Compound.R,0,-Compound.R),center.offset(Compound.R,8,Compound.R)))
                if(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                    && chest.getLootTable()!=null && chest.getLootTable().location().equals(RModded.id("chests/hq_vault"))) {
                    vaults++;
                    chest.unpackLootTable(null);
                    boolean gun=false;
                    for(int i=0;i<27;i++) gun|=chest.getItem(i).getItem() instanceof com.rmodded.guns.Arsenal.Gun;
                    h.assertTrue(gun,"Vault missing a modern weapon");
                }
            h.assertTrue(vaults==2,"Expected two vault chests, found "+vaults);
            if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
                var area=new net.minecraft.world.phys.AABB(center).inflate(Compound.R+2);
                var guards=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                    .filter(e->e instanceof Marine m && m.stationed() && area.contains(e.position())).map(e->(Marine)e).toList();
                h.assertTrue(guards.size()==Compound.GARRISON,"Wrong garrison size "+guards.size()+" "+guards.stream().map(m->m.role()+"@"+m.blockPosition().subtract(center).toShortString()).toList());
                var faction=piece.faction(level);
                h.assertTrue(guards.stream().allMatch(m->m.faction().equals(faction)),"Mixed garrison factions");
                var commanders=guards.stream().filter(m->m.vault()!=null).toList();
                h.assertTrue(commanders.size()==1 && commanders.getFirst().role()==MarineRole.OFFICER,"Need exactly one commander");
                var commander=commanders.getFirst();
                h.assertTrue(commander.getMaxHealth()>=80,"Commander not hardened");
                var copy=MilitaryModule.MARINE.get().create(level);
                copy.load(commander.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
                h.assertTrue(gate.equals(copy.vault()) && copy.getMaxHealth()==commander.getMaxHealth(),"Commander lost vault or bonus on reload");
                commander.kill();
                for(var p:BlockPos.betweenClosed(gate.minX(),gate.minY(),gate.minZ(),gate.maxX(),gate.maxY(),gate.maxZ()))
                    h.assertTrue(level.getBlockState(p).isAir(),"Vault gate still closed at "+p);
                h.assertTrue(level.getBlockState(piece.at(-4,2,Compound.GATE_Z)).is(Compound.GATE),"Commander death removed vault wall");
                h.assertTrue(Marine.openVault(level,gate)==0,"Opening twice should do nothing");
                guards.forEach(Marine::discard);
            }
        } finally {
            rule.set(previous,level.getServer());
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=600)
    public static void headquartersOverworldSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var hq=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("headquarters"));
        var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("headquarters"));
        var spread=(RandomSpreadStructurePlacement)set.placement();
        h.assertTrue(spread.spacing()>=48,"Headquarters must stay rarer than outposts");
        var biomes=MultiNoiseBiomeSource.createFromPreset(registry.registryOrThrow(
                Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator=new NoiseBasedChunkGenerator(biomes,settings);
        for(long seed:new long[]{170126L,824913L,419207L}) {
            boolean found=false;
            var random=RandomState.create(settings.value(),registry.lookupOrThrow(Registries.NOISE),seed);
            for(int x=-6;x<=6 && !found;x++) for(int z=-6;z<=6 && !found;z++) {
                var chunk=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
                var start=hq.generate(registry,generator,biomes,random,level.getStructureManager(),
                        seed,chunk,0,level,hq.biomes()::contains);
                if(start.isValid()) {
                    System.out.println("Headquarters natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                    found=true;
                }
            }
            h.assertTrue(found,"No valid Overworld headquarters candidate for seed "+seed);
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=600)
    public static void battleshipBoarding(GameTestHelper h) {
        var level=h.getLevel();
        var rule=level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING);
        boolean previous=rule.get();
        rule.set(true,level.getServer());
        try {
            var site=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(RModded.id("battleship"));
            h.assertTrue(site!=null,"Battleship structure not registered");
            var origin=new ChunkPos(h.absolutePos(BlockPos.ZERO));
            var chunk=new ChunkPos(origin.x-14,origin.z+14);
            var center=new BlockPos(chunk.getMiddleBlockX(),90,chunk.getMiddleBlockZ());
            var piece=new Warship(center,(0x0cea7L<<4)|1);
            var ctx=StructurePieceSerializationContext.fromLevel(level);
            var start=new StructureStart(site,chunk,0,new PiecesContainer(List.of(piece)));
            var saved=StructureStart.loadStaticStart(ctx,start.createTag(ctx,chunk),level.getSeed());
            h.assertTrue(saved!=null && saved.isValid(),"Battleship did not survive save");
            for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) level.getChunk(chunk.x+x,chunk.z+z);
            for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
                var pos=new ChunkPos(chunk.x+x,chunk.z+z);
                var box=new BoundingBox(pos.getMinBlockX(),-64,pos.getMinBlockZ(),pos.getMaxBlockX(),319,pos.getMaxBlockZ());
                saved.placeInChunk(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,box,pos);
            }
            h.assertTrue(piece.center().equals(center),"Centre drifted from sea level");
            h.assertTrue(level.getBlockState(piece.at(0,Warship.DECK,0)).is(Blocks.SPRUCE_PLANKS),"Missing main deck");
            for(int side:new int[]{-1,1}) {
                h.assertTrue(level.getBlockState(piece.at(0,0,side*(Warship.HALF_WIDTH+2))).isSolid()
                    && level.getBlockState(piece.at(0,1,side*(Warship.HALF_WIDTH+1))).isSolid(),"Missing boarding steps");
                h.assertTrue(level.getBlockState(piece.at(0,Warship.DECK+1,side*Warship.HALF_WIDTH)).isAir(),"Rail gap blocked");
            }
            var hatch=piece.hatch();
            int sealed=0;
            for(var p:BlockPos.betweenClosed(hatch.minX(),hatch.minY(),hatch.minZ(),hatch.maxX(),hatch.maxY(),hatch.maxZ()))
                if(level.getBlockState(p).is(Compound.GATE)) sealed++;
            h.assertTrue(sealed==9,"Hold hatch not sealed: "+sealed);
            int holds=0;
            int r=Warship.HALF_LENGTH+1;
            for(var p:BlockPos.betweenClosed(center.offset(-r,Warship.KEEL,-r),center.offset(r,Warship.DECK+8,r)))
                if(level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
                    && chest.getLootTable()!=null && chest.getLootTable().location().equals(RModded.id("chests/battleship_hold"))) {
                    holds++;
                    h.assertTrue(p.getY()<center.getY()+Warship.DECK,"Hold chest above deck");
                    chest.unpackLootTable(null);
                    boolean gun=false;
                    for(int i=0;i<27;i++) gun|=chest.getItem(i).getItem() instanceof com.rmodded.guns.Arsenal.Gun;
                    h.assertTrue(gun,"Hold missing a weapon");
                }
            h.assertTrue(holds==2,"Expected two hold chests, found "+holds);
            if(level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL) {
                var area=new net.minecraft.world.phys.AABB(center).inflate(r+2);
                var crew=java.util.stream.StreamSupport.stream(level.getAllEntities().spliterator(),false)
                    .filter(e->e instanceof Marine m && m.stationed() && area.contains(e.position())).map(e->(Marine)e).toList();
                h.assertTrue(crew.size()==Warship.CREW,"Wrong crew size "+crew.size()+" "+crew.stream().map(m->m.role()+"@"+m.blockPosition().subtract(center).toShortString()).toList());
                for(var m:crew) h.assertTrue(m.getY()>=center.getY()+Warship.DECK+1,"Crew member below deck "+m.role());
                var captain=crew.stream().filter(m->m.vault()!=null).toList();
                h.assertTrue(captain.size()==1 && hatch.equals(captain.getFirst().vault()),"Need one captain holding the hatch");
                captain.getFirst().kill();
                for(var p:BlockPos.betweenClosed(hatch.minX(),hatch.minY(),hatch.minZ(),hatch.maxX(),hatch.maxY(),hatch.maxZ()))
                    h.assertTrue(level.getBlockState(p).isAir(),"Hatch still closed at "+p);
                crew.forEach(Marine::discard);
            }
        } finally {
            rule.set(previous,level.getServer());
        }
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded",timeoutTicks=600)
    public static void battleshipOceanSite(GameTestHelper h) {
        var level=h.getLevel();
        var registry=level.registryAccess();
        var ship=registry.registryOrThrow(Registries.STRUCTURE).get(RModded.id("battleship"));
        var set=registry.registryOrThrow(Registries.STRUCTURE_SET).get(RModded.id("battleships"));
        var spread=(RandomSpreadStructurePlacement)set.placement();
        var biomes=MultiNoiseBiomeSource.createFromPreset(registry.registryOrThrow(
                Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        var settings=registry.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
        var generator=new NoiseBasedChunkGenerator(biomes,settings);
        for(long seed:new long[]{170126L,824913L,419207L}) {
            boolean found=false;
            var random=RandomState.create(settings.value(),registry.lookupOrThrow(Registries.NOISE),seed);
            for(int x=-8;x<=8 && !found;x++) for(int z=-8;z<=8 && !found;z++) {
                var chunk=spread.getPotentialStructureChunk(seed,x*spread.spacing(),z*spread.spacing());
                var start=ship.generate(registry,generator,biomes,random,level.getStructureManager(),
                        seed,chunk,0,level,ship.biomes()::contains);
                if(start.isValid()) {
                    System.out.println("Battleship natural candidate, seed "+seed+" at "+chunk.getMiddleBlockX()+", "+chunk.getMiddleBlockZ());
                    h.assertTrue(start.getBoundingBox().minY()>=generator.getSeaLevel()+Warship.KEEL-1,"Hull generated below the keel line");
                    found=true;
                }
            }
            h.assertTrue(found,"No valid ocean battleship candidate for seed "+seed);
        }
        h.succeed();
    }
}
