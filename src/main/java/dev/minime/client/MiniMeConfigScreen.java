package dev.minime.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import dev.minime.MiniMeSyncPayload;
import dev.minime.Pose;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class MiniMeConfigScreen extends Screen {
    private final MiniMeConfig config = MiniMeClient.config;
    private float turn = 25; // Drehung der Vorschau in Grad
    private EditBox name;

    public MiniMeConfigScreen() {
        super(Component.literal("MiniMe Cosmetics"));
    }

    @Override
    protected void init() {
        int x = width / 2 + 5;
        int w = 150;
        int y = height / 2 - 84;

        name = new EditBox(font, x, y, w, 20, Component.literal("Username"));
        name.setMaxLength(16);
        name.setValue(config.username);
        addRenderableWidget(name);

        addRenderableWidget(Button.builder(Component.literal("Skin laden"), b -> loadSkin())
                .bounds(x, y + 24, w, 20).build());

        addRenderableWidget(Button.builder(poseText(), b -> {
            config.poseId = Pose.byId(config.poseId + 1).ordinal();
            b.setMessage(poseText());
            changed();
        }).bounds(x, y + 48, w, 20).build());

        addRenderableWidget(new ScaleSlider(x, y + 72, w));

        addRenderableWidget(Button.builder(toggleText("Mini", config.enabled), b -> {
            config.enabled = !config.enabled;
            b.setMessage(toggleText("Mini", config.enabled));
            changed();
        }).bounds(x, y + 96, w, 20).build());

        addRenderableWidget(Button.builder(toggleText("Tricks", config.tricks), b -> {
            config.tricks = !config.tricks;
            b.setMessage(toggleText("Tricks", config.tricks));
            changed();
        }).bounds(x, y + 120, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Zufälligen Trick spielen"), b -> {
            if (minecraft.player != null) Tricks.request(minecraft.player.getUUID());
        }).bounds(x, y + 144, w, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
                .bounds(x, y + 172, w, 20).build());
    }

    private void loadSkin() {
        String value = name.getValue().trim();
        if (!MiniMeSyncPayload.validName(value)) return;
        config.username = value;
        SkinManager.reload(value);
        changed();
    }

    private Component poseText() {
        return Component.literal("Pose: " + Pose.byId(config.poseId).label);
    }

    private static Component toggleText(String label, boolean on) {
        return Component.literal(label + ": " + (on ? "AN" : "AUS"));
    }

    private void changed() {
        config.save();
        MiniMeClient.sync();
    }

    @Override
    public void removed() {
        changed();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.x() < width / 2.0) {
            turn += (float) dx * 1.5f;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, height / 2 - 105, 0xFFFFFFFF);
        graphics.centeredText(font, Component.literal("Ziehen zum Drehen"), width / 2 - 85,
                height / 2 + 100, 0xFFAAAAAA);
        if (minecraft.player != null) preview(graphics, minecraft.player, partialTick);
    }

    @SuppressWarnings("unchecked")
    private void preview(GuiGraphicsExtractor graphics, LivingEntity entity, float partialTick) {
        EntityRenderer<? super LivingEntity, ?> renderer = (EntityRenderer<? super LivingEntity, ?>)
                (Object) minecraft.getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, partialTick);
        state.lightCoords = 15728880; // volle Helligkeit
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180 + turn;
            living.yRot = 0;
            living.xRot = 0;
        }
        int x1 = width / 2 - 10;
        int top = height / 2 - 90;
        graphics.entity(state, 55, new Vector3f(0, state.boundingBoxHeight / 2 + 0.25f, 0),
                new Quaternionf().rotateZ((float) Math.PI), null,
                x1 - 150, top, x1, top + 185);
    }

    private class ScaleSlider extends AbstractSliderButton {
        ScaleSlider(int x, int y, int w) {
            super(x, y, w, 20, Component.empty(), (config.scale - 0.20) / 0.30);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(String.format("Größe: %.2fx", config.scale)));
        }

        @Override
        protected void applyValue() {
            config.scale = (float) (0.20 + value * 0.30);
        }
    }
}
