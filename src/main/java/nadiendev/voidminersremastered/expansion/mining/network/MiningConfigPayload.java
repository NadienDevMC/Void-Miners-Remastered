package nadiendev.voidminersremastered.expansion.mining.network;

import io.netty.buffer.ByteBuf;
import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.mining.MiningConfig;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server -> client copy of voidminers-mining.json5 (Yield Oracle, JEI, tooltips). */
public record MiningConfigPayload(String json) implements CustomPacketPayload {
    public static final Type<MiningConfigPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VoidMinersRemastered.MODID, "mining_config_sync"));

    public static final StreamCodec<ByteBuf, MiningConfigPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(1 << 20), MiningConfigPayload::json,
            MiningConfigPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MiningConfigPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> MiningConfig.applyJson(payload.json()));
    }
}
