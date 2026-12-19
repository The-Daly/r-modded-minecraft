package com.rmodded.casino;

import com.rmodded.RModded;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** A snapshot of the server's real blackjack cards. The client only animates them. */
public record BlackjackView(String dealer, String hands, int active, boolean reveal, boolean natural)
    implements CustomPacketPayload {
    public static final Type<BlackjackView> TYPE=new Type<>(RModded.id("blackjack_view"));
    public static final StreamCodec<ByteBuf,BlackjackView> CODEC=StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8,BlackjackView::dealer,
        ByteBufCodecs.STRING_UTF8,BlackjackView::hands,
        ByteBufCodecs.VAR_INT,BlackjackView::active,
        ByteBufCodecs.BOOL,BlackjackView::reveal,
        ByteBufCodecs.BOOL,BlackjackView::natural,
        BlackjackView::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE,CODEC,(message,context)->BlackjackScreen.accept(message));
    }
    static void send(net.minecraft.server.level.ServerPlayer player,Tables.Seat seat,boolean reveal) {
        var dealer=new StringBuilder();
        for(var card:seat.dealer) { if(!dealer.isEmpty()) dealer.append(','); dealer.append(card); }
        var hands=new java.util.StringJoiner("|");
        for(var hand:seat.hands) {
            var cards=new java.util.StringJoiner(",");
            for(var card:hand) cards.add(card.toString());
            hands.add(cards.toString());
        }
        boolean natural=seat.hands.size()==1 && Games.blackjack(seat.hands.getFirst());
        PacketDistributor.sendToPlayer(player,new BlackjackView(dealer.toString(),hands.toString(),seat.current,reveal,natural));
    }
}
