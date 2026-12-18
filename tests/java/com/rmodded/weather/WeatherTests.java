package com.rmodded.weather;

import net.minecraft.gametest.framework.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class WeatherTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void stormLimits(GameTestHelper h) {
        for(boolean boat:new boolean[]{true,false}) {
            var funnel=(boat?WeatherModule.SPOUT:WeatherModule.TWISTER).get().create(h.getLevel());
            h.assertTrue(!funnel.save(new net.minecraft.nbt.CompoundTag()),"Storm persisted");
            var v=Vec3.ZERO;
            double y=0;
            for(int i=0;i<600;i++) {
                v=Funnel.velocity(new Vec3(3,0,0),v,y,boat);
                y+=v.y;
                h.assertTrue(y<=(boat?2.5:9.1) && v.z>0,"Spin or lift out of bounds");
            }
            h.assertTrue(y>(boat?2:8),"Lift too weak");
            funnel.tickCount=600;
            funnel.tick();
            h.assertTrue(funnel.isRemoved(),"Storm did not expire");
        }
        h.succeed();
    }
}
