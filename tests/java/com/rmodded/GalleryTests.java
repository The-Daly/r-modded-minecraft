package com.rmodded;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class GalleryTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void galleryNavigationDestinations(GameTestHelper h) {
        int ground=-61,minY=-64;
        var locations=Gallery.destinations(ground,minY);
        h.assertTrue(locations.size()==23,"Gallery navigation lost an exhibit");
        h.assertTrue(locations.get("start").equals(new BlockPos(0,ground,0)),"Wrong start");
        h.assertTrue(locations.get("camp_4").equals(new BlockPos(178,ground,134)),"Wrong camp row");
        h.assertTrue(locations.get("hq").equals(new BlockPos(270,ground,150)),"Wrong HQ");
        for(var exhibit:com.rmodded.bosses.BossGallery.exhibits(ground,minY)){
            String key=exhibit.name().toLowerCase(java.util.Locale.ROOT).replace(' ','_');
            h.assertTrue(exhibit.center().equals(locations.get(key)),"Wrong navigation center: "+key);
        }
        h.assertTrue(locations.values().stream().distinct().count()==locations.size(),"Duplicate gallery locations");
        h.succeed();
    }
}
