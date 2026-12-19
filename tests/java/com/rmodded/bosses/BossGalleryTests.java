package com.rmodded.bosses;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public final class BossGalleryTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void galleryFitsShallowFlatWorld(GameTestHelper h) {
        var sites=BossGallery.exhibits(-61,-64);
        h.assertTrue(sites.size()==9,"Missing Legends exhibit");
        var types=new java.util.HashSet<Class<?>>();
        for(var a:sites) {
            var bounds=a.piece().getBoundingBox();
            h.assertTrue(bounds.maxX()-bounds.minX()>=88 && bounds.maxZ()-bounds.minZ()>=88,"V4 estate radius missing: "+a.name());
            h.assertTrue(types.add(a.piece().getClass()),"Duplicated gallery piece");
            h.assertTrue(bounds.minY()>=-64 && bounds.maxY()<320,"Gallery would clip "+a.name());
            for(var b:sites) if(a!=b)
                h.assertTrue(!bounds.intersects(b.piece().getBoundingBox()),"Overlapping exhibits: "+a.name()+" / "+b.name());
        }
        h.assertTrue(sites.stream().filter(e->e.surround()==BossGallery.Surround.CUTAWAY).count()==2,"Underground exhibits need raised surfaces");
        h.assertTrue(sites.stream().filter(e->e.surround()==BossGallery.Surround.WATER).count()==1,"Ship needs water display");
        h.succeed();
    }
}
