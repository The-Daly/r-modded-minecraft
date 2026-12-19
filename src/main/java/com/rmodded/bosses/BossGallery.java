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
        int land=Math.max(ground,minY+16);
        int deep=Math.max(ground,minY+24);
        int water=Math.max(ground+7,minY+8);
        var temple=new BlockPos(90,land,540);
        var hold=new BlockPos(235,deep,540);
        var pyramid=new BlockPos(380,land,540);
        var castle=new BlockPos(90,land,685);
        var palace=new BlockPos(235,land,685);
        var mine=new BlockPos(380,deep,685);
        var fortress=new BlockPos(90,land,830);
        var ship=new BlockPos(235,water,830);
        var bunker=new BlockPos(380,land,830);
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
