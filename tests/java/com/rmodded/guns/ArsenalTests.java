package com.rmodded.guns;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import com.rmodded.RModded;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("rmodded")
@PrefixGameTestTemplate(false)
public class ArsenalTests {
    @GameTest(template="empty",templateNamespace="rmodded")
    public static void ammunition(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        p.setPos(h.absolutePos(BlockPos.ZERO).atY(95).getCenter());
        var gun=Arsenal.PISTOL.get();
        var hand=InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(gun));
        h.assertTrue(!gun.use(h.getLevel(),p,hand).getResult().consumesAction(),"Empty gun fired");
        p.getInventory().add(new ItemStack(Arsenal.ROUND.get(),2));
        gun.use(h.getLevel(),p,hand);
        h.assertTrue(p.getInventory().countItem(Arsenal.ROUND.get())==1,"Wrong round cost");
        h.assertTrue(p.getCooldowns().isOnCooldown(Arsenal.SNIPER.get()),"Swap bypassed cooldown");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void coverAndSmoke(GameTestHelper h) {
        var level=h.getLevel();
        var start=h.absolutePos(BlockPos.ZERO).atY(102);
        var end=start.south(6);
        // Deterministic firing lane: a solid floor and an air corridor (world-gen terrain can reach y=102),
        // with no other living entities that the nearest-hit ray could strike instead of the villager.
        for(var pos:BlockPos.betweenClosed(start.offset(-1,0,-1),end.offset(1,3,1)))
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
        for(var pos:BlockPos.betweenClosed(start.offset(-1,-1,-1),end.offset(1,-1,1)))
            level.setBlock(pos,Blocks.STONE.defaultBlockState(),2);
        var lane=new AABB(start.offset(-2,-1,-2).getCenter(),end.offset(2,4,2).getCenter());
        level.getEntitiesOfClass(LivingEntity.class,lane,e->!(e instanceof Player)).forEach(e->e.discard());
        var shooter=EntityType.ZOMBIE.create(level);
        shooter.setPos(start.getBottomCenter());
        var vendor=EntityType.VILLAGER.create(level);
        vendor.setPos(end.getBottomCenter());
        vendor.setNoAi(true);
        vendor.setNoGravity(true);
        vendor.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(vendor);
        var vendorPos=vendor.position();
        var gun=Arsenal.MUSKET.get();
        var direction=new Vec3(0,0,1);
        var wall=start.south(3).above();
        level.setBlock(wall,Blocks.STONE.defaultBlockState(),2);
        gun.fire(level,shooter,direction,null);
        h.assertTrue(vendor.getHealth()==vendor.getMaxHealth(),"Shot through wall");
        level.setBlock(wall,Blocks.AIR.defaultBlockState(),2);
        gun.fire(level,shooter,direction,h.makeMockPlayer(GameType.SURVIVAL));
        h.assertTrue(vendor.getHealth()==vendor.getMaxHealth(),"Patrol shot bystander");
        h.assertTrue(vendor.position().equals(vendorPos),"Target moved before open shot");
        gun.fire(level,shooter,direction,null);
        h.assertTrue(vendor.getHealth()<vendor.getMaxHealth(),"Open shot missed");
        var smoke=Arsenal.CHARGE.get().create(level);
        smoke.setItem(new ItemStack(Arsenal.SMOKE.get()));
        smoke.burst(vendor.position());
        h.assertTrue(vendor.hasEffect(MobEffects.BLINDNESS),"No smoke effect");
        var frag=Arsenal.CHARGE.get().create(level);
        level.setBlock(end.below(),Blocks.STONE.defaultBlockState(),2);
        frag.burst(vendor.position());
        h.assertTrue(level.getBlockState(end.below()).is(Blocks.STONE),"Terrain damage");
        vendor.discard();
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void fieldCrafting(GameTestHelper h) {
        h.assertTrue(h.getLevel().getServer().getAdvancements().get(RModded.id("field_workshop"))!=null,"Missing unlock");
        craft(h,Arsenal.ROUND.get(),12,"GIC");
        craft(h,Arsenal.BOWIE.get(),1,"  I"," I ","S  ");
        craft(h,Arsenal.BRASS.get(),1,"NNN","N N"," C ");
        craft(h,Arsenal.PISTOL.get(),1," II","SGC");
        craft(h,Arsenal.MUSKET.get(),1,"III","SGC","S  ");
        craft(h,Arsenal.SCATTER.get(),1,"  I","III","SGC");
        craft(h,Arsenal.SIDEARM.get(),1,"III"," CG"," I ");
        craft(h,Arsenal.RIFLE.get(),1,"III","ICG","S I");
        craft(h,Arsenal.SNIPER.get(),1," AT","III","SCG");
        craft(h,Arsenal.FRAG.get(),2," N ","IGI"," C ");
        craft(h,Arsenal.SMOKE.get(),3," P ","CGC"," P ");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void modernAmmunition(GameTestHelper h) {
        var p=h.makeMockPlayer(GameType.SURVIVAL);
        p.setPos(h.absolutePos(BlockPos.ZERO).atY(95).getCenter());
        var gun=Arsenal.GLOCK.get();
        var hand=InteractionHand.MAIN_HAND;
        var stack=new ItemStack(gun);
        p.setItemInHand(hand,stack);
        p.getInventory().add(new ItemStack(Arsenal.MEDIUM.get(),2));
        h.assertTrue(!gun.use(h.getLevel(),p,hand).getResult().consumesAction(),"Wrong ammunition accepted");
        h.assertTrue(stack.getDamageValue()==0,"Empty shot damaged item");
        p.getInventory().add(new ItemStack(Arsenal.LIGHT.get(),2));
        gun.use(h.getLevel(),p,hand);
        h.assertTrue(p.getInventory().countItem(Arsenal.LIGHT.get())==1,"Wrong light ammo consumption");
        h.assertTrue(p.getInventory().countItem(Arsenal.MEDIUM.get())==2,"Wrong tier consumed");
        h.assertTrue(stack.getDamageValue()==1,"Wrong durability cost");
        h.assertTrue(stack.getMaxDamage()==3000,"Wrong durability limit");
        h.assertTrue(gun.isValidRepairItem(stack,new ItemStack(Items.IRON_INGOT)),"Iron repair rejected");
        h.assertTrue(!gun.isValidRepairItem(stack,new ItemStack(Items.DIRT)),"Invalid repair accepted");
        h.assertTrue(p.getCooldowns().isOnCooldown(Arsenal.M60.get()),"Modern swap bypassed cooldown");
        h.assertTrue(Arsenal.GLOCK.get().power==2 && Arsenal.AK47.get().power==3 && Arsenal.M14.get().power==6,"Wrong damage tiers");
        h.succeed();
    }

    @GameTest(template="empty",templateNamespace="rmodded")
    public static void modernCrafting(GameTestHelper h) {
        var ids=java.util.List.of("glock","desert_eagle","ump45","ak74u","ak47","m16","m14","m249","m60","light_round","medium_round","heavy_round");
        var level=h.getLevel();
        for(var id:ids) {
            var recipe=level.getRecipeManager().byKey(RModded.id(id)).orElseThrow();
            var output=recipe.value().getResultItem(level.registryAccess());
            h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(output.getItem()).equals(RModded.id(id)),"Wrong recipe output: "+id);
            int count=id.equals("light_round")?16:id.equals("medium_round")?12:id.equals("heavy_round")?8:1;
            h.assertTrue(output.getCount()==count,"Wrong recipe yield: "+id);
        }
        h.succeed();
    }

    private static void craft(GameTestHelper h,net.minecraft.world.item.Item result,int count,String... rows) {
        var grid=new java.util.ArrayList<ItemStack>();
        for(var row:rows) for(char c:row.toCharArray()) grid.add(new ItemStack(switch(c) {
            case 'G' -> Items.GUNPOWDER;
            case 'I' -> Items.IRON_INGOT;
            case 'C' -> Items.COAL;
            case 'N' -> Items.IRON_NUGGET;
            case 'S' -> Items.STICK;
            case 'P' -> Items.PAPER;
            case 'A' -> Items.AMETHYST_SHARD;
            case 'T' -> Items.GLASS_PANE;
            default -> Items.AIR;
        }));
        var input=CraftingInput.of(3,rows.length,grid);
        var level=h.getLevel();
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
        var output=recipe.value().assemble(input,level.registryAccess());
        h.assertTrue(output.is(result) && output.getCount()==count,"Wrong result for "+result);
    }
}
