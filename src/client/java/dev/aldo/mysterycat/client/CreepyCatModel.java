package dev.aldo.mysterycat.client;

import dev.aldo.mysterycat.MysteryCatMod;
import dev.aldo.mysterycat.entity.CreepyCatEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.math.MathHelper;

/**
 * Biped cat: 2 legs, 2 arms, cat head with ears + snout, and a tail.
 *
 * Texture layout (64x64) - see tools/gen_textures.py:
 *   head (0,0)  ears (32,0)/(40,0)  snout (48,0)
 *   right leg (0,16)  body (16,16)  right arm (40,16)
 *   tail (0,32)  left leg (16,48)  left arm (32,48)
 */
public class CreepyCatModel extends EntityModel<CreepyCatRenderState> {
    public static final EntityModelLayer LAYER =
        new EntityModelLayer(MysteryCatMod.id("creepy_cat"), "main");

    private static final float PI = (float) Math.PI;

    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart tail;

    public CreepyCatModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.tail = root.getChild("tail");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();

        root.addChild("head", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.0f, -8.0f, -4.0f, 8.0f, 8.0f, 8.0f)       // head
                .uv(32, 0).cuboid(-4.0f, -11.0f, -1.0f, 3.0f, 3.0f, 1.0f)     // right ear
                .uv(40, 0).cuboid(1.0f, -11.0f, -1.0f, 3.0f, 3.0f, 1.0f)      // left ear
                .uv(48, 0).cuboid(-2.0f, -3.0f, -6.0f, 4.0f, 3.0f, 2.0f),     // snout
            ModelTransform.origin(0.0f, 0.0f, 0.0f));

        root.addChild("body", ModelPartBuilder.create()
                .uv(16, 16).cuboid(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f),
            ModelTransform.origin(0.0f, 0.0f, 0.0f));

        root.addChild("right_arm", ModelPartBuilder.create()
                .uv(40, 16).cuboid(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f),
            ModelTransform.origin(-5.0f, 2.0f, 0.0f));

        root.addChild("left_arm", ModelPartBuilder.create()
                .uv(32, 48).cuboid(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f),
            ModelTransform.origin(5.0f, 2.0f, 0.0f));

        root.addChild("right_leg", ModelPartBuilder.create()
                .uv(0, 16).cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f),
            ModelTransform.origin(-1.9f, 12.0f, 0.0f));

        root.addChild("left_leg", ModelPartBuilder.create()
                .uv(16, 48).cuboid(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f),
            ModelTransform.origin(1.9f, 12.0f, 0.0f));

        root.addChild("tail", ModelPartBuilder.create()
                .uv(0, 32).cuboid(-1.0f, -1.0f, 0.0f, 2.0f, 2.0f, 12.0f),
            ModelTransform.of(0.0f, 11.0f, 2.0f, 0.7f, 0.0f, 0.0f));

        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(CreepyCatRenderState state) {
        super.setAngles(state); // resets all parts to their default pose

        float swing = state.limbSwingAnimationProgress;
        float amp = state.limbSwingAmplitude;

        // head
        head.yaw = state.relativeHeadYaw * (PI / 180.0f);
        head.pitch = state.pitch * (PI / 180.0f);

        // two-legged walk
        rightLeg.pitch = MathHelper.cos(swing * 0.6662f) * 1.4f * amp;
        leftLeg.pitch = MathHelper.cos(swing * 0.6662f + PI) * 1.4f * amp;

        // tail wag
        tail.yaw = MathHelper.sin(state.age * 0.12f) * 0.35f;

        float t = state.actionTicks;

        switch (state.action) {
            case CreepyCatEntity.ACTION_REACH -> {
                // right hand reaching out, left hand hooked forward
                rightArm.pitch = -1.5f + MathHelper.sin(state.age * 0.6f) * 0.06f;
                rightArm.yaw = -0.1f;
                leftArm.pitch = -0.6f;
            }
            case CreepyCatEntity.ACTION_LIFT -> {
                // right hand lifts the creeper overhead, left arm cocks back
                float p = MathHelper.clamp(t / 28.0f, 0.0f, 1.0f);
                rightArm.pitch = MathHelper.lerp(p, -1.5f, -2.6f);
                rightArm.yaw = -0.15f;
                leftArm.pitch = MathHelper.lerp(p, -0.6f, 0.7f);
                leftArm.roll = -0.15f * p;
            }
            case CreepyCatEntity.ACTION_STRIKE -> {
                // right arm keeps holding, left arm punches forward
                rightArm.pitch = -2.6f;
                rightArm.yaw = -0.15f;
                leftArm.roll = -0.15f;
                if (t < 4.0f) {
                    leftArm.pitch = MathHelper.lerp(t / 4.0f, 0.7f, 1.0f);       // wind-up
                } else if (t < 8.0f) {
                    leftArm.pitch = MathHelper.lerp((t - 4.0f) / 4.0f, 1.0f, -1.9f); // punch
                } else {
                    leftArm.pitch = -1.9f;
                }
            }
            default -> {
                // normal arm swing
                rightArm.pitch = MathHelper.cos(swing * 0.6662f + PI) * 1.0f * amp;
                leftArm.pitch = MathHelper.cos(swing * 0.6662f) * 1.0f * amp;
            }
        }
    }
}
