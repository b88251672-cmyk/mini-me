package dev.minime.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Spielermodell mit eigener Pose. Ärmel, Hosen, Hut und Jacke hängen als Kinder an den Teilen. */
public class MiniModel extends EntityModel<MiniState> {
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public MiniModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        body = root.getChild("body");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    @Override
    public void setupAnim(MiniState s) {
        super.setupAnim(s); // setzt alle Teile zurück
        float t = s.time;
        float breathe = Mth.sin(t * 0.08f);

        head.yRot = Mth.sin(t * 0.031f) * 0.45f;
        head.xRot = Mth.sin(t * 0.047f) * 0.12f + s.inertia * 0.4f;
        body.xRot = breathe * 0.02f;
        rightArm.zRot = 0.08f + breathe * 0.04f;
        leftArm.zRot = -0.08f - breathe * 0.04f;

        float swing = Mth.cos(s.walkPos * 0.6662f) * s.walkSpeed * 0.5f;
        float dangle = Mth.sin(t * 0.12f) * 0.25f + s.inertia;

        switch (s.pose) {
            case HEAD, SHOULDER -> {
                legs(-Mth.HALF_PI + dangle * 0.5f, -Mth.HALF_PI - dangle * 0.5f, 0.15f);
                arms(-0.4f + swing * 0.3f, -0.4f - swing * 0.3f);
            }
            case RIGHT_ARM -> {
                arms(-1.3f, -1.3f);
                legs(-0.9f + s.inertia, -0.9f + s.inertia, 0.2f);
            }
            case PIGGYBACK -> {
                arms(-1.5f, -1.5f);
                legs(-0.9f + swing, -0.9f - swing, 0.45f);
            }
            case FOREARM -> {
                arms(swing * 0.3f, -swing * 0.3f);
                rightArm.zRot += 0.4f; // balancieren
                leftArm.zRot -= 0.4f;
            }
            case FLOATING -> {
                arms(dangle * 0.3f, -dangle * 0.3f);
                legs(dangle * 0.5f, -dangle * 0.3f, 0.05f);
            }
            case HEADSTAND -> {
                arms(0, 0);
                rightArm.zRot = 2.7f; // Hände stützen neben dem Kopf
                leftArm.zRot = -2.7f;
                legs(Mth.sin(t * 0.1f) * 0.3f, -Mth.sin(t * 0.1f) * 0.3f, 0.2f);
            }
            case MEDITATION -> {
                arms(-0.6f, -0.6f);
                legs(-Mth.HALF_PI, -Mth.HALF_PI, 0);
                rightLeg.yRot = -0.8f;
                leftLeg.yRot = 0.8f;
                head.yRot *= 0.2f;
                head.xRot = 0.15f;
            }
        }

        if (s.trick == Tricks.Trick.WAVE) {
            rightArm.xRot = 0;
            rightArm.zRot = 2.5f + Mth.sin(t * 0.8f) * 0.4f;
        } else if (s.trick == Tricks.Trick.CHEER) {
            rightArm.xRot = leftArm.xRot = -2.8f + Mth.sin(t * 0.9f) * 0.2f;
            rightArm.zRot = 0.3f;
            leftArm.zRot = -0.3f;
        }
    }

    private void arms(float right, float left) {
        rightArm.xRot = right;
        leftArm.xRot = left;
    }

    private void legs(float right, float left, float spread) {
        rightLeg.xRot = right;
        leftLeg.xRot = left;
        rightLeg.zRot = spread;
        leftLeg.zRot = -spread;
    }
}
