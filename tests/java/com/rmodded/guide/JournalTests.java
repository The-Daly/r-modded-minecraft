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
        check(h, "archive", 0.55,
            "The Carbon Copy", "The Fourth Drawer", "Corrected Minutes");
        check(h, "orchard", 0.35,
            "The Gym Key", "The White Ear", "Leave the Light On");
        check(h, "field_supplies", 0.2,
            "Return to Sender", "Two Kinds of Orders", "Quiet Count");
        check(h, "timber", 0.35,
            "The Second Knock", "Tracks in the Snow", "Sunday Plates");
        check(h, "forge", 0.4,
            "A Blue Plate", "Night Shift", "Invoice 81");
        check(h, "naval_armory", 0.5,
            "The Empty Berth", "Low Tide", "Last Ferry");
        h.succeed();
    }

    private static void check(GameTestHelper h, String site, double chance, String... titles) {
        var level = h.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .create(LootContextParamSets.CHEST);
        var key = ResourceKey.create(Registries.LOOT_TABLE, RModded.id("chests/" + site));
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var random = RandomSource.create(17026);
        var expected = java.util.Set.of(titles);
        var seen = new java.util.HashSet<String>();
        int hits = 0;
        for (int i = 0; i < 512; i++) {
            var items = table.getRandomItems(params, random);
            int books = 0;
            for (var item : items) {
                if (!item.is(Items.WRITTEN_BOOK)) continue;
                books += item.getCount();
                var book = item.get(DataComponents.WRITTEN_BOOK_CONTENT);
                h.assertTrue(book != null && expected.contains(book.title().raw())
                    && !book.author().isBlank() && book.pages().size() == 2, "Wrong journal at " + site);
                seen.add(book.title().raw());
                for (var page : book.pages())
                    h.assertTrue(!page.raw().getString().isBlank(), "Blank journal page at " + site);
            }
            h.assertTrue(books <= 1 && items.size() > books, "Duplicate journal or missing supplies at " + site);
            hits += books;
        }
        h.assertTrue(seen.equals(expected), "Missing journals at " + site + ": " + seen);
        h.assertTrue(Math.abs(hits / 512.0 - chance) < 0.09, "Unexpected journal frequency at " + site + ": " + hits);
    }
}
