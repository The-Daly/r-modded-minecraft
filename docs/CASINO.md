# Remy's Big Slot House: casino design

Requested by Sean on Dec 19, 2026. This feature lives on `feature/casino` and targets `develop`. It uses the More Creeps and Weirdos money item (`morecreeps:money`, "Revival Money") throughout. If that mod is missing, the casino doesn't take bets and says why.

## Money: the casino balance
Minecraft caps every item stack at 99, so money can't stack to 1,000. Instead every player has a **casino balance** with no cap, saved with the world.
- **Cashier windows** (lobby): deposit all money from your inventory, deposit one stack, withdraw 1, 10 or 64 at a time, view balance.
- Every bet comes from the balance. Winnings land in the **table tray**. *Collect winnings* moves the tray to your balance, and leaving the table collects automatically.
- A wager that is mid-round (blackjack, baccarat) is held in **escrow**. If the server stops or you disconnect mid-round, the escrow goes back to your balance, so nothing is lost or duplicated.
- **Comps (Claim reward):** every 1,000 wagered earns 10 Money (1%), which you claim at any table. This is like a real casino's player rewards.
- Chips and tokens are a planned follow-up, not part of this version.

## Table menu
Right-click a table or machine to sit down. The menu appears in chat as clickable buttons, and the server checks every click: you must be seated within 6 blocks of that table.

| Button | What it does |
|---|---|
| Place bet | Starts a round (spin, deal or roll) with your current wager |
| Increase / Decrease wager | Steps through the table's limit ladder |
| Repeat last bet | Same game, bet type and amount again |
| Double down / Split | Blackjack only, when the rules allow it |
| Hit / Stand | Blackjack |
| Bet type buttons | Red, black, dozen, number, big or small, banker or player, and so on |
| Collect winnings | Tray → balance |
| View balance | Balance, tray, comps |
| Claim reward | Comps → balance |
| Leave table | Collects the tray and ends the session |

Messages: **JACKPOT!**, **You won 500 Revival Money!**, **Insufficient funds.**, **Place your bet.**, **Betting is now closed.**, **Your winnings have been multiplied by 5!**, **Better luck next time.**, **Fortune favors you!**

## Games (real-casino rules and odds)
For a quick creative-world test, run `/give @s rmodded:casino_test_egg`, then right-click a clear patch of ground. The egg places a cashier, blackjack table and all five new slot games in a seven-block row. It only works in creative mode.

| Game | Real counterpart | Rules and payouts | House edge |
|---|---|---|---|
| Redstone Slots | 3-reel classic slot | 34 stops per reel including blanks. Three 7s pay 500×, three diamonds 100×, emeralds 50×, bells 20×, redstone or cherries 10×, two cherries 5×, one cherry 2× | 6.5% (93.5% return, verified exactly in tests) |
| Dragon Luck | Progressive slot (high-limit room) | 36 stops per reel. Three dragons win the progressive jackpot (starts at 1,000; 2% of every bet feeds it). Other lines pay up to 500× | 9.3% before the jackpot (90.7% return) |
| Neon Alley | Original 5×5 line slot | 19 paylines, 3+ matching symbols from the left, whole-reel expanding wilds | Balance under review |
| Storm Crown | Original 5×4 ways slot | 3+ matching reels from the left; coin symbols add a bonus at 4+ | Balance under review |
| Sugar Garden | Original 6×5 cluster slot | Five or more connected symbols win; up to three cascades | Balance under review |
| Gold Heist | Original 6×5 cluster slot | Connected groups, up to four cascades and a 2× gold square | Balance under review |
| Herbal Trail | Original 7×5 cluster slot | Connected groups, up to two cascades and a 4+ scatter bonus | Balance under review |
| Creeper Roulette | European roulette | Single zero, 37 pockets. Red/black/odd/even/low/high 1:1, dozens 2:1, straight number 35:1 | 2.70% |
| Ender Blackjack | Blackjack, single 52-card deck | The deck is shuffled per round and cards are drawn without replacement. Dealer stands on all 17s. Blackjack pays 3:2. Double on any two cards. Split matching ranks once. No insurance | Depends on the single-deck rules and player strategy |
| Diamond Dice | Sic Bo | Three dice. Big (11–17) and Small (4–10) pay 1:1 but lose to triples. Any triple 30:1. Chosen triple 180:1 | 2.78% (big/small) |
| Villager Fortune | Big Six money wheel (the jackpot wheel) | 54 segments: 24×1, 15×2, 7×5, 4×10, 2×20, Villager 40, Jackpot 40. Pays N:1 on the segment you back. Jackpot announces JACKPOT! | 11–24% depending on the segment |
| Bedrock Baccarat | Punto banco | Full third-card rules. Player 1:1, Banker 1:1 less 5% commission, Tie 8:1 (Player and Banker bets push on a tie) | Banker 1.06%, Player 1.24% |

**Limits:** main floor 1–100 per bet. High-limit room 50–2,000.

## The building
It is as rare as a stronghold (random spread, spacing 100 chunks) and stays away from towns. It's an above-ground, two-storey facility, not a single room:
- **Exterior:** taller brick and stone walls, framed glass bays, projecting quartz columns, an entrance portico, upper balcony, roof parapet, lit marquee, steps and a forecourt.
- **Ground floor:** an atrium with a working fountain at the centre, a cashier lobby, a slots hall (Redstone Slots and five original grid machines), a downstairs bar, and a blackjack pit, roulette area, baccarat area and dice area, all separated by walls and arches.
- **Upper floor** (stairs from the atrium): the **high-limit room** (Dragon Luck slots, high-limit blackjack, roulette and baccarat), the **Skyline Bar** and a mezzanine for the **Villager Fortune jackpot wheel** that overlooks the fountain.
- **Bars:** the downstairs and Skyline counters sell Casino Beer for 6, House Cocktails for 10, VIP Cocktails for 25, and Weed Joints for 20 Revival Money from the saved casino balance. Beer gives 10 seconds of nausea and 3 seconds of slowness when drunk. A joint has a 32-tick hand-to-mouth use pose with smoke particles, then gives 15 seconds of nausea and 5 seconds of slowness. The counters use the same server-side reach and balance checks as other stations.
- It is lit throughout. It doesn't count as a safe zone: night mobs can't spawn inside because the light level is high.

## Staff and the VIP lounge
The approved visual target for all five dancers is [this original character sheet](casino_dancers_art_direction.png). It sets the standard for distinct faces, hair, fabrics and jewelry. Their 256x256 game skins now sample this artwork. The sheet remains concept art, not a Minecraft skin atlas.

- **Bouncers:** two big suited bouncers stand outside the entrance.
- **Hostess:** in a red evening gown at the lobby reception desk. She greets you and tells you your balance. Her client model has a distinct fuller, clothed bodice silhouette. Her 256x256 skin samples the approved [red-dress character art](casino_hostess_art_direction.png).
- **VIP lounge:** a walled lounge on the upper east side with a lounge singer, booths, and a separate private dance room. The dance room has a wide entry arch, its own lit stage, velvet ropes and five adult dancers with distinct high-resolution skins.
- **Card hosts:** one on the main floor and one upstairs greet players near the card tables.
- **Slot cabinets:** Redstone Slots and Dragon Luck use modeled plinths, cabinets, recessed reel surrounds and thin gold trim.
- Staff spawn only at assigned casino posts, patrol a small area around each post, can't be hurt and never despawn. Celeste works reception, Mara the blackjack pit, Vesper roulette, Azure the upstairs bar and Ember the downstairs bar. The in-game renderer still uses the existing generic staff models; the named character rigs are being tested in the separate 3D viewer and are not yet integrated.

The hostess, dancers and card hosts are adult casino characters. The five base dancer skins are generated by `tools/dancer_skins.py`; `tools/concept_to_skins.py` maps the approved character art onto 256x256 textures using the standard 64x64 UV layout at four times the resolution. The result still needs an in-game visual check. Card host skins need an art pass. Their dialogue remains available as text, including blackjack action and bust lines. Voice clips are still needed. Any voice files added to the distributed mod must have rights that cover redistribution; the current build has no recorded speech.

All casino staff use original hierarchical NPC geometry rather than a player model. The hostess, dancers, lounge singer and card hosts have separate torso, chest, shoulders, jointed forearms, hands, legs and hair sections. This geometry pass omits skirt shapes. The torso uses half-unit slices to shape shoulders, waist and wider hips. Each chest contour is a 32 by 32 curved mesh on an independent animation pivot, with a slightly lower, fuller profile. The slimmer block legs were restored after the curved-leg test. The five dancers differ in chest depth, width, waist, hip width, skin and animation phase. Their chest mesh widths range from 72% to 114% of the base silhouette, and depths range from 2.3 to 5.5 model units. Walking drives restrained chest movement; dancers have a slower idle sway. The chest surfaces have dedicated UV areas for a dress texture. A separate browser test uses a softened, soldier-like head shape and wraps the approved outfit art across a curved torso; that test has not been applied to the Minecraft renderer. Bouncers use a broad-shouldered custom shape. Client appearance, clothing seams, animation and performance still need a visual pass in Minecraft.

## Not in this version (follow-ups)
Chips and tokens, integrated named staff rigs, recorded voice lines and casino music. Blackjack has an animated table screen; the other games still use chat menus.
