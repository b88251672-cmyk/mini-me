package dev.minime.client;

import java.util.UUID;

import org.joml.Matrix4f;
import org.joml.Quaternionfc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.minime.MiniMeSyncPayload;
import dev.minime.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class MiniMeLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final MiniModel wide;
    private final MiniModel slim;

    public MiniMeLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent,
                       EntityRendererProvider.Context context) {
        super(parent);
        wide = new MiniModel(context.bakeLayer(ModelLayers.PLAYER));
        slim = new MiniModel(context.bakeLayer(ModelLayers.PLAYER_SLIM));
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light,
                       AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible || Minecraft.getInstance().level == null) return;
        Entity entity = Minecraft.getInstance().level.getEntity(state.id);
        if (!(entity instanceof Player player)) return;
        UUID id = player.getUUID();
        MiniMeSyncPayload settings = MiniMeClient.settingsFor(id);
        if (settings == null || !settings.enabled()) return;

        Tricks.Frame frame = Tricks.update(id, state.ageInTicks, settings.tricksEnabled());
        SkinManager.Skin skin = SkinManager.get(settings.username());

        MiniState mini = new MiniState();
        mini.pose = Pose.byId(settings.poseId());
        mini.trick = frame.trick();
        mini.trickProgress = frame.progress();
        mini.time = state.ageInTicks;
        mini.walkPos = state.walkAnimationPos;
        mini.walkSpeed = state.walkAnimationSpeed;
        Vec3 motion = player.getDeltaMovement();
        // beim Springen/Fallen und Sprinten schwingen Kopf und Beine nach
        mini.inertia = Mth.clamp((float) motion.y * 0.8f, -0.5f, 0.5f) + (player.isSprinting() ? 0.3f : 0);

        pose.pushPose();
        place(pose, state, mini, settings.scale(), skin.slim());
        renderColoredCutoutModel(skin.slim() ? slim : wide, skin.texture(), pose, collector, light, mini, -1, 1);
        pose.popPose();
    }

    /**
     * Koordinaten im Spielermodell: y zeigt nach unten, -z nach vorne, -x ist rechts.
     * Beim Mini liegen der Hals bei y=0 und die Füße bei y=1.5.
     */
    private void place(PoseStack pose, AvatarRenderState state, MiniState mini, float scale, boolean slimSkin) {
        PlayerModel parent = getParentModel();
        parent.setupAnim(state);
        float bob = Mth.sin(mini.time * 0.1f) / 16f;
        float crouch = state.isCrouching ? 3 / 16f : 0;
        float ref; // Höhe im Mini (in Pixeln), die auf dem Ankerpunkt liegt

        switch (mini.pose) {
            case HEAD -> {
                parent.head.translateAndRotate(pose);
                move(pose, 0, -8.5f, 0);
                ref = 14;
            }
            case RIGHT_ARM -> {
                parent.rightArm.translateAndRotate(pose);
                move(pose, slimSkin ? -0.5f : -1, 5, -2 - 2 * scale);
                ref = 8;
            }
            case SHOULDER -> {
                parent.body.translateAndRotate(pose);
                move(pose, 5.5f, 0, 0);
                ref = 14;
            }
            case PIGGYBACK -> {
                parent.body.translateAndRotate(pose);
                move(pose, 0, 3, 2 + 2 * scale);
                ref = 6;
            }
            case FOREARM -> {
                parent.leftArm.translateAndRotate(pose);
                move(pose, slimSkin ? 0.5f : 1, 7, -2);
                rotate(pose, Axis.XP.rotation(-parent.leftArm.xRot)); // Mini bleibt aufrecht
                ref = 24;
            }
            case FLOATING -> {
                pose.translate(-11 / 16f, -5 / 16f + bob + crouch, 0);
                ref = 8;
            }
            case HEADSTAND -> {
                parent.head.translateAndRotate(pose);
                move(pose, 0, -8.5f, 0);
                rotate(pose, Axis.ZP.rotationDegrees(180));
                ref = -8.5f;
            }
            case MEDITATION -> {
                pose.translate(11 / 16f, -6 / 16f - bob + crouch, 0);
                ref = 8;
            }
            default -> ref = 24;
        }

        float p = mini.trickProgress;
        if (mini.trick == Tricks.Trick.BACKFLIP || mini.trick == Tricks.Trick.SPIN) {
            float hop = Mth.sin(p * Mth.PI) * 0.4f;
            // beim Kopfstand ist die y-Achse gedreht
            pose.translate(0, mini.pose == Pose.HEADSTAND ? hop : -hop, 0);
        }

        pose.scale(scale, scale, scale);
        pose.translate(0, -ref / 16f, 0);
        if (mini.pose == Pose.RIGHT_ARM) rotate(pose, Axis.YP.rotationDegrees(180)); // Gesicht zum Arm

        if (mini.trick == Tricks.Trick.BACKFLIP || mini.trick == Tricks.Trick.SPIN) {
            float center = 8 / 16f; // Körpermitte
            pose.translate(0, center, 0);
            if (mini.trick == Tricks.Trick.BACKFLIP) rotate(pose, Axis.XP.rotationDegrees(-360 * p));
            else rotate(pose, Axis.YP.rotationDegrees(360 * p));
            pose.translate(0, -center, 0);
        }
    }

    // PoseStack.mulPose nimmt in 26.3 keine Quaternion, nur eine Matrix
    private static void rotate(PoseStack pose, Quaternionfc rotation) {
        pose.mulPose(new Matrix4f().rotation(rotation));
    }

    private static void move(PoseStack pose, float x, float y, float z) {
        pose.translate(x / 16f, y / 16f, z / 16f);
    }
}
