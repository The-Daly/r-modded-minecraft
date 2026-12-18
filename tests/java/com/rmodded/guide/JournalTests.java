package com.rmodded.guide;

import com.rmodded.RModded;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class JournalTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void recoveredJournals(GameTestHelper h) {
        check(h, "archive", "The Carbon Copy", 0.55);
        check(h, "field_supplies", "Return to Sender", 0.20);
        check(h, "orchard", "The Gym Key", 0.35);
        h.succeed();
    }

    private static void check(GameTestHelper h, String site, String title, double chance) {
        var level = h.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .create(LootContextParamSets.CHEST);
        var key = ResourceKey.create(Registries.LOOT_TABLE, RModded.id("chests/" + site));
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var random = RandomSource.create(17026);
        int hits = 0;
        for (int i = 0; i < 512; i++) {
            var items = table.getRandomItems(params, random);
            int books = 0;
            for (var item : items) {
                if (!item.is(Items.WRITTEN_BOOK)) continue;
                books += item.getCount();
                var book = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
                h.assertTrue(book != null && book.title().raw().equals(title)
                    && !book.author().isBlank() && book.pages().size() == 2, "Wrong journal at " + site);
                for (var page : book.pages())
                    h.assertTrue(!page.raw().getString().isBlank(), "Blank journal page at " + site);
            }
            h.assertTrue(books <= 1 && items.size() > books, "Duplicate journal or missing supplies at " + site);
            hits += books;
        }
        h.assertTrue(Math.abs(hits / 512.0 - chance) < 0.09, "Unexpected journal frequency at " + site + ": " + hits);
    }
}
