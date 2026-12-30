package dev.minime.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.blaze3d.platform.InputConstants;

import dev.minime.MiniMeSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;

public class MiniMeClient implements ClientModInitializer {
    public static MiniMeConfig config;
    private static final Map<UUID, MiniMeSyncPayload> OTHERS = new HashMap<>();

    @Override
    public void onInitializeClient() {
        config = MiniMeConfig.load();

        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new MiniMeLayer(avatar, context));
            }
        });

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("minime", "main"));
        KeyMapping open = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.minime.config", InputConstants.KEY_M, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                if (client.player != null) client.gui.setScreen(new MiniMeConfigScreen());
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(MiniMeSyncPayload.TYPE,
                (payload, context) -> OTHERS.put(payload.uuid(), payload));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(MiniMeClient::sync));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            OTHERS.clear();
            Tricks.clear();
        });
    }

    /** Eigene Einstellungen aus der Config, andere Spieler nur über den Sync. */
    public static MiniMeSyncPayload settingsFor(UUID id) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.player.getUUID().equals(id)) return own(id);
        return OTHERS.get(id);
    }

    private static MiniMeSyncPayload own(UUID id) {
        return new MiniMeSyncPayload(id, config.enabled, config.username, config.poseId,
                config.scale, config.tricks);
    }

    public static void sync() {
        Minecraft client = Minecraft.getInstance();
        // canSend ist auf Vanilla-Servern false, dann wird nichts geschickt
        if (client.player != null && ClientPlayNetworking.canSend(MiniMeSyncPayload.TYPE)) {
            ClientPlayNetworking.send(own(client.player.getUUID()));
        }
    }
}
