package dev.minime.client;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;

import dev.minime.MiniMeSyncPayload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Lädt Skins im Hintergrund. Alle Methoden werden vom Render-Thread aufgerufen. */
public final class SkinManager {
    public record Skin(Identifier texture, boolean slim) {}

    private static final Skin STEVE = new Skin(
            Identifier.withDefaultNamespace("textures/entity/player/wide/steve.png"), false);
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("minime").resolve("skins");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final Map<String, Skin> LOADED = new HashMap<>();
    private static final Map<String, Long> REQUESTED = new HashMap<>();

    private record Download(byte[] png, boolean slim) {}

    public static Skin get(String username) {
        if (!MiniMeSyncPayload.validName(username)) return STEVE;
        String key = username.toLowerCase(Locale.ROOT);
        Skin skin = LOADED.get(key);
        if (skin != null) return skin;
        request(key, false);
        return STEVE;
    }

    /** Button "Skin laden": neu von Mojang holen. */
    public static void reload(String username) {
        if (MiniMeSyncPayload.validName(username)) request(username.toLowerCase(Locale.ROOT), true);
    }

    private static void request(String key, boolean force) {
        long now = System.currentTimeMillis();
        Long last = REQUESTED.get(key);
        // höchstens ein Versuch pro Minute (bzw. alle 5 s beim Button)
        if (last != null && now - last < (force ? 5_000 : 60_000)) return;
        REQUESTED.put(key, now);
        CompletableFuture.supplyAsync(() -> fetch(key, force)).thenAccept(download -> {
            if (download != null) Minecraft.getInstance().execute(() -> register(key, download));
        });
    }

    private static Download fetch(String key, boolean force) {
        Path png = DIR.resolve(key + ".png");
        Path slimMarker = DIR.resolve(key + ".slim");
        try {
            if (!force && Files.exists(png)) return new Download(Files.readAllBytes(png), Files.exists(slimMarker));

            JsonObject profile = json("https://api.mojang.com/users/profiles/minecraft/" + key);
            JsonObject session = json("https://sessionserver.mojang.com/session/minecraft/profile/"
                    + profile.get("id").getAsString());
            for (JsonElement element : session.getAsJsonArray("properties")) {
                JsonObject property = element.getAsJsonObject();
                if (!property.get("name").getAsString().equals("textures")) continue;
                String decoded = new String(Base64.getDecoder().decode(property.get("value").getAsString()),
                        StandardCharsets.UTF_8);
                JsonObject skin = JsonParser.parseString(decoded).getAsJsonObject()
                        .getAsJsonObject("textures").getAsJsonObject("SKIN");
                boolean slim = skin.has("metadata")
                        && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
                URI url = URI.create(skin.get("url").getAsString().replace("http://", "https://"));
                if (!"textures.minecraft.net".equals(url.getHost())) return null;
                byte[] bytes = bytes(url);
                Files.createDirectories(DIR);
                Files.write(png, bytes);
                if (slim) Files.write(slimMarker, new byte[0]);
                else Files.deleteIfExists(slimMarker);
                return new Download(bytes, slim);
            }
        } catch (Exception e) {
            System.err.println("[MiniMe] Skin von " + key + " nicht geladen: " + e);
        }
        return null; // Steve bleibt
    }

    private static byte[] bytes(URI url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(15)).build();
        HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
        return response.body();
    }

    private static JsonObject json(String url) throws IOException, InterruptedException {
        return JsonParser.parseString(new String(bytes(URI.create(url)), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void register(String key, Download download) {
        try {
            NativeImage image = NativeImage.read(new ByteArrayInputStream(download.png));
            if (image.getWidth() != 64 || (image.getHeight() != 64 && image.getHeight() != 32)) {
                image.close();
                return;
            }
            if (image.getHeight() == 32) image = upgradeLegacy(image);
            Identifier id = Identifier.fromNamespaceAndPath("minime", "skins/" + key);
            Minecraft.getInstance().getTextureManager()
                    .register(id, new DynamicTexture(() -> "minime " + key, image));
            LOADED.put(key, new Skin(id, download.slim));
        } catch (IOException e) {
            System.err.println("[MiniMe] PNG defekt: " + e);
        }
    }

    /** Alte 64x32-Skins: linke Gliedmaßen aus den rechten spiegeln. */
    private static NativeImage upgradeLegacy(NativeImage old) {
        NativeImage out = new NativeImage(64, 64, true);
        for (int x = 0; x < 64; x++) {
            for (int y = 0; y < 32; y++) out.setPixel(x, y, old.getPixel(x, y));
        }
        old.close();
        mirrorLimb(out, 0, 16, 16, 48);
        mirrorLimb(out, 40, 16, 32, 48);
        return out;
    }

    private static void mirrorLimb(NativeImage img, int sx, int sy, int dx, int dy) {
        flip(img, sx + 4, sy, dx + 4, dy, 4, 4);       // oben
        flip(img, sx + 8, sy, dx + 8, dy, 4, 4);       // unten
        flip(img, sx + 8, sy + 4, dx, dy + 4, 4, 12);  // innen <-> außen
        flip(img, sx + 4, sy + 4, dx + 4, dy + 4, 4, 12);
        flip(img, sx, sy + 4, dx + 8, dy + 4, 4, 12);
        flip(img, sx + 12, sy + 4, dx + 12, dy + 4, 4, 12);
    }

    private static void flip(NativeImage img, int sx, int sy, int dx, int dy, int w, int h) {
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) img.setPixel(dx + w - 1 - x, dy + y, img.getPixel(sx + x, sy + y));
        }
    }
}
