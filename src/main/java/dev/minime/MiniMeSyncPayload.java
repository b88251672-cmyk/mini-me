package dev.minime;

import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record MiniMeSyncPayload(UUID uuid, boolean enabled, String username, int poseId,
                                float scale, boolean tricksEnabled) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<MiniMeSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("minime", "sync"));

    public static final StreamCodec<FriendlyByteBuf, MiniMeSyncPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeUUID(p.uuid);
                buf.writeBoolean(p.enabled);
                buf.writeUtf(p.username, 16);
                buf.writeVarInt(p.poseId);
                buf.writeFloat(p.scale);
                buf.writeBoolean(p.tricksEnabled);
            },
            buf -> new MiniMeSyncPayload(buf.readUUID(), buf.readBoolean(), buf.readUtf(16),
                    buf.readVarInt(), buf.readFloat(), buf.readBoolean()));

    public static float clampScale(float s) {
        return Float.isFinite(s) ? Math.max(0.20f, Math.min(0.50f, s)) : 0.35f;
    }

    public static boolean validName(String name) {
        return name != null && name.matches("[A-Za-z0-9_]{1,16}");
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
