package net.wtworkshop.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.wtworkshop.station.StationMenu;

public record RenameToolPayload(int containerId, String name) implements CustomPacketPayload {
    public static final Type<RenameToolPayload> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath("wt_workshop","rename_tool"));
    public static final StreamCodec<RegistryFriendlyByteBuf,RenameToolPayload> CODEC=StreamCodec.composite(
        ByteBufCodecs.VAR_INT,RenameToolPayload::containerId,
        ByteBufCodecs.stringUtf8(128),RenameToolPayload::name,RenameToolPayload::new);
    @Override public Type<RenameToolPayload> type(){return TYPE;}
    public static void register(RegisterPayloadHandlersEvent event){
        event.registrar("1").playToServer(TYPE,CODEC,RenameToolPayload::handle);
    }
    private static void handle(RenameToolPayload payload,IPayloadContext context){
        context.enqueueWork(()->{
            var player=context.player();
            if(player.containerMenu instanceof StationMenu menu && menu.containerId==payload.containerId && menu.stillValid(player))
                menu.renameTool(payload.name);
        });
    }
}
