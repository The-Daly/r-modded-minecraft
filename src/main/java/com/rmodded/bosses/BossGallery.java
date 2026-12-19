package com.rmodded.bosses;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/** Display coordinates only; all structures use their unchanged production piece. */
public final class BossGallery {
    private BossGallery() {}
    public enum Surround { NONE, CUTAWAY, WATER }
    public record Exhibit(String name, BlockPos center, StructurePiece piece, Surround surround) {}
    public static List<Exhibit> exhibits(int ground, int minY) {
        int land=Math.max(ground,minY+10);
        int deep=Math.max(ground,minY+24);
        int water=Math.max(ground+4,minY+5);
        var temple=new BlockPos(64,land,240);
        var hold=new BlockPos(124,deep,240);
        var pyramid=new BlockPos(184,land,240);
        var castle=new BlockPos(64,land,300);
        var palace=new BlockPos(124,land,300);
        var mine=new BlockPos(184,deep,300);
        var fortress=new BlockPos(64,land,360);
        var ship=new BlockPos(124,water,360);
        var bunker=new BlockPos(184,land,360);
        return List.of(
            new Exhibit("Forest temple",temple,new TemplePiece(temple,0x100L),Surround.NONE),
            new Exhibit("Goblin stronghold",hold,new HoldPiece(hold,0x200L),Surround.CUTAWAY),
            new Exhibit("Desert pyramid",pyramid,new PyramidPiece(pyramid,0x300L),Surround.NONE),
            new Exhibit("Ruined castle",castle,new CastlePiece(castle,0x400L),Surround.NONE),
            new Exhibit("Ice palace",palace,new PalacePiece(palace,0x500L),Surround.NONE),
            new Exhibit("Abandoned mine",mine,new MinePiece(mine,0x600L),Surround.CUTAWAY),
            new Exhibit("Volcanic fortress",fortress,new FortressPiece(fortress,0x700L),Surround.NONE),
            new Exhibit("Haunted warship",ship,new GhostPiece(ship,0x800L),Surround.WATER),
            new Exhibit("Military bunker",bunker,new BunkerPiece(bunker,0x900L),Surround.NONE));
    }
}
