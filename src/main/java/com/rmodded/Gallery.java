package com.rmodded;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Explicit singleplayer flat-world showroom; never changes normal generation. */
@EventBusSubscriber(modid=RModded.MODID)
public final class Gallery {
    private Gallery() {}
    private static final Map<MinecraftServer,ArrayDeque<Runnable>> JOBS=new WeakHashMap<>();
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("remmy_gallery")
            .requires(source->source.hasPermission(2))
            .then(Commands.literal("visit").then(Commands.argument("exhibit",StringArgumentType.word())
                .suggests((context,builder)->{
                    for(String name:destinations(0,-64).keySet())if(name.startsWith(builder.getRemainingLowerCase()))builder.suggest(name);
                    return builder.buildFuture();
                }).executes(context->visit(context.getSource(),StringArgumentType.getString(context,"exhibit")))))
            .executes(context->{
                var source=context.getSource();
                var level=source.getLevel();
                var server=source.getServer();
                if(server.isDedicatedServer() || !(level.getChunkSource().getGenerator() instanceof FlatLevelSource)) {
                    source.sendFailure(Component.literal("Use a fresh singleplayer Superflat world with cheats enabled.")); return 0;
                }
                if(JOBS.containsKey(server)) { source.sendFailure(Component.literal("Gallery is already building.")); return 0; }
                int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0)-1;
                var marker=new BlockPos(0,y+1,0);
                if(level.getBlockState(marker).is(Blocks.LODESTONE) || level.getBlockState(marker.below()).is(Blocks.LODESTONE)) {
                    source.sendFailure(Component.literal("Gallery already generated in this world. Create a new flat world to preview a new revision.")); return 0;
                }
                var jobs=new ArrayDeque<Runnable>();
                for(int i=0;i<4;i++) {
                    int x=64+i*102;
                    queue(level,jobs,com.rmodded.towns.TownsModule.preview(new BlockPos(x,y,64),i,i*32));
                    queue(level,jobs,com.rmodded.military.MilitaryModule.preview(new BlockPos(64+i*38,y,134),false,((long)i<<8)+16));
                }
                queue(level,jobs,com.rmodded.military.MilitaryModule.preview(new BlockPos(216,y,134),true,16));
                queue(level,jobs,com.rmodded.volcano.VolcanoModule.preview(new BlockPos(477,Math.max(y,level.getMinBuildHeight()+12),64)));
                queue(level,jobs,com.rmodded.military.MilitaryModule.previewHeadquarters(new BlockPos(270,y,150),16));
                queue(level,jobs,com.rmodded.guide.GuideModule.previewLaboratory(new BlockPos(270,Math.max(y,level.getMinBuildHeight()+8),360),0x1ab0L<<2));
                int casinoY=Math.max(y,level.getMinBuildHeight()+8);
                queue(level,jobs,com.rmodded.casino.CasinoModule.preview(new BlockPos(270,casinoY,270),16));
                for(var exhibit:com.rmodded.bosses.BossGallery.exhibits(y,level.getMinBuildHeight())) {
                    var c=exhibit.center();
                    switch(exhibit.surround()) {
                        case CUTAWAY -> queuePad(level,jobs,c,exhibit.piece().getBoundingBox(),false);
                        case WATER -> queueBasin(level,jobs,c);
                        case NONE -> queuePad(level,jobs,c,exhibit.piece().getBoundingBox(),true);
                    }
                    queue(level,jobs,exhibit.piece());
                }
                jobs.add(()->{level.setBlock(marker,Blocks.LODESTONE.defaultBlockState(),3);
                    source.sendSuccess(()->Component.literal("Gallery ready! Towns: x64,166,268,370 z64. Camps: x64,102,140,178 z134. Fort: 216,134. HQ: 270,150. Volcano: 477,64. Ground Y: "+y+". Legends rows x90,235,380 at z540,685,830; casino x270 z270; laboratory x270 z360. Use /remmy_gallery visit <exhibit> in Creative or Spectator; see docs/GALLERY.md."),false);});
                JOBS.put(server,jobs);
                source.sendSuccess(()->Component.literal("Building the gallery in small batches. Stay in this world until the ready message."),false);
                return 1;
            }));
    }
    // Read-only navigation; all dungeon centers come from the same production
    // exhibit registry used by the builder. Keep normal worlds untouched.
    static Map<String,BlockPos> destinations(int ground,int minY) {
        var result=new LinkedHashMap<String,BlockPos>();
        result.put("start",new BlockPos(0,ground,0));
        for(int i=0;i<4;i++){
            result.put("town_"+(i+1),new BlockPos(64+i*102,ground,64));
            result.put("camp_"+(i+1),new BlockPos(64+i*38,ground,134));
        }
        result.put("fort",new BlockPos(216,ground,134));
        result.put("hq",new BlockPos(270,ground,150));
        result.put("volcano",new BlockPos(477,ground,64));
        result.put("casino",new BlockPos(270,ground,270));
        result.put("laboratory",new BlockPos(270,ground,360));
        for(var exhibit:com.rmodded.bosses.BossGallery.exhibits(ground,minY))
            result.put(exhibit.name().toLowerCase(java.util.Locale.ROOT).replace(' ','_'),exhibit.center());
        return result;
    }
    private static int visit(CommandSourceStack source,String name) throws CommandSyntaxException {
        var level=source.getLevel();
        var server=source.getServer();
        if(server.isDedicatedServer() || !(level.getChunkSource().getGenerator() instanceof FlatLevelSource) || JOBS.containsKey(server)){
            source.sendFailure(Component.literal("Finish generating a singleplayer Superflat gallery first."));return 0;
        }
        int top=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0)-1;
        if(!level.getBlockState(new BlockPos(0,top,0)).is(Blocks.LODESTONE)){
            source.sendFailure(Component.literal("No completed REMMY gallery found."));return 0;
        }
        var player=source.getPlayerOrException();
        if(!player.isCreative()&&!player.isSpectator()){
            source.sendFailure(Component.literal("Switch to Creative or Spectator to visit exhibits safely."));return 0;
        }
        var target=destinations(top-1,level.getMinBuildHeight()).get(name);
        if(target==null){source.sendFailure(Component.literal("Unknown exhibit. Use Tab to list the exhibit names."));return 0;}
        int y=Math.min(level.getMaxBuildHeight()-2,Math.max(target.getY()+6,
            level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,target.getX(),target.getZ())+6));
        player.teleportTo(target.getX()+0.5,y,target.getZ()+0.5);
        source.sendSuccess(()->Component.literal("Gallery: "+name.replace('_',' ')+" — fly down to inspect."),false);
        return 1;
    }
    /** Raised cross-section: a grass surface above the real underground shell and shaft,
     * so the default 4-layer flat preset can display it without losing blocks below minY. */
    private static void queuePad(ServerLevel level,ArrayDeque<Runnable> jobs,BlockPos c,BoundingBox b,boolean solid) {
        for(int cx=b.minX()>>4;cx<=b.maxX()>>4;cx++) for(int cz=b.minZ()>>4;cz<=b.maxZ()>>4;cz++) {
            var chunk=new ChunkPos(cx,cz);
            jobs.add(()->{
                level.getChunk(chunk.x,chunk.z);
                for(int x=Math.max(b.minX(),chunk.getMinBlockX());x<=Math.min(b.maxX(),chunk.getMaxBlockX());x++)
                    for(int z=Math.max(b.minZ(),chunk.getMinBlockZ());z<=Math.min(b.maxZ(),chunk.getMaxBlockZ());z++)
                        {
                        if(solid) for(int y=level.getMinBuildHeight()+1;y<c.getY();y++) {
                            var at=new BlockPos(x,y,z); if(level.isEmptyBlock(at)) level.setBlock(at,Blocks.STONE.defaultBlockState(),2);
                        }
                        level.setBlock(new BlockPos(x,c.getY(),z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                    }
            });
        }
    }
    /** Display-only basin. Complete its perimeter and floor before filling it. */
    private static void queueBasin(ServerLevel level,ArrayDeque<Runnable> jobs,BlockPos c) {
        int r=46;
        for(int pass=0;pass<2;pass++) {
            final boolean fill=pass==1;
            for(int cx=(c.getX()-r)>>4;cx<=(c.getX()+r)>>4;cx++)
                for(int cz=(c.getZ()-r)>>4;cz<=(c.getZ()+r)>>4;cz++) {
                    var chunk=new ChunkPos(cx,cz);
                    jobs.add(()->{
                        level.getChunk(chunk.x,chunk.z);
                        for(int x=Math.max(c.getX()-r,chunk.getMinBlockX());x<=Math.min(c.getX()+r,chunk.getMaxBlockX());x++)
                            for(int z=Math.max(c.getZ()-r,chunk.getMinBlockZ());z<=Math.min(c.getZ()+r,chunk.getMaxBlockZ());z++) {
                                boolean edge=Math.abs(x-c.getX())==r || Math.abs(z-c.getZ())==r;
                                if(!fill) {
                                    level.setBlock(new BlockPos(x,c.getY()-7,z),Blocks.STONE_BRICKS.defaultBlockState(),2);
                                    if(edge) for(int dy=-6;dy<=0;dy++) level.setBlock(new BlockPos(x,c.getY()+dy,z),Blocks.STONE_BRICKS.defaultBlockState(),2);
                                } else if(!edge) for(int dy=-6;dy<=0;dy++) level.setBlock(new BlockPos(x,c.getY()+dy,z),Blocks.WATER.defaultBlockState(),2);
                            }
                    });
                }
        }
    }
    private static void queue(ServerLevel level,ArrayDeque<Runnable> jobs,StructurePiece piece) {
        var bounds=piece.getBoundingBox();
        for(int x=bounds.minX()>>4;x<=bounds.maxX()>>4;x++) for(int z=bounds.minZ()>>4;z<=bounds.maxZ()>>4;z++) {
            var chunk=new ChunkPos(x,z);
            jobs.add(()->{
                level.getChunk(chunk.x,chunk.z);
                var clip=new BoundingBox(chunk.getMinBlockX(),level.getMinBuildHeight(),chunk.getMinBlockZ(),chunk.getMaxBlockX(),level.getMaxBuildHeight()-1,chunk.getMaxBlockZ());
                piece.postProcess(level,level.structureManager(),level.getChunkSource().getGenerator(),level.random,clip,chunk,BlockPos.ZERO);
            });
        }
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        var jobs=JOBS.get(event.getServer());
        if(jobs==null) return;
        if(jobs.isEmpty()) { JOBS.remove(event.getServer()); return; }
        jobs.removeFirst().run();
    }
}
