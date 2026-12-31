package com.saitama.tsb.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Lam Trieu's extra cubes: hair for both forms, sash tails, shoulder fins and the droplet halo. */
public final class TideModel {
    private TideModel() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition calm = root.addOrReplaceChild("calm", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition wild = root.addOrReplaceChild("wild", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition tails = root.addOrReplaceChild("tails", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition fins = root.addOrReplaceChild("fins", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition halo = root.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0f, 1f, 5.2f));
        calm.addOrReplaceChild("cap_back", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4.25f, -3f, -1f, 8.5f, 6f, 2f),
                PartPose.offsetAndRotation(0f, -5.4f, 3.6f, 0f, 0f, 0f));
        calm.addOrReplaceChild("cap_top", CubeListBuilder.create().texOffs(0, 32)
                        .addBox(-4.25f, -0.5f, -3.5f, 8.5f, 1f, 7f),
                PartPose.offsetAndRotation(0f, -8.5f, 0.2f, 0f, 0f, 0f));
        calm.addOrReplaceChild("cap_part", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-2f, -0.6f, -3f, 4f, 1.2f, 6f),
                PartPose.offsetAndRotation(1.6f, -9.1f, 0f, 0f, 0f, 0.14f));
        calm.addOrReplaceChild("bun", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-2f, -2f, -2f, 4f, 4f, 4f),
                PartPose.offsetAndRotation(-3.3f, -10f, 1.4f, 0.3f, 0.5f, -0.35f));
        calm.addOrReplaceChild("bun_wrap", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f),
                PartPose.offsetAndRotation(-4.3f, -11f, 1f, 0.9f, -0.2f, 0.45f));
        calm.addOrReplaceChild("bun_loop", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-2.5f, -1f, -1.5f, 5f, 2f, 3f),
                PartPose.offsetAndRotation(-2.4f, -11.2f, 2.1f, -0.4f, 0.3f, -0.7f));
        calm.addOrReplaceChild("bun_knot", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1f, -1f, -1f, 2f, 2f, 2f),
                PartPose.offsetAndRotation(-3f, -12.3f, 1.6f, 0.5f, 0.7f, 0.3f));
        calm.addOrReplaceChild("tie", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-2.4f, -0.6f, -2.4f, 4.8f, 1.2f, 4.8f),
                PartPose.offsetAndRotation(-3f, -8.7f, 1.5f, 0.3f, 0.5f, -0.35f));
        calm.addOrReplaceChild("pin_long", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-5f, -0.3f, -0.3f, 10f, 0.6f, 0.6f),
                PartPose.offsetAndRotation(-3.3f, -10.6f, 1.2f, 0f, 0.3f, 0.55f));
        calm.addOrReplaceChild("pin_short", CubeListBuilder.create().texOffs(32, 16)
                        .addBox(-4f, -0.3f, -0.3f, 8f, 0.6f, 0.6f),
                PartPose.offsetAndRotation(-3.2f, -9.7f, 1.3f, 0f, -0.5f, -0.35f));
        calm.addOrReplaceChild("pin_bead", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-0.7f, -0.7f, -0.7f, 1.4f, 1.4f, 1.4f),
                PartPose.offsetAndRotation(-7.4f, -13f, 2.4f, 0f, 0f, 0f));
        calm.addOrReplaceChild("fringe_a", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1f, 0f, -0.5f, 2f, 4.6f, 1f),
                PartPose.offsetAndRotation(0.6f, -8.7f, -4.3f, 0f, 0f, 0.85f));
        calm.addOrReplaceChild("fringe_b", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-0.75f, 0f, -0.5f, 1.5f, 4.2f, 1f),
                PartPose.offsetAndRotation(2.4f, -8.6f, -4.35f, 0f, 0f, 0.45f));
        calm.addOrReplaceChild("fringe_c", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-0.75f, 0f, -0.5f, 1.5f, 2.8f, 1f),
                PartPose.offsetAndRotation(-2f, -8.7f, -4.3f, 0f, 0f, -0.6f));
        PartDefinition lock = calm.addOrReplaceChild("lock", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-0.5f, 0f, -0.5f, 1f, 6f, 1f),
                PartPose.offsetAndRotation(4.3f, -6.4f, -3.6f, 0f, 0f, -0.09f));
        lock.addOrReplaceChild("lock_tip", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-0.55f, 0f, -0.55f, 1.1f, 1.4f, 1.1f),
                PartPose.offsetAndRotation(0f, 6f, 0f, 0f, 0f, 0f));
        calm.addOrReplaceChild("nape", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1f, 0f, -0.5f, 2f, 4f, 1.2f),
                PartPose.offsetAndRotation(1.4f, -2.6f, 4.3f, 0.4f, 0f, -0.15f));
        wild.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 32)
                        .addBox(-4.5f, -0.8f, -4f, 9f, 1.8f, 8.4f),
                PartPose.offsetAndRotation(0f, -8.8f, 0f, 0f, 0f, 0f));
        wild.addOrReplaceChild("crown_hump", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-3f, -1f, -2.5f, 6f, 2f, 5f),
                PartPose.offsetAndRotation(-0.8f, -10f, 0.8f, 0.12f, 0f, -0.12f));
        PartDefinition mane0 = wild.addOrReplaceChild("mane0", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.6f, 0f, -0.7f, 3.2f, 8f, 1.6f),
                PartPose.offsetAndRotation(-3f, -7.6f, 4.4f, 0.22f, 0f, 0.09f));
        mane0.addOrReplaceChild("mane0_end", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.3f, 0f, -0.6f, 2.6f, 9f, 1.2f),
                PartPose.offsetAndRotation(0f, 7.6f, 0f, 0.18f, 0f, 0.06f));
        PartDefinition mane1 = wild.addOrReplaceChild("mane1", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.6f, 0f, -0.7f, 3.2f, 8f, 1.6f),
                PartPose.offsetAndRotation(0f, -7.6f, 4.65f, 0.22f, 0f, 0f));
        mane1.addOrReplaceChild("mane1_end", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.3f, 0f, -0.6f, 2.6f, 10f, 1.2f),
                PartPose.offsetAndRotation(0f, 7.6f, 0f, 0.18f, 0f, 0f));
        PartDefinition mane2 = wild.addOrReplaceChild("mane2", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.6f, 0f, -0.7f, 3.2f, 8f, 1.6f),
                PartPose.offsetAndRotation(3f, -7.6f, 4.4f, 0.22f, 0f, -0.09f));
        mane2.addOrReplaceChild("mane2_end", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.3f, 0f, -0.6f, 2.6f, 8f, 1.2f),
                PartPose.offsetAndRotation(0f, 7.6f, 0f, 0.18f, 0f, -0.06f));
        PartDefinition fall_r = wild.addOrReplaceChild("fall_r", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.4f, 0f, -1.3f, 2.8f, 10f, 2.6f),
                PartPose.offsetAndRotation(-4.8f, -7.8f, -1.4f, 0f, 0f, 0.16f));
        fall_r.addOrReplaceChild("fall_r_end", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.1f, 0f, -1f, 2.2f, 9f, 2f),
                PartPose.offsetAndRotation(0f, 9.6f, 0f, 0.08f, 0f, 0.06f));
        fall_r.addOrReplaceChild("fall_r_tie", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-1.5f, 0f, -1.4f, 3f, 1.2f, 2.8f),
                PartPose.offsetAndRotation(0f, 8.6f, 0f, 0f, 0f, 0f));
        wild.addOrReplaceChild("fall_l", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-0.6f, 0f, -0.8f, 1.2f, 5f, 1.6f),
                PartPose.offsetAndRotation(4.6f, -7.6f, -2.4f, 0f, 0f, -0.12f));
        wild.addOrReplaceChild("wfringe_a", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-1.2f, 0f, -0.5f, 2.4f, 6f, 1f),
                PartPose.offsetAndRotation(0.8f, -9f, -4.5f, 0f, 0f, 0.75f));
        wild.addOrReplaceChild("wfringe_b", CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-0.8f, 0f, -0.5f, 1.6f, 4f, 1f),
                PartPose.offsetAndRotation(-2.2f, -8.9f, -4.5f, 0f, 0f, -0.55f));
        wild.addOrReplaceChild("circlet", CubeListBuilder.create().texOffs(0, 48)
                        .addBox(-4.4f, -0.4f, -4.4f, 8.8f, 0.8f, 8.8f),
                PartPose.offsetAndRotation(0f, -6.9f, 0f, 0.05f, 0f, 0f));
        wild.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-0.7f, -1.1f, -0.4f, 1.4f, 2.2f, 0.8f),
                PartPose.offsetAndRotation(0f, -7.4f, -4.7f, 0f, 0f, 0f));
        tails.addOrReplaceChild("tail_a", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-1f, 0f, -0.25f, 2f, 8f, 0.5f),
                PartPose.offsetAndRotation(-1.6f, 9.6f, 2.35f, 0.14f, 0f, -0.064f));
        tails.addOrReplaceChild("tail_b", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-1f, 0f, -0.25f, 2f, 6f, 0.5f),
                PartPose.offsetAndRotation(0.6f, 9.6f, 2.35f, 0.14f, 0f, 0.024f));
        fins.addOrReplaceChild("fin_l", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-0.5f, -4f, -1.5f, 1f, 5f, 3f),
                PartPose.offsetAndRotation(5.6f, -0.2f, 0f, -0.25f, 0f, 0.75f));
        fins.addOrReplaceChild("fin_l_small", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.4f, -3f, -1f, 0.8f, 3.4f, 2f),
                PartPose.offsetAndRotation(7f, 1.4f, 0.6f, -0.4f, 0f, 1.15f));
        fins.addOrReplaceChild("fin_r", CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-0.5f, -4f, -1.5f, 1f, 5f, 3f),
                PartPose.offsetAndRotation(-5.6f, -0.2f, 0f, -0.25f, 0f, -0.75f));
        fins.addOrReplaceChild("fin_r_small", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.4f, -3f, -1f, 0.8f, 3.4f, 2f),
                PartPose.offsetAndRotation(-7f, 1.4f, 0.6f, -0.4f, 0f, -1.15f));
        halo.addOrReplaceChild("drop0", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.85f, -0.85f, -0.85f, 1.7f, 1.7f, 1.7f),
                PartPose.offsetAndRotation(8.5f, 0f, 0f, 0f, 0f, 0.78f));
        halo.addOrReplaceChild("drop1", CubeListBuilder.create().texOffs(32, 16)
                        .addBox(-0.5f, -0.5f, -0.5f, 1f, 1f, 1f),
                PartPose.offsetAndRotation(6.88f, 5f, 0f, 0f, 0f, 1.41f));
        halo.addOrReplaceChild("drop2", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.85f, -0.85f, -0.85f, 1.7f, 1.7f, 1.7f),
                PartPose.offsetAndRotation(2.63f, 8.08f, 0f, 0f, 0f, 2.04f));
        halo.addOrReplaceChild("drop3", CubeListBuilder.create().texOffs(32, 16)
                        .addBox(-0.5f, -0.5f, -0.5f, 1f, 1f, 1f),
                PartPose.offsetAndRotation(-2.63f, 8.08f, 0f, 0f, 0f, 2.66f));
        halo.addOrReplaceChild("drop4", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.85f, -0.85f, -0.85f, 1.7f, 1.7f, 1.7f),
                PartPose.offsetAndRotation(-6.88f, 5f, 0f, 0f, 0f, 3.29f));
        halo.addOrReplaceChild("drop5", CubeListBuilder.create().texOffs(32, 16)
                        .addBox(-0.5f, -0.5f, -0.5f, 1f, 1f, 1f),
                PartPose.offsetAndRotation(-8.5f, 0f, 0f, 0f, 0f, 3.92f));
        halo.addOrReplaceChild("drop6", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.85f, -0.85f, -0.85f, 1.7f, 1.7f, 1.7f),
                PartPose.offsetAndRotation(-6.88f, -5f, 0f, 0f, 0f, 4.55f));
        halo.addOrReplaceChild("drop7", CubeListBuilder.create().texOffs(32, 16)
                        .addBox(-0.5f, -0.5f, -0.5f, 1f, 1f, 1f),
                PartPose.offsetAndRotation(-2.63f, -8.08f, 0f, 0f, 0f, 5.18f));
        halo.addOrReplaceChild("drop8", CubeListBuilder.create().texOffs(32, 24)
                        .addBox(-0.85f, -0.85f, -0.85f, 1.7f, 1.7f, 1.7f),
                PartPose.offsetAndRotation(2.63f, -8.08f, 0f, 0f, 0f, 5.81f));
        halo.addOrReplaceChild("drop9", CubeListBuilder.create().texOffs(32, 16)
                        .addBox(-0.5f, -0.5f, -0.5f, 1f, 1f, 1f),
                PartPose.offsetAndRotation(6.88f, -5f, 0f, 0f, 0f, 6.43f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Hair and cloth sway; drag (0..1) makes them stream backwards while moving. */
    public static void animate(ModelPart root, float age, float drag) {
        root.getChild("calm").getChild("lock").xRot =
                0f + Mth.sin(age * 0.11f + 0f) * 0.09f + drag * 0.55f;
        root.getChild("calm").getChild("nape").xRot =
                0.4f + Mth.sin(age * 0.11f + 1.3f) * 0.12f + drag * 0.55f;
        root.getChild("wild").getChild("mane0").xRot =
                0.22f + Mth.sin(age * 0.11f + 0f) * 0.1f + drag * 0.55f;
        root.getChild("wild").getChild("mane0").getChild("mane0_end").xRot =
                0.18f + Mth.sin(age * 0.11f + 1.1f) * 0.16f + drag * 0.55f;
        root.getChild("wild").getChild("mane1").xRot =
                0.22f + Mth.sin(age * 0.11f + 1.7f) * 0.1f + drag * 0.55f;
        root.getChild("wild").getChild("mane1").getChild("mane1_end").xRot =
                0.18f + Mth.sin(age * 0.11f + 2.8f) * 0.16f + drag * 0.55f;
        root.getChild("wild").getChild("mane2").xRot =
                0.22f + Mth.sin(age * 0.11f + 3.1f) * 0.1f + drag * 0.55f;
        root.getChild("wild").getChild("mane2").getChild("mane2_end").xRot =
                0.18f + Mth.sin(age * 0.11f + 4.2f) * 0.16f + drag * 0.55f;
        root.getChild("wild").getChild("fall_r").xRot =
                0f + Mth.sin(age * 0.11f + -0.9f) * 0.08f + drag * 0.55f;
        root.getChild("wild").getChild("fall_r").getChild("fall_r_end").xRot =
                0.08f + Mth.sin(age * 0.11f + -2f) * 0.14f + drag * 0.55f;
        root.getChild("wild").getChild("fall_l").xRot =
                0f + Mth.sin(age * 0.11f + 0.9f) * 0.09f + drag * 0.55f;
        root.getChild("tails").getChild("tail_a").xRot =
                0.14f + Mth.sin(age * 0.11f + 0.4f) * 0.15f + drag * 0.55f;
        root.getChild("tails").getChild("tail_b").xRot =
                0.14f + Mth.sin(age * 0.11f + 2.2f) * 0.15f + drag * 0.55f;
        root.getChild("halo").zRot = age * 0.045f;
        root.getChild("halo").y = 1f + Mth.sin(age * 0.09f) * 0.7f;
    }
}
