package com.rmodded.bosses;

import com.rmodded.RModded;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

/** Legends & Dungeons: shared boss framework, arenas and rewards. */
public final class BossesModule {
    private BossesModule() {}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,RModded.MODID);
    private static final DeferredRegister<StructureType<?>> SITES=DeferredRegister.create(Registries.STRUCTURE_TYPE,RModded.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES=DeferredRegister.create(Registries.STRUCTURE_PIECE,RModded.MODID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RModded.MODID);

    public static final DeferredHolder<EntityType<?>,EntityType<HollowGuardian>> HOLLOW_GUARDIAN=TYPES.register("hollow_guardian",()->
        EntityType.Builder.of(HollowGuardian::new,MobCategory.MONSTER).sized(1.3F,3.4F).clientTrackingRange(10).fireImmune().build("rmodded:hollow_guardian"));
    static final DeferredHolder<StructureType<?>,StructureType<Temple>> TEMPLE_TYPE=SITES.register("forest_temple",()->()->Temple.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> TEMPLE_PIECE=PIECES.register("temple_piece",()->(ctx,tag)->new TemplePiece(tag));
    public static final DeferredHolder<EntityType<?>,EntityType<GoblinKing>> GOBLIN_KING=TYPES.register("goblin_king",()->
        EntityType.Builder.of(GoblinKing::new,MobCategory.MONSTER).sized(0.9F,2.4F).clientTrackingRange(10).build("rmodded:goblin_king"));
    static final DeferredHolder<StructureType<?>,StructureType<GoblinHold>> HOLD_TYPE=SITES.register("goblin_stronghold",()->()->GoblinHold.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> HOLD_PIECE=PIECES.register("hold_piece",()->(ctx,tag)->new HoldPiece(tag));
    public static final DeferredItem<Item> GOBLIN_CROWN=ITEMS.register("goblin_crown",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    public static final DeferredHolder<EntityType<?>,EntityType<ForgottenPharaoh>> FORGOTTEN_PHARAOH=TYPES.register("forgotten_pharaoh",()->
        EntityType.Builder.of(ForgottenPharaoh::new,MobCategory.MONSTER).sized(0.8F,2.5F).clientTrackingRange(10).build("rmodded:forgotten_pharaoh"));
    static final DeferredHolder<StructureType<?>,StructureType<Pyramid>> PYRAMID_TYPE=SITES.register("desert_pyramid",()->()->Pyramid.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> PYRAMID_PIECE=PIECES.register("pyramid_piece",()->(ctx,tag)->new PyramidPiece(tag));
    public static final DeferredItem<Item> PHARAOH_SCARAB=ITEMS.register("golden_scarab",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    public static final DeferredHolder<EntityType<?>,EntityType<FallenKnight>> FALLEN_KNIGHT=TYPES.register("fallen_knight",()->
        EntityType.Builder.of(FallenKnight::new,MobCategory.MONSTER).sized(0.9F,2.6F).clientTrackingRange(10).build("rmodded:fallen_knight"));
    static final DeferredHolder<StructureType<?>,StructureType<Castle>> CASTLE_TYPE=SITES.register("ruined_castle",()->()->Castle.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> CASTLE_PIECE=PIECES.register("castle_piece",()->(ctx,tag)->new CastlePiece(tag));
    public static final DeferredItem<Item> KNIGHT_SIGIL=ITEMS.register("fallen_sigil",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    public static final DeferredHolder<EntityType<?>,EntityType<FrostMatriarch>> FROST_MATRIARCH=TYPES.register("frost_matriarch",()->
        EntityType.Builder.of(FrostMatriarch::new,MobCategory.MONSTER).sized(0.9F,2.8F).clientTrackingRange(10).build("rmodded:frost_matriarch"));
    static final DeferredHolder<StructureType<?>,StructureType<IcePalace>> PALACE_TYPE=SITES.register("ice_palace",()->()->IcePalace.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> PALACE_PIECE=PIECES.register("palace_piece",()->(ctx,tag)->new PalacePiece(tag));
    public static final DeferredItem<Item> FROST_DIADEM=ITEMS.register("frost_diadem",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    public static final DeferredHolder<EntityType<?>,EntityType<Broodmother>> BROODMOTHER=TYPES.register("broodmother",()->
        EntityType.Builder.of(Broodmother::new,MobCategory.MONSTER).sized(3.2F,1.8F).clientTrackingRange(10).build("rmodded:broodmother"));
    static final DeferredHolder<StructureType<?>,StructureType<AbandonedMine>> MINE_TYPE=SITES.register("abandoned_mine",()->()->AbandonedMine.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> MINE_PIECE=PIECES.register("mine_piece",()->(ctx,tag)->new MinePiece(tag));
    public static final DeferredItem<Item> BROOD_FANG=ITEMS.register("brood_fang",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    public static final DeferredHolder<EntityType<?>,EntityType<CinderTitan>> CINDER_TITAN=TYPES.register("cinder_titan",()->
        EntityType.Builder.of(CinderTitan::new,MobCategory.MONSTER).sized(1.6F,4.0F).clientTrackingRange(12).fireImmune().build("rmodded:cinder_titan"));
    static final DeferredHolder<StructureType<?>,StructureType<Fortress>> FORTRESS_TYPE=SITES.register("volcanic_fortress",()->()->Fortress.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> FORTRESS_PIECE=PIECES.register("fortress_piece",()->(ctx,tag)->new FortressPiece(tag));
    public static final DeferredItem<Item> TITAN_CORE=ITEMS.register("titan_core",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).fireResistant()));
    public static final DeferredHolder<EntityType<?>,EntityType<DrownedAdmiral>> DROWNED_ADMIRAL=TYPES.register("drowned_admiral",()->
        EntityType.Builder.of(DrownedAdmiral::new,MobCategory.MONSTER).sized(0.9F,2.7F).clientTrackingRange(12).build("rmodded:drowned_admiral"));
    static final DeferredHolder<StructureType<?>,StructureType<GhostShip>> GHOST_TYPE=SITES.register("haunted_warship",()->()->GhostShip.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> GHOST_PIECE=PIECES.register("ghost_piece",()->(ctx,tag)->new GhostPiece(tag));
    public static final DeferredItem<Item> ADMIRAL_COMPASS=ITEMS.register("drowned_compass",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    public static final DeferredHolder<EntityType<?>,EntityType<IronCommander>> IRON_COMMANDER=TYPES.register("iron_commander",()->
        EntityType.Builder.of(IronCommander::new,MobCategory.MONSTER).sized(0.9F,2.6F).clientTrackingRange(12).build("rmodded:iron_commander"));
    static final DeferredHolder<StructureType<?>,StructureType<Bunker>> BUNKER_TYPE=SITES.register("military_bunker",()->()->Bunker.CODEC);
    static final DeferredHolder<StructurePieceType,StructurePieceType> BUNKER_PIECE=PIECES.register("bunker_piece",()->(ctx,tag)->new BunkerPiece(tag));
    public static final DeferredItem<Item> COMMAND_STAR=ITEMS.register("command_star",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16)));
    /** Signature trophy: no function, proof of the kill. */
    public static final DeferredItem<Item> HOLLOW_HEART=ITEMS.register("hollow_heartwood",()->new Item(new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).fireResistant()));

    /** Creative spawn eggs; each boss binds to the spot it is spawned on. */
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> HOLLOW_GUARDIAN_EGG=ITEMS.register("hollow_guardian_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(HOLLOW_GUARDIAN,0x4A3422,0x9BD068,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GOBLIN_KING_EGG=ITEMS.register("goblin_king_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(GOBLIN_KING,0x5C803C,0xD6AA3C,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FORGOTTEN_PHARAOH_EGG=ITEMS.register("forgotten_pharaoh_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(FORGOTTEN_PHARAOH,0xCEC09C,0x285AAA,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FALLEN_KNIGHT_EGG=ITEMS.register("fallen_knight_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(FALLEN_KNIGHT,0x6C7078,0x96202A,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> FROST_MATRIARCH_EGG=ITEMS.register("frost_matriarch_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(FROST_MATRIARCH,0xAAD2EC,0x2878DC,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BROODMOTHER_EGG=ITEMS.register("broodmother_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(BROODMOTHER,0x241E24,0xAA1E28,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> CINDER_TITAN_EGG=ITEMS.register("cinder_titan_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(CINDER_TITAN,0x2E282A,0xE66E1E,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DROWNED_ADMIRAL_EGG=ITEMS.register("drowned_admiral_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(DROWNED_ADMIRAL,0x1E2C46,0x46C8B4,new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> IRON_COMMANDER_EGG=ITEMS.register("iron_commander_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(IRON_COMMANDER,0x4E5246,0xB43C2C,new Item.Properties()));
    public static final java.util.List<DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem>> SPAWN_EGGS=java.util.List.of(
        HOLLOW_GUARDIAN_EGG,GOBLIN_KING_EGG,FORGOTTEN_PHARAOH_EGG,FALLEN_KNIGHT_EGG,FROST_MATRIARCH_EGG,BROODMOTHER_EGG,CINDER_TITAN_EGG,DROWNED_ADMIRAL_EGG,IRON_COMMANDER_EGG);

    public static void init(IEventBus modBus,ModContainer container) {
        TYPES.register(modBus);
        SITES.register(modBus);
        PIECES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(BossesModule::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(HOLLOW_GUARDIAN.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,300).add(Attributes.ARMOR,8)
            .add(Attributes.ATTACK_DAMAGE,8).add(Attributes.MOVEMENT_SPEED,0.24).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,0.85).add(Attributes.ATTACK_KNOCKBACK,1.2).build());
        event.put(GOBLIN_KING.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,240).add(Attributes.ARMOR,6)
            .add(Attributes.ATTACK_DAMAGE,7).add(Attributes.MOVEMENT_SPEED,0.3).add(Attributes.FOLLOW_RANGE,28)
            .add(Attributes.KNOCKBACK_RESISTANCE,0.6).build());
        event.put(FORGOTTEN_PHARAOH.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,260).add(Attributes.ARMOR,5)
            .add(Attributes.ATTACK_DAMAGE,7).add(Attributes.MOVEMENT_SPEED,0.25).add(Attributes.FOLLOW_RANGE,28)
            .add(Attributes.KNOCKBACK_RESISTANCE,0.7).build());
        event.put(FALLEN_KNIGHT.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,360).add(Attributes.ARMOR,12)
            .add(Attributes.ARMOR_TOUGHNESS,4).add(Attributes.ATTACK_DAMAGE,10).add(Attributes.MOVEMENT_SPEED,0.27)
            .add(Attributes.FOLLOW_RANGE,32).add(Attributes.KNOCKBACK_RESISTANCE,0.9).build());
        event.put(FROST_MATRIARCH.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,380).add(Attributes.ARMOR,8)
            .add(Attributes.ATTACK_DAMAGE,9).add(Attributes.MOVEMENT_SPEED,0.24).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,0.8).build());
        event.put(BROODMOTHER.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,340).add(Attributes.ARMOR,6)
            .add(Attributes.ATTACK_DAMAGE,9).add(Attributes.MOVEMENT_SPEED,0.32).add(Attributes.FOLLOW_RANGE,32)
            .add(Attributes.KNOCKBACK_RESISTANCE,0.75).build());
        event.put(CINDER_TITAN.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,500).add(Attributes.ARMOR,14)
            .add(Attributes.ARMOR_TOUGHNESS,6).add(Attributes.ATTACK_DAMAGE,13).add(Attributes.MOVEMENT_SPEED,0.22)
            .add(Attributes.FOLLOW_RANGE,32).add(Attributes.KNOCKBACK_RESISTANCE,1.0).add(Attributes.ATTACK_KNOCKBACK,1.5).build());
        event.put(DROWNED_ADMIRAL.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,520).add(Attributes.ARMOR,12)
            .add(Attributes.ARMOR_TOUGHNESS,4).add(Attributes.ATTACK_DAMAGE,12).add(Attributes.MOVEMENT_SPEED,0.27)
            .add(Attributes.FOLLOW_RANGE,32).add(Attributes.KNOCKBACK_RESISTANCE,0.9).build());
        event.put(IRON_COMMANDER.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,540).add(Attributes.ARMOR,16)
            .add(Attributes.ARMOR_TOUGHNESS,6).add(Attributes.ATTACK_DAMAGE,11).add(Attributes.MOVEMENT_SPEED,0.25)
            .add(Attributes.FOLLOW_RANGE,40).add(Attributes.KNOCKBACK_RESISTANCE,0.95).build());
    }
}
