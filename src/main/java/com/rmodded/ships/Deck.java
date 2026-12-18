package com.rmodded.ships;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

/** Deck inventory is separate from the vanilla ChestBoat hold, including in saved worlds. */
final class Deck {
    interface Vessel { Deck deck(); }
    static final int BENCH=6, OVEN=7, LIGHT=8, FLAG=9, GUN=10, ROD=11, ARMOR=12, BED=13, MAP=14;
    static final Item[] GEAR={Items.CHEST,Items.CHEST,Items.CHEST,Items.CHEST,Items.CHEST,Items.CHEST,
        Items.CRAFTING_TABLE,Items.FURNACE,Items.LANTERN,Items.WHITE_BANNER,Items.DISPENSER,
        Items.FISHING_ROD,Items.IRON_BLOCK,Items.RED_BED,Items.CARTOGRAPHY_TABLE};
    final Boat ship;
    final int first,limit;
    final Hold[] holds=new Hold[6];
    final Hold furnace;
    final SimpleContainerData heat=new SimpleContainerData(4);
    final NonNullList<ItemStack> installed=NonNullList.withSize(GEAR.length,ItemStack.EMPTY);
    private final EntityDataAccessor<Integer> flags;
    private final EntityDataAccessor<ItemStack> banner;
    private final Map<Player,Integer> selected=new WeakHashMap<>();
    private boolean released;
    long nextShot,nextMap;
    final Map<UUID,Long> votes=new HashMap<>();

    Deck(Boat ship,EntityDataAccessor<Integer> flags,EntityDataAccessor<ItemStack> banner) {
        this.ship=ship;
        this.flags=flags;
        this.banner=banner;
        first=ship instanceof Galleon?1:0;
        limit=first==1?6:2;
        furnace=new Hold(3,OVEN);
        for(int i=first;i<limit;i++) holds[i]=new Hold(27,i);
    }
    boolean has(int i) { return (ship.getEntityData().get(flags)&(1<<i))!=0; }
    ItemStack flag() { return ship.getEntityData().get(banner); }
    void sync() {
        int mask=first | (ship.getEntityData().get(flags)&0x00FF0000);
        for(int i=0;i<GEAR.length;i++) if(!installed.get(i).isEmpty()) mask|=1<<i;
        ship.getEntityData().set(flags,mask);
        ship.getEntityData().set(banner,installed.get(FLAG).copy());
    }
    double speed() { return 1.0-((ship.getEntityData().get(flags)>>>16)&255)/100.0; }
    void tick() {
        if(ship.level().isClientSide) return;
        if(has(OVEN)) Equipment.cook(this);
        if(ship.tickCount%20!=0) return;
        int used=0;
        for(int i=0;i<limit;i++) if(has(i)) {
            Container box=container(i);
            for(int k=0;k<27;k++) if(!box.getItem(k).isEmpty()) used++;
        }
        int penalty=Math.round(20F*used/(limit*27));
        ship.getEntityData().set(flags,(ship.getEntityData().get(flags)&65535)|(penalty<<16));
        Equipment.light(this);
    }
    Container container(int i) { return i<first?(Container)ship:holds[i]; }
    boolean near(Player p) { return ship.isAlive() && p.level()==ship.level() && ship.distanceToSqr(p)<64; }
    final class Hold extends SimpleContainer {
        final int index;
        int viewers;
        @Override public void setItem(int slot,ItemStack stack) {
            if(index==OVEN && slot==0 && !ItemStack.isSameItemSameComponents(getItem(slot),stack)) heat.set(2,0);
            super.setItem(slot,stack);
        }
        Hold(int size,int index) { super(size); this.index=index; }
        @Override public boolean stillValid(Player p) { return has(index) && near(p); }
        @Override public void startOpen(Player p) { viewers++; }
        @Override public void stopOpen(Player p) { viewers=Math.max(0,viewers-1); }
        @Override public boolean canPlaceItem(int slot,ItemStack stack) {
            return index!=OVEN || slot==0 || (slot==1 && stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING)>0);
        }
        CompoundTag save() { return ContainerHelper.saveAllItems(new CompoundTag(),getItems(),ship.registryAccess()); }
        void load(CompoundTag n) {
            clearContent();
            ContainerHelper.loadAllItems(n,getItems(),ship.registryAccess());
        }
    }
    void save(CompoundTag root) {
        var tag=ContainerHelper.saveAllItems(new CompoundTag(),installed,ship.registryAccess());
        for(int i=first;i<limit;i++) if(has(i)) tag.put("Chest"+i,holds[i].save());
        if(has(OVEN)) {
            tag.put("Furnace",furnace.save());
            for(int i=0;i<4;i++) tag.putInt("Heat"+i,heat.get(i));
        }
        tag.putLong("NextShot",nextShot);
        tag.putLong("NextMap",nextMap);
        root.put("RModdedDeck",tag);
    }
    void load(CompoundTag root) {
        var tag=root.getCompound("RModdedDeck");
        installed.clear();
        ContainerHelper.loadAllItems(tag,installed,ship.registryAccess());
        sync();
        for(int i=first;i<limit;i++) holds[i].load(tag.getCompound("Chest"+i));
        furnace.load(tag.getCompound("Furnace"));
        for(int i=0;i<4;i++) heat.set(i,tag.getInt("Heat"+i));
        nextShot=tag.getLong("NextShot");
        nextMap=tag.getLong("NextMap");
    }
    void release() {
        if(released || ship.level().isClientSide || !ship.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) return;
        released=true;
        for(int i=first;i<limit;i++) Containers.dropContents(ship.level(),ship,holds[i]);
        Containers.dropContents(ship.level(),ship,furnace);
        for(var stack:installed) if(!stack.isEmpty()) ship.spawnAtLocation(stack.copy());
        installed.clear();
        sync();
    }
    static void tell(Player player,String message) { player.displayClientMessage(Component.literal(message),true); }
    String label(int i) {
        if(i<6) return i<first?"Built-in hold":"Deck chest "+(i+1-first);
        return switch(i) {
            case GUN -> "Cannon"; case ROD -> "Fishing rig"; case ARMOR -> "Hull plating";
            default -> installed.get(i).getHoverName().getString();
        };
    }
    int fitting(ItemStack stack) {
        if(stack.is(Items.CHEST)) {
            for(int i=first;i<limit;i++) if(!has(i)) return i;
            return -2;
        }
        if(stack.is(ItemTags.BANNERS)) return FLAG;
        if(stack.is(ItemTags.BEDS)) return BED;
        for(int i=BENCH;i<GEAR.length;i++) if(stack.is(GEAR[i])) return i;
        return -1;
    }
    boolean install(Player p,ItemStack stack) {
        int i=fitting(stack);
        if(i<0 || has(i) || !stack.getOrDefault(net.minecraft.core.component.DataComponents.CONTAINER,net.minecraft.world.item.component.ItemContainerContents.EMPTY).equals(net.minecraft.world.item.component.ItemContainerContents.EMPTY)) return false;
        installed.set(i,stack.copyWithCount(1));
        stack.consume(1,p);
        sync();
        selected.put(p,i);
        tell(p,"Installed "+label(i));
        return true;
    }
    boolean remove(Player p,int i) {
        if(i<first || !has(i)) return false;
        if(i<limit && (!holds[i].isEmpty() || holds[i].viewers>0)) return false;
        if(i==OVEN && (!furnace.isEmpty() || furnace.viewers>0 || heat.get(0)>0)) return false;
        if(i==BED) votes.clear();
        p.getInventory().placeItemBackInInventory(installed.set(i,ItemStack.EMPTY));
        sync();
        selected.remove(p);
        return true;
    }
    Vec3 seat(int i) {
        if(first==0) return new Vec3(i==0?-0.4:0.4,0.34,-0.99);
        return new Vec3((i%2==0?-1:1)*0.83,0.42,new double[]{-1.03,-1.03,0,0,1.05,1.05}[i]);
    }
    InteractionResult target(Player p,InteractionHand hand) {
        if(p.isSecondaryUseActive() || !p.getItemInHand(hand).isEmpty() || !near(p)) return InteractionResult.PASS;
        float angle=(float)Math.toRadians(ship.getYRot());
        var start=p.getEyePosition().subtract(ship.position()).yRot(angle);
        var end=start.add(p.getLookAngle().yRot(angle).scale(p.entityInteractionRange()+1));
        double best=Double.MAX_VALUE;
        int index=-1;
        for(int i=0;i<limit;i++) if(has(i)) {
            var hit=net.minecraft.world.phys.AABB.ofSize(seat(i),0.6,0.6,0.6).clip(start,end);
            if(hit.isPresent() && start.distanceToSqr(hit.get())<best) {
                best=start.distanceToSqr(hit.get());
                index=i;
            }
        }
        if(index<0) return InteractionResult.PASS;
        if(!ship.level().isClientSide) open(p,index);
        return InteractionResult.sidedSuccess(ship.level().isClientSide);
    }
    void open(Player p,int i) {
        if(!has(i) || !near(p)) return;
        selected.put(p,i);
        var title=Component.literal(label(i));
        if(i<limit) p.openMenu(new SimpleMenuProvider((id,inv,user)->ChestMenu.threeRows(id,inv,container(i)),title));
        else if(i==BENCH) p.openMenu(new SimpleMenuProvider((id,inv,user)->
            new CraftingMenu(id,inv,ContainerLevelAccess.create(ship.level(),ship.blockPosition())) {
                @Override public boolean stillValid(Player player) { return near(player) && has(BENCH); }
            },title));
        else if(i==OVEN) p.openMenu(new SimpleMenuProvider((id,inv,user)->new FurnaceMenu(id,inv,furnace,heat),title));
        else if(i==BED) Equipment.rest(this,p);
        else tell(p,label(i)+" installed");
    }
    InteractionResult use(Player p,InteractionHand hand) {
        var held=p.getItemInHand(hand);
        if(!p.isSecondaryUseActive()) return InteractionResult.PASS;
        if(ship.level().isClientSide) return InteractionResult.SUCCESS;
        if(!near(p) || p.isSpectator()) return InteractionResult.FAIL;
        int current=selected.getOrDefault(p,0);
        if(held.is(Items.STICK)) {
            for(int k=1;k<=GEAR.length;k++) {
                int i=(current+k)%GEAR.length;
                if(has(i)) { selected.put(p,i); tell(p,"Selected "+label(i)); return InteractionResult.CONSUME; }
            }
            tell(p,"No equipment installed");
        } else if(held.is(ItemTags.AXES)) {
            if(!remove(p,current)) tell(p,"Select a removable, empty, closed fitting. Let furnaces cool.");
        } else if(held.is(Items.GUNPOWDER) && has(GUN)) Equipment.fire(this,p,held);
        else if(held.is(Items.MAP) && has(MAP)) Equipment.chart(this,p,held);
        else if(fitting(held)!=-1) {
            if(!install(p,held)) tell(p,"Already fitted, full, or contains stored items");
        } else if(has(current)) open(p,current);
        else tell(p,"Sneak-use a stick to select equipment");
        return InteractionResult.CONSUME;
    }
}
