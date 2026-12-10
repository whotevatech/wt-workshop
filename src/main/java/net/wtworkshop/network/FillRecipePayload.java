package net.wtworkshop.network;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.wtworkshop.station.RecipeFill;

/** Sent by the JEI/EMI "+" button: fill the open Tool Station or Part Builder from the player's inventory. */
public record FillRecipePayload(int containerId, boolean max, List<RecipeFill.Entry> entries) implements CustomPacketPayload {
    public static final Type<FillRecipePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("wt_workshop", "fill_recipe"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FillRecipePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, FillRecipePayload::containerId,
        ByteBufCodecs.BOOL, FillRecipePayload::max,
        RecipeFill.Entry.STREAM_CODEC.apply(ByteBufCodecs.list(RecipeFill.MAX_ENTRIES)), FillRecipePayload::entries,
        FillRecipePayload::new);

    @Override
    public Type<FillRecipePayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, FillRecipePayload::handle);
    }

    private static void handle(FillRecipePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            var menu = player.containerMenu;
            if (menu.containerId == payload.containerId() && menu.stillValid(player)) {
                RecipeFill.fill(player, menu, payload.entries(), payload.max());
            }
        });
    }
}
