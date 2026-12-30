package dev.minime.client;

import dev.minime.Pose;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Alles, was das Mini-Modell zum Animieren braucht. Pro Frame neu erzeugt. */
public class MiniState extends LivingEntityRenderState {
    public Pose pose = Pose.HEAD;
    public Tricks.Trick trick;
    public float trickProgress;
    public float time;
    public float walkPos;
    public float walkSpeed;
    public float inertia;
}
