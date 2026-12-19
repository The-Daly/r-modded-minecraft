package com.rmodded.casino;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Felt table view. Cards slide from the shoe and flip at their destinations. */
final class BlackjackScreen extends Screen {
    private BlackjackView state;
    private final List<Flight> flights=new ArrayList<>();
    private long received;
    private long revealAt;
    private record Flight(boolean dealer,int hand,int index,long start) {}

    private BlackjackScreen(BlackjackView state) {
        super(Component.literal("Ender Blackjack"));
        update(state);
    }
    static void accept(BlackjackView state) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.screen instanceof BlackjackScreen screen) screen.update(state);
        else mc.setScreen(new BlackjackScreen(state));
    }
    private void update(BlackjackView next) {
        long now=System.currentTimeMillis();
        List<String> oldDealer=state==null?List.of():cards(state.dealer());
        List<List<String>> oldHands=state==null?List.of():hands(state.hands());
        List<String> nextDealer=cards(next.dealer());
        List<List<String>> nextHands=hands(next.hands());
        if(state!=null&&!state.reveal()&&next.reveal()) revealAt=now;
        int seq=0;
        // The opening deal alternates player, dealer, player, dealer.
        if(state==null && !nextHands.isEmpty()) {
            for(int i=0;i<Math.max(nextDealer.size(),nextHands.getFirst().size());i++) {
                if(i<nextHands.getFirst().size()) flights.add(new Flight(false,0,i,now+seq++*180L));
                if(i<nextDealer.size()) flights.add(new Flight(true,0,i,now+seq++*180L));
            }
        } else {
            for(int i=oldDealer.size();i<nextDealer.size();i++) flights.add(new Flight(true,0,i,now+seq++*180L));
        }
        for(int h=0;h<nextHands.size();h++) {
            int before=h<oldHands.size()?oldHands.get(h).size():0;
            if(state==null && h==0)continue;
            for(int i=before;i<nextHands.get(h).size();i++) flights.add(new Flight(false,h,i,now+seq++*180L));
        }
        state=next;received=now;
        if(minecraft!=null) rebuildWidgets();
    }
    private static List<String> cards(String value) { return value.isEmpty()?List.of():List.of(value.split(",")); }
    private static List<List<String>> hands(String value) {
        var result=new ArrayList<List<String>>();
        if(!value.isEmpty()) for(String hand:value.split("\\|")) result.add(cards(hand));
        return result;
    }
    @Override protected void init() { rebuildWidgets(); }
    @Override protected void rebuildWidgets() {
        clearWidgets();
        int y=height-38;
        if(!state.reveal()) {
            action("Hit","hit",width/2-180,y,72);
            action("Stand","stand",width/2-100,y,72);
            action("Double","double",width/2-20,y,72);
            action("Split","split",width/2+60,y,72);
        } else action("New round","bet",width/2+45,y,85);
        addRenderableWidget(Button.builder(Component.literal("Close"),b->onClose()).bounds(width/2+140,y,72,20).build());
    }
    private void action(String label,String command,int x,int y,int w) {
        addRenderableWidget(Button.builder(Component.literal(label),b->{
            if(minecraft!=null && minecraft.player!=null) minecraft.player.connection.sendCommand("casino "+command);
        }).bounds(x,y,w,20).build());
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void render(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
        g.fill(0,0,width,height,0xD9141015);
        int left=width/2-220,top=Math.max(30,height/2-135),right=width/2+220,bottom=Math.min(height-58,top+270);
        g.fill(left,top,right,bottom,0xFF5B3125);
        g.fill(left+8,top+8,right-8,bottom-8,0xFF124D3E);
        g.drawCenteredString(font,"ENDER BLACKJACK",width/2,top+14,0xFFE7C675);
        g.drawCenteredString(font,state.reveal()?"Dealer reveals":"Dealer · one card hidden",width/2,top+33,0xFFF2E8D9);
        List<String> dealer=cards(state.dealer());
        for(int i=0;i<dealer.size();i++) drawCard(g,dealer.get(i),true,0,i,!state.reveal()&&i==1,
            width/2-((dealer.size()-1)*23)+i*46,top+54);
        List<List<String>> hands=hands(state.hands());
        for(int h=0;h<hands.size();h++) {
            int y=top+143+h*65;
            int labelColor=h==state.active()?0xFFFFD471:0xFFDDD2BE;
            g.drawCenteredString(font,"Hand "+(h+1),width/2,y-15,labelColor);
            var hand=hands.get(h);
            for(int i=0;i<hand.size();i++) drawCard(g,hand.get(i),false,h,i,false,
                width/2-((hand.size()-1)*23)+i*46,y);
        }
        if(state.natural()&&state.reveal()) g.drawCenteredString(font,"BLACKJACK!",width/2,bottom-18,0xFFFFD471);
        super.render(g,mouseX,mouseY,partialTick);
    }
    private void drawCard(GuiGraphics g,String card,boolean dealer,int hand,int index,boolean hidden,int targetX,int targetY) {
        long now=System.currentTimeMillis();
        Flight flight=null;
        for(Flight f:flights) if(f.dealer()==dealer&&f.hand()==hand&&f.index()==index) { flight=f; break; }
        float progress=flight==null?1:Math.max(0,Math.min(1,(now-flight.start())/460F));
        boolean revealing=dealer&&index==1&&state.reveal()&&revealAt>0&&now-revealAt<320;
        if(revealing)
            progress=.78F+Math.max(0,now-revealAt)/320F*.22F;
        float eased=revealing?1:1-(1-progress)*(1-progress);
        int shoeX=width/2+171,shoeY=Math.max(30,height/2-135)+63;
        int x=Math.round(shoeX+(targetX-shoeX)*eased),y=Math.round(shoeY+(targetY-shoeY)*eased);
        float flip=progress<0.78F?0:(progress-0.78F)/0.22F;
        int half=Math.max(2,Math.round(17*Math.abs((float)Math.cos(flip*Math.PI))));
        boolean face=progress>=0.89F&&!hidden;
        g.fill(x-half-2,y-24,x+half+2,y+24,0xFFCCA971);
        g.fill(x-half,y-22,x+half,y+22,face?0xFFF5F0E2:0xFF273964);
        if(face && half>11) {
            int color=card.endsWith("♥")||card.endsWith("♦")?0xFFB72C36:0xFF20252B;
            g.drawCenteredString(font,card,x,y-4,color);
        } else if(!face && half>11) g.drawCenteredString(font,"✦",x,y-4,0xFFDCCB92);
    }
}
