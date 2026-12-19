package com.rmodded;

import java.util.ArrayDeque;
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
            .requires(source->source.hasPermission(2)).executes(context->{
                var source=context.getSource();
                var level=source.getLevel();
                var server=source.getServer();
                if(server.isDedicatedServer() || !(level.getChunkSource().getGenerator() instanceof FlatLevelSource)) {
                    source.sendFailure(Component.literal("Use a fresh singleplayer Superflat world with cheats enabled.")); return 0;
                }
                if(JOBS.containsKey(server)) { source.sendFailure(Component.literal("Gallery is already building.")); return 0; }
                int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0)-1;
                var marker=new BlockPos(0,y+1,0);
                if(level.getBlockState(marker).is(Blocks.LODESTONE)) {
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
                jobs.add(()->{level.setBlock(marker,Blocks.LODESTONE.defaultBlockState(),3);
                    source.sendSuccess(()->Component.literal("Gallery ready! Towns: x64,166,268,370 z64. Camps: x64,102,140,178 z134. Fort: 216,134. HQ: 270,150. Volcano: 477,64. Ground Y: "+y+". Laboratory x270 z360; fly to the raised entrance."),false);});
                JOBS.put(server,jobs);
                source.sendSuccess(()->Component.literal("Building the gallery in small batches. Stay in this world until the ready message."),false);
                return 1;
            }));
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
