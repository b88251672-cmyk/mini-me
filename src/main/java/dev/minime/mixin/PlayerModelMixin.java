package dev.minime.mixin;

import dev.minime.MiniMeSyncPayload;
import dev.minime.Pose;
import dev.minime.client.MiniMeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pose "Unterarm": der Spieler hält den linken Arm waagrecht. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void minime$holdArm(AvatarRenderState state, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || state.isInvisible) return;
        Entity entity = client.level.getEntity(state.id);
        if (entity == null) return;
        MiniMeSyncPayload settings = MiniMeClient.settingsFor(entity.getUUID());
        if (settings == null || !settings.enabled() || Pose.byId(settings.poseId()) != Pose.FOREARM) return;
        PlayerModel model = (PlayerModel) (Object) this;
        model.leftArm.xRot = -1.45f;
        model.leftArm.yRot = 0;
        model.leftArm.zRot = 0;
    }
}
