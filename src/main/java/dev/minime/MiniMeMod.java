package dev.minime;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Server-Teil: verteilt die Einstellungen an andere Spieler mit dem Mod. */
public class MiniMeMod implements ModInitializer {
    private static final Map<UUID, MiniMeSyncPayload> STATES = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(MiniMeSyncPayload.TYPE, MiniMeSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(MiniMeSyncPayload.TYPE, MiniMeSyncPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(MiniMeSyncPayload.TYPE, (payload, context) -> {
            if (!MiniMeSyncPayload.validName(payload.username())) return;
            // UUID immer vom Server nehmen, nie dem Client glauben
            UUID id = context.player().getUUID();
            MiniMeSyncPayload clean = new MiniMeSyncPayload(id, payload.enabled(), payload.username(),
                    Pose.byId(payload.poseId()).ordinal(), MiniMeSyncPayload.clampScale(payload.scale()),
                    payload.tricksEnabled());
            STATES.put(id, clean);
            for (ServerPlayer other : PlayerLookup.all(context.server())) {
                if (!other.getUUID().equals(id) && ServerPlayNetworking.canSend(other, MiniMeSyncPayload.TYPE)) {
                    ServerPlayNetworking.send(other, clean);
                }
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.player, MiniMeSyncPayload.TYPE)) {
                STATES.values().forEach(sender::sendPacket);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUUID()));
    }
}
