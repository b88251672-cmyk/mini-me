package dev.minime.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import dev.minime.MiniMeSyncPayload;
import dev.minime.Pose;
import net.fabricmc.loader.api.FabricLoader;

public class MiniMeConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("minime_cosmetics.json");

    public String username = "AgentSalami";
    public int poseId = 0;
    public float scale = 0.35f;
    public boolean enabled = true;
    public boolean tricks = true;

    public static MiniMeConfig load() {
        MiniMeConfig config = null;
        try {
            if (Files.exists(FILE)) config = GSON.fromJson(Files.readString(FILE), MiniMeConfig.class);
        } catch (IOException | RuntimeException e) {
            System.err.println("[MiniMe] Config nicht lesbar: " + e);
        }
        if (config == null) config = new MiniMeConfig();
        if (!MiniMeSyncPayload.validName(config.username)) config.username = "AgentSalami";
        config.poseId = Pose.byId(config.poseId).ordinal();
        config.scale = MiniMeSyncPayload.clampScale(config.scale);
        return config;
    }

    public void save() {
        try {
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[MiniMe] Config nicht speicherbar: " + e);
        }
    }
}
