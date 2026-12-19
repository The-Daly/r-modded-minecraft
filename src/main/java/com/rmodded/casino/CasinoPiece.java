package com.rmodded.casino;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

/** Building layout in local coordinates: x and z in [-HALF,HALF], entrance at +Z, y=0 ground floor,
 * upper floor slab at UPPER, roof at TOP. The atrium void (|x|,|z| <= VOID) is open from fountain to skylight.
 */
final class CasinoPiece extends StructurePiece {
    static final int HALF=20, FOUNDATION=8, UPPER=9, TOP=19, VOID=4, FORECOURT=5;
    final long seed;
    CasinoPiece(BlockPos p,long seed) {
        super(CasinoModule.CASINO_PIECE.get(),0,new BoundingBox(p.getX()-HALF-FORECOURT,p.getY()-FOUNDATION,p.getZ()-HALF-FORECOURT,
            p.getX()+HALF+FORECOURT,p.getY()+TOP+7,p.getZ()+HALF+FORECOURT));
        this.seed=seed;
    }
    CasinoPiece(CompoundTag tag) { super(CasinoModule.CASINO_PIECE.get(),tag); seed=tag.getLong("Plan"); }
    @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag) { tag.putLong("Plan",seed); }
    BlockPos center() { return boundingBox.getCenter().atY(boundingBox.minY()+FOUNDATION); }
    int turns() { return (int)(seed&3); }
    BlockPos at(int x,int y,int z) {
        for(int i=0;i<turns();i++) { int a=x; x=-z; z=a; }
        return center().offset(x,y,z);
    }
    /** Rotation matching {@link #at}: each turn maps east to south (clockwise). */
    Rotation rotation() { return switch(turns()) { case 1 -> Rotation.CLOCKWISE_90; case 2 -> Rotation.CLOCKWISE_180; case 3 -> Rotation.COUNTERCLOCKWISE_90; default -> Rotation.NONE; }; }

    private WorldGenLevel world; private BoundingBox clip;
    void set(int x,int y,int z,BlockState s) { var p=at(x,y,z); if(clip.isInside(p)) world.setBlock(p,s.rotate(rotation()),2); }
    void put(int x,int y,int z,Block b) { set(x,y,z,b.defaultBlockState()); }
    void station(int x,int z,int y,CasinoBlock b) { put(x,y,z,b); }
    static boolean inVoid(int x,int z) { return Math.abs(x)<=VOID && Math.abs(z)<=VOID; }
    /** The stair run: 2 wide (z 5..6), rising toward -X from x=7 (step 1) to x=-1 (step 9). */
    static boolean overStairs(int x,int z) { return z>=5 && z<=6 && x>=-1 && x<=7; }

    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,
            RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos origin) {
        this.world=world; this.clip=clip;
        int R=HALF+FORECOURT;
        // Site: foundation, forecourt and clearance.
        for(int x=-R;x<=R;x++) for(int z=-R;z<=R;z++) {
            if(!clip.isInside(at(x,0,z))) continue;
            for(int y=-1;y>=-FOUNDATION;y--) {
                var p=at(x,y,z);
                if(world.getBlockState(p).isSolidRender(world,p)) break;
                put(x,y,z,STONE);
            }
            boolean inside=Math.abs(x)<=HALF && Math.abs(z)<=HALF;
            put(x,0,z,inside?floor(x,z):(z>HALF && Math.abs(x)<=8?SMOOTH_QUARTZ:GRASS_BLOCK));
            for(int y=1;y<=TOP+7;y++) put(x,y,z,AIR);
        }
        shell();
        facade();
        groundFloor();
        upperFloor();
        fountain();
        stairs();
        marquee();
        staff();
    }

    /** Upstairs VIP lounge (east side): raised stage with the lounge singer, velvet ropes, booths and lights. */
    void vipLounge(int y) {
        for(int z=-5;z<=HALF-1;z++) {
            boolean arch=z>=2 && z<=4;
            for(int yy=y;yy<TOP;yy++) put(7,yy,z,arch?(yy>=y+3?CHISELED_QUARTZ_BLOCK:AIR):(yy==y?YELLOW_CONCRETE:SMOOTH_QUARTZ));
        }
        for(int x=8;x<=HALF-1;x++) for(int z=-5;z<=HALF-1;z++) put(x,UPPER,z,(x+z)%2==0?PURPLE_TERRACOTTA:BLACK_TERRACOTTA);
        // A separate dance room beyond the lounge. The wide arch keeps the stage visible
        // from the lounge while the side walls and velvet entry give it privacy.
        for(int x=8;x<=HALF-1;x++) for(int yy=y;yy<TOP;yy++) {
            boolean entry=x>=12 && x<=14 && yy<y+3;
            put(x,yy,7,entry?AIR:yy==y?RED_TERRACOTTA:SMOOTH_QUARTZ);
        }
        for(int x=12;x<=14;x++) put(x,y,7,RED_CARPET);
        for(int x=9;x<=18;x+=3) {
            put(x,y+4,8,SEA_LANTERN);
            put(x,y+4,18,SEA_LANTERN);
        }
        for(int z=10;z<=16;z+=3) put(18,y+4,z,END_ROD);
        for(int x=15;x<=HALF-1;x++) for(int z=9;z<=17;z++) { put(x,y,z,SMOOTH_QUARTZ); put(x,y+1,z,RED_CARPET); }
        for(int z=9;z<=17;z+=2) put(14,y,z,IRON_BARS);
        for(int z=10;z<=16;z+=2) put(14,y,z,RED_CARPET);
        for(int z:new int[]{9,17}) for(int yy=y+1;yy<=y+4;yy++) put(HALF-1,yy,z,QUARTZ_PILLAR);
        for(int z=9;z<=17;z++) put(HALF-1,y+5,z,z%2==0?SEA_LANTERN:GLOWSTONE);
        // Booths: dark oak tables with red seats.
        for(int[] b:new int[][]{{10,-2},{10,3},{10,12},{11,17}}) {
            put(b[0],y,b[1],DARK_OAK_FENCE);
            put(b[0],y+1,b[1],DARK_OAK_PRESSURE_PLATE);
            put(b[0]-1,y,b[1],RED_WOOL);
            put(b[0]+1,y,b[1],RED_WOOL);
        }
        for(int x=8;x<=HALF-1;x+=4) for(int z=-4;z<=HALF-1;z+=4) put(x,TOP,z,SEA_LANTERN);
    }

    /** Staff are placed once, when the chunk holding their post generates. */
    void staff() {
        // Reception desk in the lobby, hostess behind it.
        for(int x=2;x<=4;x++) put(x,1,17,POLISHED_DIORITE);
        put(2,2,17,FLOWER_POT);
        spawnStaff(3,1,18,Staff.Role.HOSTESS);
        // Bouncers flank the entrance outside the doors.
        spawnStaff(-3,1,HALF+1,Staff.Role.BOUNCER);
        spawnStaff(3,1,HALF+1,Staff.Role.BOUNCER);
        // The public lounge has live music; the separate room has a dancer.
        spawnStaff(10,UPPER+1,3,Staff.Role.SINGER);
        for(int i=0;i<5;i++) spawnStaff(17,UPPER+2,9+i*2,Staff.Role.DANCER,i);
        spawnStaff(14,1,-11,Staff.Role.BLACKJACK_DEALER);
        spawnStaff(14,1,2,Staff.Role.ROULETTE_HOST);
        spawnStaff(-12,UPPER+1,17,Staff.Role.BAR_ATTENDANT,0);
        spawnStaff(14,1,20,Staff.Role.BAR_ATTENDANT,1);
        spawnStaff(-12,UPPER+1,-10,Staff.Role.CARD_HOST);
    }
    void spawnStaff(int x,int y,int z,Staff.Role role) {
        spawnStaff(x,y,z,role,0);
    }
    void spawnStaff(int x,int y,int z,Staff.Role role,int variant) {
        var p=at(x,y,z);
        if(!clip.isInside(p)) return;
        var staff=CasinoModule.STAFF.get().create(world.getLevel());
        if(staff==null) return;
        staff.moveTo(p.getBottomCenter());
        staff.setRole(role);
        staff.setVariant(variant);
        staff.setHome(p);
        world.addFreshEntity(staff);
    }

    Block floor(int x,int z) {
        if(inVoid(x,z)) return POLISHED_DIORITE;
        if(Math.abs(x)<=1 || Math.abs(z)<=1) return RED_TERRACOTTA;            // main aisles
        return ((x+z)&1)==0?BLACK_TERRACOTTA:RED_TERRACOTTA;
    }

    void shell() {
        for(int x=-HALF;x<=HALF;x++) for(int z=-HALF;z<=HALF;z++) {
            boolean edge=Math.abs(x)==HALF || Math.abs(z)==HALF;
            boolean corner=Math.abs(x)==HALF && Math.abs(z)==HALF;
            if(edge) for(int y=1;y<TOP;y++) {
                boolean door=z==HALF && Math.abs(x)<=2 && y<=4;
                boolean window=!corner && (y==3 || y==10) && ((x+z)%4==0);
                if(door) continue;
                Block b=corner || (x%8==0 && z%8==0)?QUARTZ_PILLAR:y==UPPER || y==TOP-1?YELLOW_CONCRETE:window?YELLOW_STAINED_GLASS:SMOOTH_QUARTZ;
                put(x,y,z,b);
            }
            // Upper floor slab with the atrium void and the stair opening.
            if(!edge && !inVoid(x,z) && !overStairs(x,z)) put(x,UPPER,z,(x+z)%6==0?SEA_LANTERN:SMOOTH_QUARTZ);
            // Roof with a glass skylight over the atrium.
            put(x,TOP,z,inVoid(x,z)?GLASS:(x%5==0 && z%5==0?SEA_LANTERN:SMOOTH_QUARTZ));
            // Ceiling lights on the ground floor (under the slab) every 4 blocks keep mobs from spawning.
            if(!edge && !inVoid(x,z) && !overStairs(x,z) && x%4==0 && z%4==0) put(x,UPPER,z,SEA_LANTERN);
        }
        // Gold-trim cornice.
        for(int i=-HALF;i<=HALF;i++) for(int s:new int[]{-1,1}) { put(i,TOP,s*HALF,YELLOW_CONCRETE); put(s*HALF,TOP,i,YELLOW_CONCRETE); }
    }

    /** Deep front facade: brick panels, tall framed windows, pilasters, balcony and lit parapet. */
    void facade() {
        // Stone plinth and textured red masonry make the exterior read as a built hotel, not a flat box.
        for(int x=-HALF;x<=HALF;x++) for(int y=1;y<=TOP-1;y++) {
            if(Math.abs(x)<=2 && y<=5) continue;
            Block wall=y<=2?POLISHED_ANDESITE:(y==UPPER || y==TOP-1?CHISELED_QUARTZ_BLOCK:BRICKS);
            if(y>=3 && y<=UPPER-2 && Math.abs(x)>=4 && Math.abs(x)<=18 && (Math.abs(x)-4)%6<=2) wall=YELLOW_STAINED_GLASS;
            if(y>=UPPER+2 && y<=TOP-3 && Math.abs(x)>=4 && Math.abs(x)<=18 && (Math.abs(x)-4)%6<=2) wall=YELLOW_STAINED_GLASS;
            put(x,y,HALF,wall);
        }
        for(int side:new int[]{-1,1}) for(int z=-HALF;z<=HALF;z++) for(int y=1;y<TOP;y++) {
            if(z==HALF) continue;
            boolean window=(y>=3 && y<=UPPER-2 || y>=UPPER+2 && y<=TOP-3) && (Math.abs(z)-2)%7<=2;
            put(side*HALF,y,z,y<=2?POLISHED_ANDESITE:y==UPPER || y==TOP-1?CHISELED_QUARTZ_BLOCK:window?YELLOW_STAINED_GLASS:BRICKS);
        }
        // Projecting columns and capitals divide the glass into bays on both floors.
        for(int x:new int[]{-19,-13,-7,7,13,19}) {
            for(int y=1;y<TOP;y++) put(x,y,HALF+1,y<=2?POLISHED_DIORITE:y==UPPER || y==TOP-1?CHISELED_QUARTZ_BLOCK:QUARTZ_PILLAR);
            for(int dx=-1;dx<=1;dx++) {
                put(x+dx,UPPER-1,HALF+1,SMOOTH_QUARTZ);
                put(x+dx,TOP-2,HALF+1,SMOOTH_QUARTZ);
            }
        }
        // Raised entrance portico and second-floor balcony provide depth in front of the main wall.
        for(int x=-8;x<=8;x++) for(int z=HALF+1;z<=HALF+3;z++) {
            put(x,UPPER,z,z==HALF+3?CHISELED_QUARTZ_BLOCK:SMOOTH_QUARTZ);
            if(Math.abs(x)<=6) put(x,UPPER+1,z,YELLOW_CONCRETE);
        }
        for(int x:new int[]{-8,8}) for(int z:new int[]{HALF+1,HALF+3}) for(int y=1;y<=UPPER;y++)
            put(x,y,z,y<=2?POLISHED_DIORITE:QUARTZ_PILLAR);
        for(int x=-8;x<=8;x++) for(int z=HALF+1;z<=HALF+3;z++) if(Math.abs(x)==8 || z==HALF+3)
            put(x,UPPER+2,z,DIORITE_WALL);
        // Layered roofline and lit corner towers break up the square silhouette.
        for(int x=-HALF;x<=HALF;x++) for(int z:new int[]{-HALF,HALF}) {
            put(x,TOP,z,SMOOTH_QUARTZ);
            if(x%3!=0) put(x,TOP+1,z,DIORITE_WALL);
        }
        for(int z=-HALF;z<=HALF;z++) for(int x:new int[]{-HALF,HALF}) {
            put(x,TOP,z,SMOOTH_QUARTZ);
            if(z%3!=0) put(x,TOP+1,z,DIORITE_WALL);
        }
        for(int x:new int[]{-HALF,HALF}) for(int z:new int[]{-HALF,HALF}) {
            put(x,TOP+1,z,GLOWSTONE);
            put(x,TOP+2,z,CHISELED_QUARTZ_BLOCK);
        }
        for(int x=-17;x<=17;x+=2) put(x,TOP-1,HALF+1,SEA_LANTERN);
        // A lit block-letter sign rises above the roof instead of relying on tiny wall-sign text.
        String[][] letters={
            {"11111","10000","10000","10000","11111"}, // C
            {"01110","10001","11111","10001","10001"}, // A
            {"11111","10000","11111","00001","11111"}, // S
            {"11111","00100","00100","00100","11111"}, // I
            {"10001","11001","10101","10011","10001"}, // N
            {"01110","10001","10001","10001","01110"}  // O
        };
        for(int x=-18;x<=18;x++) for(int y=TOP+1;y<=TOP+7;y++)
            put(x,y,HALF,x== -18||x==18||y==TOP+1||y==TOP+7?CHISELED_QUARTZ_BLOCK:RED_TERRACOTTA);
        for(int letter=0;letter<letters.length;letter++) for(int row=0;row<5;row++) for(int col=0;col<5;col++)
            if(letters[letter][row].charAt(col)=='1') put(-17+letter*6+col,TOP+6-row,HALF+1,GLOWSTONE);
    }

    void wallLine(int x0,int z0,int x1,int z1,int y0,int y1,int archA,int archB,boolean alongX) {
        for(int x=x0;x<=x1;x++) for(int z=z0;z<=z1;z++) {
            int along=alongX?x:z;
            if(along>=archA && along<=archB) { put(x,y1,z,CHISELED_QUARTZ_BLOCK); for(int y=y0;y<y1;y++) put(x,y,z,AIR); continue; }
            for(int y=y0;y<=y1;y++) put(x,y,z,y==y0?YELLOW_CONCRETE:SMOOTH_QUARTZ);
        }
    }

    void groundFloor() {
        // Partitions with 3-wide arches.
        for(int s:new int[]{-1,1}) {
            int wx=s*7;
            for(int z=-HALF+1;z<=HALF-1;z++) {
                boolean arch=Math.abs(z+13)<=1 || Math.abs(z)<=1 || Math.abs(z-13)<=1;
                for(int y=1;y<UPPER;y++) put(wx,y,z,arch?(y>=5?CHISELED_QUARTZ_BLOCK:AIR):(y==1?YELLOW_CONCRETE:SMOOTH_QUARTZ));
            }
        }
        wallLine(8,-7,HALF-1,-7,1,UPPER-1,12,14,true);
        wallLine(8,7,HALF-1,7,1,UPPER-1,12,14,true);
        wallLine(-6,-7,6,-7,1,UPPER-1,-1,1,true);
        // West wing: the Redstone Slots hall, two rows of machines facing a centre aisle.
        var featureCabinets=java.util.List.of(CasinoModule.NEON_ALLEY.get(),CasinoModule.STORM_CROWN.get(),
            CasinoModule.SUGAR_GARDEN.get(),CasinoModule.GOLD_HEIST.get(),CasinoModule.HERBAL_TRAIL.get());
        int cabinet=0;
        for(int z=-18;z<=18;z+=3) {
            station(-18,z,1,CasinoModule.REDSTONE_SLOTS.get());
            station(-11,z,1,featureCabinets.get(cabinet++%featureCabinets.size()));
        }
        for(int z=-18;z<=18;z+=3) put(-14,1,z,RED_CARPET);
        // East wing: blackjack pit (north), roulette (centre), baccarat (south).
        for(int x:new int[]{11,14,17}) station(x,-13,1,CasinoModule.BLACKJACK.get());
        for(int x:new int[]{12,16}) station(x,0,1,CasinoModule.ROULETTE.get());
        for(int x:new int[]{12,16}) station(x,13,1,CasinoModule.BACCARAT.get());
        // A second bar serves the main floor, beside the south wall.
        for(int x=10;x<=18;x++) {
            put(x,1,18,POLISHED_BLACKSTONE_BRICKS);
            if(x!=14) put(x,2,18,DARK_OAK_SLAB);
            put(x,4,19,BOOKSHELF);
        }
        station(14,18,1,CasinoModule.BAR.get());
        for(int x=10;x<=18;x+=2) put(x,1,16,DARK_OAK_STAIRS);
        for(int x:new int[]{11,17}) put(x,4,18,GLOWSTONE);
        // North centre: Diamond Dice.
        for(int x:new int[]{-3,3}) station(x,-13,1,CasinoModule.DICE.get());
        // Lobby: cashier windows either side of the entrance hall.
        for(int z:new int[]{10,15}) { station(-5,z,1,CasinoModule.CASHIER.get()); station(5,z,1,CasinoModule.CASHIER.get()); }
        for(int z=8;z<=HALF-1;z++) put(0,1,z,RED_CARPET);
        // Plants and lights along the hall.
        for(int z:new int[]{9,17}) for(int s:new int[]{-1,1}) { put(s*3,1,z,POTTED_FLOWERING_AZALEA); }
    }

    void upperFloor() {
        int y=UPPER+1;
        // High-limit room across the north side, behind a wall with a central arch.
        wallLine(-HALF+1,-6,HALF-1,-6,y,TOP-1,-1,1,true);
        for(int x=-17;x<=17;x+=3) station(x,-18,y,CasinoModule.DRAGON_LUCK.get());
        station(-12,-11,y,CasinoModule.HIGH_BLACKJACK.get());
        station(-6,-11,y,CasinoModule.HIGH_BLACKJACK.get());
        station(6,-11,y,CasinoModule.HIGH_ROULETTE.get());
        station(12,-11,y,CasinoModule.HIGH_BACCARAT.get());
        for(int x=-HALF+1;x<=HALF-1;x++) for(int z=-HALF+1;z<=-7;z++) if((x+z)%2==0) put(x,UPPER,z,PURPLE_TERRACOTTA);
        for(int x=-HALF+1;x<=HALF-1;x++) put(x,y,-8,PURPLE_CARPET);
        // Mezzanine railing around the atrium void (skipping the stair opening).
        for(int x=-VOID-1;x<=VOID+1;x++) for(int z=-VOID-1;z<=VOID+1;z++) {
            boolean ring=Math.abs(x)==VOID+1 || Math.abs(z)==VOID+1;
            if(ring && !overStairs(x,z)) put(x,y,z,GLASS_PANE);
        }
        // Villager Fortune jackpot wheels on the south mezzanine, with a decorative wheel on the wall.
        station(-4,10,y,CasinoModule.FORTUNE.get());
        station(4,10,y,CasinoModule.FORTUNE.get());
        Block[] ring={RED_WOOL,YELLOW_WOOL,LIME_WOOL,LIGHT_BLUE_WOOL,PURPLE_WOOL,ORANGE_WOOL};
        for(int dx=-3;dx<=3;dx++) for(int dy=0;dy<=6;dy++) {
            double d=Math.sqrt(dx*dx+(dy-3)*(dy-3));
            if(d<=3.4) put(dx,y+dy,HALF-1,d<1?YELLOW_CONCRETE:ring[(int)Math.floorMod(Math.round(Math.atan2(dy-3,dx)*3/Math.PI)+6,6L)]);
        }
        // Lounge seating near the wheels.
        for(int z:new int[]{9,13}) put(-8,y,z,RED_WOOL);
        vipLounge(y);
        bar(y);
    }

    /** Upstairs bar with a purchasable-drink station, counter, shelving and seating. */
    void bar(int y) {
        for(int x=-18;x<=-8;x++) {
            put(x,y,15,POLISHED_BLACKSTONE_BRICKS);
            if(x!=-12) put(x,y+1,15,DARK_OAK_SLAB);
            put(x,y+4,19,BOOKSHELF);
        }
        station(-12,15,y,CasinoModule.BAR.get());
        for(int x=-17;x<=-9;x+=2) {
            put(x,y,12,DARK_OAK_STAIRS);
            put(x,y+3,18,GLOWSTONE);
        }
        for(int x:new int[]{-17,-10}) for(int z:new int[]{8,10}) {
            put(x,y,z,DARK_OAK_FENCE);
            put(x,y+1,z,DARK_OAK_PRESSURE_PLATE);
        }
        for(int z=8;z<=18;z++) put(-19,y+2,z,z%2==0?RED_TERRACOTTA:BRICKS);
    }

    void fountain() {
        // Quartz basin (5x5 rim, 3x3 water) with a centre spout; contained, so water never escapes.
        for(int x=-2;x<=2;x++) for(int z=-2;z<=2;z++) {
            boolean rim=Math.abs(x)==2 || Math.abs(z)==2;
            put(x,0,z,QUARTZ_BRICKS);
            put(x,-1,z,QUARTZ_BRICKS);
            if(rim) put(x,1,z,QUARTZ_SLAB);
            else if(x==0 && z==0) for(int y=0;y<=3;y++) put(0,y,0,y==3?SEA_LANTERN:QUARTZ_PILLAR);
            else put(x,0,z,WATER);
        }
        put(0,4,0,WATER);
        for(int s:new int[]{-1,1}) { put(s*4,1,0,POTTED_BAMBOO); put(0,1,s*4,POTTED_BAMBOO); }
    }

    void stairs() {
        // Seven quartz steps rising west from the lobby to the mezzanine.
        for(int k=0;k<UPPER;k++) {
            int x=7-k;
            for(int z=5;z<=6;z++) {
                set(x,k+1,z,QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.WEST).setValue(StairBlock.HALF,Half.BOTTOM));
                for(int y=1;y<=k;y++) put(x,y,z,SMOOTH_QUARTZ);
            }
        }
        for(int z=5;z<=6;z++) put(-2,UPPER,z,SMOOTH_QUARTZ);
    }

    void marquee() {
        // Lit marquee over the entrance and the house sign.
        for(int x=-6;x<=6;x++) { put(x,6,HALF+1,YELLOW_CONCRETE); put(x,7,HALF+1,(x&1)==0?SEA_LANTERN:GLOWSTONE); }
        for(int s:new int[]{-1,1}) for(int y=1;y<=6;y++) put(s*6,y,HALF+1,QUARTZ_PILLAR);
        String[][] lines={{"","REMY'S","BIG SLOT",""},{"","CASINO","",""},{"","OPEN","24/7",""}};
        for(int x=-1;x<=1;x++) put(x,5,HALF+1,YELLOW_CONCRETE);   // backing for the wall signs
        for(int i=0;i<3;i++) {
            int x=i-1;
            set(x,5,HALF+2,OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING,Direction.SOUTH));
            var pos=at(x,5,HALF+2);
            if(clip.isInside(pos) && world.getBlockEntity(pos) instanceof SignBlockEntity sign) {
                var text=new SignText();
                for(int l=0;l<4;l++) text=text.setMessage(l,Component.literal(lines[i][l]));
                sign.setText(text.setHasGlowingText(true),true);
                sign.setText(text.setHasGlowingText(true),false);
            }
        }
        // Entrance steps and forecourt lamps.
        for(int x=-3;x<=3;x++) put(x,0,HALF+1,SMOOTH_QUARTZ);
        for(int s:new int[]{-1,1}) for(int z:new int[]{HALF+2,HALF+4}) { put(s*8,1,z,QUARTZ_PILLAR); put(s*8,2,z,SEA_LANTERN); }
    }
}
