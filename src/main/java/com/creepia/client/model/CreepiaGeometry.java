package com.creepia.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class CreepiaGeometry {
    private static final int WIDTH = 128, HEIGHT = 128;

    private final float inflate;

    private CreepiaGeometry(float inflate) {
        this.inflate = inflate;
    }

    public static LayerDefinition body(float inflate) {
        MeshDefinition mesh = new MeshDefinition();
        new CreepiaGeometry(inflate).buildBody(mesh.getRoot());
        return LayerDefinition.create(mesh, WIDTH, HEIGHT);
    }

    public static LayerDefinition sword() {
        MeshDefinition mesh = new MeshDefinition();
        new CreepiaGeometry(0).buildSword(mesh.getRoot());
        return LayerDefinition.create(mesh, WIDTH, HEIGHT);
    }

    private static float[] c(float... box) {
        return box;
    }

    private PartDefinition p(PartDefinition parent, String name, float x, float y, float z, float[]... boxes) {
        return r(parent, name, x, y, z, 0, 0, 0, boxes);
    }

    private PartDefinition r(PartDefinition parent, String name, float x, float y, float z, float rx, float ry, float rz, float[]... boxes) {
        CubeListBuilder list = CubeListBuilder.create();
        for (float[] b : boxes) {
            list.texOffs((int) b[0], (int) b[1]).addBox(b[2], b[3], b[4], b[5], b[6], b[7], new CubeDeformation(inflate + (b.length > 8 ? b[8] : 0)));
        }
        float d = (float) (Math.PI / 180);
        return parent.addOrReplaceChild(name, list, PartPose.offsetAndRotation(x, y, z, rx * d, ry * d, rz * d));
    }

    private void buildBody(PartDefinition root) {
        PartDefinition all = p(root, "all", 0, 13, 0, c(75, 68, -3.375F, -1, -2.125F, 6.75F, 1.75F, 4.25F));
        PartDefinition torso = p(all, "torso", 0, -1, 0, c(66, 80, -1.25F, -10.5F, -1.25F, 2.5F, 2, 2.5F), c(37, 27, -3.5F, -9.5F, -2.25F, 7, 5.25F, 4.5F), c(60, 28, -3.875F, -4.25F, -2.625F, 7.75F, 3.75F, 5.25F), c(0, 69, -3.625F, -0.5F, -2.375F, 7.25F, 1, 4.75F));
        r(torso, "bust", 0, -7.6F, -1.8F, 20, 0, 0, c(100, 80, -3, 0, -1, 6, 2.75F, 1.5F));
        p(torso, "pocket", 0, -3.9F, -2.5F, c(37, 81, -2.75F, 0, -1.25F, 5.5F, 2.75F, 1.25F));
        p(torso, "collarUp", 0, -9.5F, -0.25F, c(26, 62, -3.25F, -0.75F, -2.6F, 6.5F, 1.25F, 5.2F));
        r(torso, "stringR", -1.25F, -8.9F, -2.75F, -4, 0, 3, c(75, 16, -0.25F, 0, -0.25F, 0.5F, 3.75F, 0.5F));
        r(torso, "stringL", 1.25F, -8.9F, -2.75F, -4, 0, -3, c(75, 16, -0.25F, 0, -0.25F, 0.5F, 3.75F, 0.5F));
        PartDefinition head = p(torso, "head", 0, -9.5F, 0, c(45, 0, -4, -8, -4, 8, 8, 8), c(77, 0, -4, -8, -4, 8, 6.5F, 8, 0.3F), c(54, 46, -3.5F, -8.75F, -3.5F, 7, 0.5F, 7));
        PartDefinition bangs = p(head, "bangs", 0, 0, 0);
        r(bangs, "bang0", -3.7F, -8.2F, -4.35F, -2, 0, 3, c(62, 80, -0.75F, 0, -0.25F, 1.5F, 4.1F, 0.5F), c(75, 27, -0.5F, 4.1F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(bangs, "bang1", -2.6F, -8.3F, -4.6F, -3, 0, 7, c(119, 84, -0.875F, 0, -0.25F, 1.75F, 3.5F, 0.5F), c(60, 27, -0.375F, 3.5F, -0.125F, 1, 0.75F, 0.25F));
        r(bangs, "bang2", -1.35F, -8.35F, -4.4F, -2, 0, 9, c(115, 85, -0.75F, 0, -0.25F, 1.5F, 3.1F, 0.5F), c(109, 61, -0.5F, 3.1F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(bangs, "bang3", -0.2F, -8.4F, -4.75F, -4, 0, 5, c(34, 75, -0.75F, 0, -0.25F, 1.5F, 4.9F, 0.5F), c(48, 73, -0.25F, 4.9F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(bangs, "bang4", 0.75F, -8.35F, -4.45F, -2, 0, -4, c(115, 80, -0.625F, 0, -0.25F, 1.25F, 3.7F, 0.5F), c(48, 74, -0.5F, 3.7F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(bangs, "bang5", 1.75F, -8.3F, -4.65F, -3, 0, -9, c(8, 86, -0.875F, 0, -0.25F, 1.75F, 3.2F, 0.5F), c(63, 27, -0.375F, 3.2F, -0.125F, 1, 0.75F, 0.25F));
        r(bangs, "bang6", 2.85F, -8.25F, -4.4F, -2, 0, -7, c(124, 84, -0.75F, 0, -0.25F, 1.5F, 3.5F, 0.5F), c(73, 75, -0.5F, 3.5F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(bangs, "bang7", 3.8F, -8.2F, -4.6F, -3, 0, -3, c(107, 75, -0.75F, 0, -0.25F, 1.5F, 4.2F, 0.5F), c(73, 76, -0.25F, 4.2F, -0.125F, 0.75F, 0.75F, 0.25F));
        PartDefinition lockR1 = r(head, "lockR1", -4.55F, -6.5F, -3.5F, -3, 0, 4);
        r(lockR1, "lockR1_0", -0.35F, 0, 0, 0, 0, 2, c(67, 16, -0.625F, 0, -0.375F, 1.25F, 7.6F, 0.75F));
        r(lockR1, "lockR1_1", 0.45F, 0, -0.35F, 0, 0, -1, c(37, 18, -0.5F, 0, -0.375F, 1, 7.6F, 0.75F));
        PartDefinition lockR2 = r(lockR1, "lockR2", 0, 7, 0, 4, 0, -4);
        r(lockR2, "lockR2_0", -0.15F, -0.25F, 0, -1.0052F, 0, 2, c(42, 69, -0.5F, 0, -0.25F, 1, 5.1F, 0.5F), c(73, 79, -0.125F, 5.1F, -0.125F, 0.5F, 0.75F, 0.25F));
        r(lockR2, "lockR2_1", 0.35F, -0.25F, -0.35F, 0.5693F, 0, -1, c(125, 74, -0.5F, 0, -0.25F, 1, 3.9F, 0.5F), c(115, 89, -0.375F, 3.9F, -0.125F, 0.5F, 0.75F, 0.25F));
        PartDefinition lockL1 = r(head, "lockL1", 4.55F, -6.5F, -3.5F, -3, 0, -4);
        r(lockL1, "lockL1_0", 0.35F, 0, 0, 0, 0, -2, c(71, 16, -0.625F, 0, -0.375F, 1.25F, 7.6F, 0.75F));
        r(lockL1, "lockL1_1", -0.45F, 0, -0.35F, 0, 0, 1, c(41, 18, -0.5F, 0, -0.375F, 1, 7.6F, 0.75F));
        PartDefinition lockL2 = r(lockL1, "lockL2", 0, 7, 0, 4, 0, 4);
        r(lockL2, "lockL2_0", 0.15F, -0.25F, 0, 1.3746F, 0, -2, c(45, 69, -0.5F, 0, -0.25F, 1, 5.1F, 0.5F), c(117, 89, -0.125F, 5.1F, -0.125F, 0.5F, 0.75F, 0.25F));
        r(lockL2, "lockL2_1", -0.35F, -0.25F, -0.35F, -1.0789F, 0, 1, c(125, 79, -0.5F, 0, -0.25F, 1, 3.9F, 0.5F), c(0, 90, -0.375F, 3.9F, -0.125F, 0.5F, 0.75F, 0.25F));
        PartDefinition hairBack = p(head, "hairBack", 0, 0, 0);
        PartDefinition backA1 = r(hairBack, "backA1", -3.7F, -6, 3.7F, 9, 0, 9);
        r(backA1, "backA1_0", -0.85F, 0, 0, 0, 0, -1.0774F, c(58, 37, -0.5F, 0, -0.5F, 1, 7.1F, 1));
        r(backA1, "backA1_1", 0.01F, 0, -0.4F, 0, 0, 0.6345F, c(62, 37, -0.5F, 0, -0.5F, 1, 7.1F, 1));
        r(backA1, "backA1_2", 0.87F, 0, -0.4F, 0, 0, -1.0903F, c(66, 37, -0.5F, 0, -0.5F, 1, 7.1F, 1));
        r(backA1, "backA1_3", 1.98F, 0, 0.4F, 0, 0, -0.8852F, c(123, 21, -0.75F, 0, -0.5F, 1.5F, 7.1F, 1));
        PartDefinition backA2 = r(backA1, "backA2", 0, 6.5F, 0, -4, 0, -2);
        r(backA2, "backA2_0", -0.9577F, -0.25F, 0, -1.0839F, 0, -1.0774F, c(43, 54, -0.5F, 0, -0.5F, 1, 6.1F, 1));
        r(backA2, "backA2_1", 0.0735F, -0.25F, -0.4F, -1.1627F, 0, 0.6345F, c(47, 54, -0.5F, 0, -0.5F, 1, 6.1F, 1));
        r(backA2, "backA2_2", 0.761F, -0.25F, -0.4F, -0.8046F, 0, -1.0903F, c(51, 54, -0.5F, 0, -0.5F, 1, 6.1F, 1));
        r(backA2, "backA2_3", 1.8915F, -0.25F, 0.4F, 0.7728F, 0, -0.8852F, c(23, 54, -0.75F, 0, -0.5F, 1.5F, 6.1F, 1));
        PartDefinition backA3 = r(backA2, "backA3", 0, 5.5F, 0, -3, 0, -3);
        r(backA3, "backA3_0", -1.0655F, -0.25F, 0, -1.4632F, 0, -1.0774F, c(78, 54, -0.5F, 0, -0.375F, 1, 5.79F, 0.75F), c(75, 21, -0.375F, 5.79F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backA3, "backA3_1", 0.1369F, -0.25F, -0.4F, -1.1628F, 0, 0.6345F, c(50, 62, -0.5F, 0, -0.375F, 1, 5.19F, 0.75F), c(75, 23, -0.375F, 5.19F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backA3, "backA3_2", 0.6519F, -0.25F, -0.4F, -0.3215F, 0, -1.0903F, c(105, 61, -0.5F, 0, -0.375F, 1, 5.52F, 0.75F), c(75, 25, -0.375F, 5.52F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backA3, "backA3_3", 1.803F, -0.25F, 0.4F, 0.5516F, 0, -0.8852F, c(97, 68, -0.625F, 0, -0.375F, 1.25F, 5.17F, 0.75F), c(97, 89, -0.25F, 5.17F, -0.25F, 0.75F, 0.75F, 0.5F));
        PartDefinition backB1 = r(hairBack, "backB1", -1.9F, -6.25F, 4.1F, 11, 0, 4);
        r(backB1, "backB1_0", -0.85F, 0, -0.4F, 0, 0, 1.2006F, c(70, 37, -0.5F, 0, -0.5F, 1, 7.1F, 1));
        r(backB1, "backB1_1", 0.13F, 0, -0.4F, 0, 0, 0.0268F, c(38, 37, -0.625F, 0, -0.5F, 1.25F, 7.1F, 1));
        r(backB1, "backB1_2", 1.08F, 0, 0.4F, 0, 0, -1.4978F, c(74, 37, -0.5F, 0, -0.5F, 1, 7.1F, 1));
        PartDefinition backB2 = r(backB1, "backB2", 0, 6.5F, 0, -5, 0, 0);
        r(backB2, "backB2_0", -0.7299F, -0.25F, -0.4F, 1.2006F, 0, 1.2006F, c(33, 29, -0.5F, 0, -0.5F, 1, 6.6F, 1));
        r(backB2, "backB2_1", 0.1327F, -0.25F, -0.4F, -0.0112F, 0, 0.0268F, c(32, 46, -0.625F, 0, -0.5F, 1.25F, 6.6F, 1));
        r(backB2, "backB2_2", 0.9302F, -0.25F, 0.4F, 0.6607F, 0, -1.4978F, c(42, 46, -0.5F, 0, -0.5F, 1, 6.6F, 1));
        PartDefinition backB3 = r(backB2, "backB3", 0, 6, 0, -3, 0, 0);
        r(backB3, "backB3_0", -0.6099F, -0.25F, -0.4F, -1.2677F, 0, 1.2006F, c(108, 69, -0.5F, 0, -0.375F, 1, 4.84F, 0.75F), c(126, 39, -0.375F, 4.84F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backB3, "backB3_1", 0.1354F, -0.25F, -0.4F, -0.8591F, 0, 0.0268F, c(48, 75, -0.5F, 0, -0.375F, 1, 4.31F, 0.75F), c(126, 41, -0.375F, 4.31F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backB3, "backB3_2", 0.7804F, -0.25F, 0.4F, -0.5906F, 0, -1.4978F, c(101, 68, -0.5F, 0, -0.375F, 1, 5.01F, 0.75F), c(126, 43, -0.125F, 5.01F, -0.25F, 0.5F, 0.75F, 0.5F));
        PartDefinition backC1 = r(hairBack, "backC1", 0, -6.25F, 4.3F, 12, 0, 0);
        r(backC1, "backC1_0", -0.6F, 0, -0.4F, 0, 0, -0.6681F, c(18, 29, -0.75F, 0, -0.5F, 1.5F, 7.1F, 1));
        r(backC1, "backC1_1", 0.69F, 0, 0.4F, 0, 0, 0.4552F, c(23, 29, -0.75F, 0, -0.5F, 1.5F, 7.1F, 1));
        r(backC1, "backC1_2", 1.98F, 0, 0.4F, 0, 0, 0.0848F, c(28, 29, -0.75F, 0, -0.5F, 1.5F, 7.1F, 1));
        PartDefinition backC2 = r(backC1, "backC2", 0, 6.5F, 0, -5, 0, 0);
        r(backC2, "backC2_0", -0.6668F, -0.25F, -0.4F, -0.6681F, 0, -0.6681F, c(12, 46, -0.75F, 0, -0.5F, 1.5F, 6.85F, 1));
        r(backC2, "backC2_1", 0.7355F, -0.25F, 0.4F, 0.4556F, 0, 0.4552F, c(17, 46, -0.75F, 0, -0.5F, 1.5F, 6.85F, 1));
        r(backC2, "backC2_2", 1.9885F, -0.25F, 0.4F, 1.1724F, 0, 0.0848F, c(22, 46, -0.75F, 0, -0.5F, 1.5F, 6.85F, 1));
        PartDefinition backC3 = r(backC2, "backC3", 0, 6.25F, 0, -3, 0, 0);
        r(backC3, "backC3_0", -0.7336F, -0.25F, -0.4F, 0.211F, 0, -0.6681F, c(108, 53, -0.625F, 0, -0.375F, 1.25F, 6.42F, 0.75F), c(100, 89, -0.5F, 6.42F, -0.25F, 0.75F, 0.75F, 0.5F));
        r(backC3, "backC3_1", 0.781F, -0.25F, 0.4F, 0.3967F, 0, 0.4552F, c(89, 74, -0.625F, 0, -0.375F, 1.25F, 4.78F, 0.75F), c(103, 89, -0.25F, 4.78F, -0.25F, 0.75F, 0.75F, 0.5F));
        r(backC3, "backC3_2", 1.997F, -0.25F, 0.4F, 0.951F, 0, 0.0848F, c(50, 46, -0.625F, 0, -0.375F, 1.25F, 6.81F, 0.75F), c(106, 89, -0.5F, 6.81F, -0.25F, 0.75F, 0.75F, 0.5F));
        PartDefinition backD1 = r(hairBack, "backD1", 1.9F, -6.25F, 4.1F, 11, 0, -4);
        r(backD1, "backD1_0", -0.6F, 0, 0, 0, 0, -0.8121F, c(123, 30, -0.75F, 0, -0.5F, 1.5F, 7.1F, 1));
        r(backD1, "backD1_1", 0.44F, 0, 0, 0, 0, -1.3063F, c(78, 37, -0.5F, 0, -0.5F, 1, 7.1F, 1));
        r(backD1, "backD1_2", 1.42F, 0, 0, 0, 0, 0.9676F, c(43, 37, -0.625F, 0, -0.5F, 1.25F, 7.1F, 1));
        PartDefinition backD2 = r(backD1, "backD2", 0, 6.5F, 0, -5, 0, 0);
        r(backD2, "backD2_0", -0.6812F, -0.25F, 0, 1.1959F, 0, -0.8121F, c(27, 46, -0.75F, 0, -0.5F, 1.5F, 6.6F, 1));
        r(backD2, "backD2_1", 0.3094F, -0.25F, 0, 1.1466F, 0, -1.3063F, c(46, 46, -0.5F, 0, -0.5F, 1, 6.6F, 1));
        r(backD2, "backD2_2", 1.5168F, -0.25F, 0, -0.4059F, 0, 0.9676F, c(37, 46, -0.625F, 0, -0.5F, 1.25F, 6.6F, 1));
        PartDefinition backD3 = r(backD2, "backD3", 0, 6, 0, -3, 0, 0);
        r(backD3, "backD3_0", -0.7624F, -0.25F, 0, 0.0868F, 0, -0.8121F, c(69, 75, -0.625F, 0, -0.375F, 1.25F, 4.12F, 0.75F), c(109, 89, -0.25F, 4.12F, -0.25F, 0.75F, 0.75F, 0.5F));
        r(backD3, "backD3_1", 0.1787F, -0.25F, 0, 0.2572F, 0, -1.3063F, c(100, 53, -0.5F, 0, -0.375F, 1, 6.53F, 0.75F), c(126, 45, -0.375F, 6.53F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backD3, "backD3_2", 1.6135F, -0.25F, 0, 1.03F, 0, 0.9676F, c(101, 61, -0.5F, 0, -0.375F, 1, 5.57F, 0.75F), c(112, 53, -0.375F, 5.57F, -0.25F, 0.5F, 0.75F, 0.5F));
        PartDefinition backE1 = r(hairBack, "backE1", 3.7F, -6, 3.7F, 9, 0, -9);
        r(backE1, "backE1_0", -0.6F, 0, 0, 0, 0, 1.0951F, c(33, 37, -0.75F, 0, -0.5F, 1.5F, 7.1F, 1));
        r(backE1, "backE1_1", 0.56F, 0, 0, 0, 0, 0.7422F, c(48, 37, -0.625F, 0, -0.5F, 1.25F, 7.1F, 1));
        r(backE1, "backE1_2", 1.64F, 0, 0.4F, 0, 0, 1.2583F, c(53, 37, -0.625F, 0, -0.5F, 1.25F, 7.1F, 1));
        PartDefinition backE2 = r(backE1, "backE2", 0, 6.5F, 0, -4, 0, 2);
        r(backE2, "backE2_0", -0.4905F, -0.25F, 0, 1.0951F, 0, 1.0951F, c(28, 54, -0.75F, 0, -0.5F, 1.5F, 6.1F, 1));
        r(backE2, "backE2_1", 0.6342F, -0.25F, 0, -0.6423F, 0, 0.7422F, c(33, 54, -0.625F, 0, -0.5F, 1.25F, 6.1F, 1));
        r(backE2, "backE2_2", 1.7658F, -0.25F, 0.4F, 1.3967F, 0, 1.2583F, c(38, 54, -0.625F, 0, -0.5F, 1.25F, 6.1F, 1));
        PartDefinition backE3 = r(backE2, "backE3", 0, 5.5F, 0, -3, 0, 3);
        r(backE3, "backE3_0", -0.381F, -0.25F, 0, 0.1461F, 0, 1.0951F, c(97, 61, -0.625F, 0, -0.375F, 1.25F, 5.74F, 0.75F), c(112, 89, -0.5F, 5.74F, -0.25F, 0.75F, 0.75F, 0.5F));
        r(backE3, "backE3_1", 0.7084F, -0.25F, 0, 0.7516F, 0, 0.7422F, c(109, 62, -0.5F, 0, -0.375F, 1, 5.27F, 0.75F), c(48, 69, -0.375F, 5.27F, -0.25F, 0.5F, 0.75F, 0.5F));
        r(backE3, "backE3_2", 1.8917F, -0.25F, 0.4F, 0.7419F, 0, 1.2583F, c(74, 54, -0.5F, 0, -0.375F, 1, 5.89F, 0.75F), c(48, 71, -0.375F, 5.89F, -0.25F, 0.5F, 0.75F, 0.5F));
        PartDefinition sideR1 = r(hairBack, "sideR1", -4.5F, -6, 0.6F, 3, 90, 4);
        r(sideR1, "sideR1_0", -0.73F, 0, -0.4F, 0, 0, 1.255F, c(124, 47, -0.625F, 0, -0.375F, 1.25F, 6.6F, 0.75F));
        r(sideR1, "sideR1_1", 0.35F, 0, -0.4F, 0, 0, -0.9706F, c(82, 53, -0.625F, 0, -0.375F, 1.25F, 6.6F, 0.75F));
        r(sideR1, "sideR1_2", 1.42F, 0, 0.4F, 0, 0, -0.6957F, c(86, 53, -0.625F, 0, -0.375F, 1.25F, 6.6F, 0.75F));
        PartDefinition sideR2 = p(sideR1, "sideR2", 0, 6, 0);
        r(sideR2, "sideR2_0", -0.6045F, -0.25F, -0.4F, -0.5139F, 0, 1.255F, c(97, 53, -0.5F, 0, -0.25F, 1, 6.79F, 0.5F), c(2, 90, -0.375F, 6.79F, -0.125F, 0.5F, 0.75F, 0.25F));
        r(sideR2, "sideR2_1", 0.2529F, -0.25F, -0.4F, 1.4496F, 0, -0.9706F, c(125, 55, -0.5F, 0, -0.25F, 1, 5.61F, 0.5F), c(4, 90, -0.375F, 5.61F, -0.125F, 0.5F, 0.75F, 0.25F));
        r(sideR2, "sideR2_2", 1.3504F, -0.25F, 0.4F, 1.3777F, 0, -0.6957F, c(105, 68, -0.5F, 0, -0.25F, 1, 5.25F, 0.5F), c(6, 90, -0.125F, 5.25F, -0.125F, 0.5F, 0.75F, 0.25F));
        PartDefinition sideL1 = r(hairBack, "sideL1", 4.5F, -6, 0.6F, 3, 90, -4);
        r(sideL1, "sideL1_0", -0.6F, 0, 0.4F, 0, 0, 0.4963F, c(114, 47, -0.75F, 0, -0.375F, 1.5F, 6.6F, 0.75F));
        r(sideL1, "sideL1_1", 0.69F, 0, 0.4F, 0, 0, 1.4512F, c(119, 47, -0.75F, 0, -0.375F, 1.5F, 6.6F, 0.75F));
        r(sideL1, "sideL1_2", 1.85F, 0, 0.4F, 0, 0, -0.1294F, c(90, 53, -0.625F, 0, -0.375F, 1.25F, 6.6F, 0.75F));
        PartDefinition sideL2 = p(sideL1, "sideL2", 0, 6, 0);
        r(sideL2, "sideL2_0", -0.5504F, -0.25F, 0.4F, 0.546F, 0, 0.4963F, c(104, 53, -0.625F, 0, -0.25F, 1.25F, 6.73F, 0.5F), c(73, 77, -0.5F, 6.73F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(sideL2, "sideL2_1", 0.8351F, -0.25F, 0.4F, -1.2252F, 0, 1.4512F, c(65, 75, -0.625F, 0, -0.25F, 1.25F, 4.39F, 0.5F), c(73, 78, -0.25F, 4.39F, -0.125F, 0.75F, 0.75F, 0.25F));
        r(sideL2, "sideL2_2", 1.8371F, -0.25F, 0.4F, 0.3534F, 0, -0.1294F, c(94, 53, -0.5F, 0, -0.25F, 1, 6.85F, 0.5F), c(8, 90, -0.375F, 6.85F, -0.125F, 0.5F, 0.75F, 0.25F));
        r(hairBack, "ahoge", 0.5F, -8.7F, -1.75F, -6, 28, 0, c(0, 86, -1.5F, -3.75F, 0, 4, 3.75F, 0));
        r(hairBack, "hairpin", 4.55F, -6, -2.6F, 0, 0, -3, c(119, 80, 0, -1, -1, 0.5F, 2, 2));
        PartDefinition hoodUp = p(head, "hoodUp", 0, 0, 0);
        p(hoodUp, "hoodShell", 0, 0, 0, c(9, 0, -5.5F, -9, -3.75F, 0.75F, 9.25F, 8.25F), c(27, 0, 4.75F, -9, -3.75F, 0.75F, 9.25F, 8.25F), c(109, 0, -5.75F, -8, -2.75F, 0.25F, 7.25F, 6.5F), c(109, 14, 5.5F, -8, -2.75F, 0.25F, 7.25F, 6.5F), c(45, 16, -5, -9, 4.5F, 10, 9.5F, 1), c(0, 29, -4.25F, -8.25F, 5.5F, 8.5F, 7.75F, 0.5F), c(0, 18, -5, -11, -3.25F, 10, 2.75F, 8.25F), c(55, 61, -4.25F, -11.75F, -2.25F, 8.5F, 0.75F, 6.25F));
        PartDefinition hoodOpen = p(hoodUp, "hoodOpen", 0, 0, 0);
        r(hoodOpen, "hoodFace", 0, -7.6F, -5.45F, -13, 0, 0, c(0, 62, -5.25F, -4.25F, 0, 10.5F, 4.5F, 2.25F));
        r(hoodOpen, "hoodRimR", -5.2F, -7.75F, -4.35F, -2, 0, -1, c(123, 11, -0.375F, 0, -0.5F, 0.75F, 8.5F, 1.25F));
        r(hoodOpen, "hoodRimL", 5.2F, -7.75F, -4.35F, -2, 0, 1, c(123, 11, -0.375F, 0, -0.5F, 0.75F, 8.5F, 1.25F));
        PartDefinition hoodDeep = p(hoodUp, "hoodDeep", 0, 0, 0, c(92, 15, -5.5F, -10.5F, -6.75F, 0.75F, 9.75F, 3), c(100, 15, 4.75F, -10.5F, -6.75F, 0.75F, 9.75F, 3), c(37, 85, -5, -11, -6.5F, 10, 0.75F, 3.25F), c(76, 80, -4.25F, -11.75F, -5.75F, 8.5F, 0.75F, 3.5F));
        r(hoodDeep, "hoodBrow", 0, -11.25F, -6.5F, -5, 0, 0, c(0, 54, -5.25F, 0, -0.75F, 10.5F, 6.5F, 0.75F), c(73, 89, -5.5F, 6.25F, -0.9F, 11, 0.6F, 1));
        p(head, "face_neutral", 0, 0, 0, c(82, 37, -4, -8, -4.04F, 8, 8, 0));
        p(head, "face_closed", 0, 0, 0, c(98, 37, -4, -8, -4.04F, 8, 8, 0));
        p(head, "face_wink", 0, 0, 0, c(0, 38, -4, -8, -4.04F, 8, 8, 0));
        p(head, "face_fierce", 0, 0, 0, c(16, 38, -4, -8, -4.04F, 8, 8, 0));
        p(head, "face_hurt", 0, 0, 0, c(82, 45, -4, -8, -4.04F, 8, 8, 0));
        p(head, "face_smile", 0, 0, 0, c(98, 45, -4, -8, -4.04F, 8, 8, 0));
        PartDefinition hoodDown = p(torso, "hoodDown", 0, -9, 1.5F);
        p(hoodDown, "hoodCollar", 0, 0, 0, c(112, 55, -4.25F, -1.25F, -4, 1.25F, 2, 5), c(112, 55, 3, -1.25F, -4, 1.25F, 2, 5), c(64, 85, -4.25F, -1.5F, 0.75F, 8.5F, 2.5F, 1.5F));
        r(hoodDown, "hoodBag", 0, -0.75F, 1.5F, 7, 0, 0, c(55, 54, -4, -0.5F, -0.5F, 8, 5.5F, 1.5F), c(58, 89, -3.25F, 5, -0.25F, 6.5F, 1, 1));
        PartDefinition armR = p(torso, "armR", -4.4F, -8.5F, 0, c(114, 39, -1.5F, -1, -1.5F, 3, 5, 3));
        PartDefinition foreArmR = p(armR, "foreArmR", 0, 4, 0, c(112, 74, -1.625F, -0.5F, -1.625F, 3.25F, 2.25F, 3.25F), c(113, 62, -1.875F, 1.75F, -1.875F, 3.75F, 2.25F, 3.75F), c(84, 85, -1.625F, 3.75F, -1.625F, 3.25F, 0.75F, 3.25F));
        PartDefinition handR = p(foreArmR, "handR", 0, 4.5F, 0, c(25, 86, -1, 0, -1, 2, 1.25F, 2));
        p(handR, "fingersR", 0, 1.25F, 0, c(67, 25, -1, 0, -1, 2, 1.25F, 1.75F));
        r(handR, "thumbR", 0.75F, 0.25F, -1, -18, 0, 0, c(33, 86, -0.375F, 0, -0.375F, 0.75F, 1.5F, 0.75F));
        PartDefinition swordHand = r(handR, "swordHand", 0, 1.25F, 0, 90, 0, 0);
        r(swordHand, "swordH", 0, 0, 0, 0, 90, 0, c(30, 75, -0.5F, -2.25F, -0.5F, 1, 4.5F, 1), c(33, 89, -0.875F, 2.25F, -0.875F, 1.75F, 1.5F, 1.75F), c(75, 74, -2.5F, -5.75F, -1, 5, 3.75F, 2), c(40, 89, -4, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(40, 89, 2.5F, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(0, 0, -1.75F, -22.75F, -0.375F, 3.5F, 17, 0.75F), c(46, 89, -1.25F, -24.75F, -0.375F, 2.5F, 2, 0.75F), c(53, 89, -0.75F, -26.25F, -0.375F, 1.5F, 1.5F, 0.75F));
        PartDefinition greatHand = r(handR, "greatHand", 0, 1.25F, 0, 90, 0, 0);
        r(greatHand, "great", 0, 0, 0, 0, 90, 0, c(123, 0, -0.625F, -4, -0.625F, 1.25F, 9, 1.25F), c(52, 80, -1.25F, 5, -1.25F, 2.5F, 2.25F, 2.5F), c(99, 28, -4.5F, -9.5F, -1.5F, 9, 5.5F, 3), c(38, 75, -7.5F, -8.75F, -1, 3, 3.25F, 2), c(38, 75, 4.5F, -8.75F, -1, 3, 3.25F, 2), c(77, 15, -3.25F, -21.5F, -0.5F, 6.5F, 12, 1), c(77, 15, -3.25F, -33.5F, -0.5F, 6.5F, 12, 1), c(77, 15, -3.25F, -45.5F, -0.5F, 6.5F, 12, 1), c(13, 86, -2.5F, -48, -0.5F, 5, 2.5F, 1), c(119, 88, -1.5F, -50.25F, -0.5F, 3, 2.25F, 1));
        PartDefinition armL = p(torso, "armL", 4.4F, -8.5F, 0, c(0, 46, -1.5F, -1, -1.5F, 3, 5, 3));
        PartDefinition foreArmL = p(armL, "foreArmL", 0, 4, 0, c(17, 75, -1.625F, -0.5F, -1.625F, 3.25F, 2.25F, 3.25F), c(113, 68, -1.875F, 1.75F, -1.875F, 3.75F, 2.25F, 3.75F), c(84, 85, -1.625F, 3.75F, -1.625F, 3.25F, 0.75F, 3.25F));
        PartDefinition handL = p(foreArmL, "handL", 0, 4.5F, 0, c(25, 86, -1, 0, -1, 2, 1.25F, 2));
        p(handL, "fingersL", 0, 1.25F, 0, c(67, 25, -1, 0, -1, 2, 1.25F, 1.75F));
        r(handL, "thumbL", -0.75F, 0.25F, -1, -18, 0, 0, c(33, 86, -0.375F, 0, -0.375F, 0.75F, 1.5F, 0.75F));
        PartDefinition swordHandL = r(handL, "swordHandL", 0, 1.25F, 0, 90, 0, 0);
        r(swordHandL, "swordHL", 0, 0, 0, 0, 90, 0, c(30, 75, -0.5F, -2.25F, -0.5F, 1, 4.5F, 1), c(33, 89, -0.875F, 2.25F, -0.875F, 1.75F, 1.5F, 1.75F), c(75, 74, -2.5F, -5.75F, -1, 5, 3.75F, 2), c(40, 89, -4, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(40, 89, 2.5F, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(0, 0, -1.75F, -22.75F, -0.375F, 3.5F, 17, 0.75F), c(46, 89, -1.25F, -24.75F, -0.375F, 2.5F, 2, 0.75F), c(53, 89, -0.75F, -26.25F, -0.375F, 1.5F, 1.5F, 0.75F));
        p(armL, "patch", 1.5F, 1, 0, c(110, 85, 0, -1, -1, 0.125F, 2, 2));
        PartDefinition swordBack = r(torso, "swordBack", -5.5F, -11, 7.75F, 0, 0, -145);
        p(swordBack, "swordB", 0, 0, 0, c(30, 75, -0.5F, -2.25F, -0.5F, 1, 4.5F, 1), c(33, 89, -0.875F, 2.25F, -0.875F, 1.75F, 1.5F, 1.75F), c(75, 74, -2.5F, -5.75F, -1, 5, 3.75F, 2), c(40, 89, -4, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(40, 89, 2.5F, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(0, 0, -1.75F, -22.75F, -0.375F, 3.5F, 17, 0.75F), c(46, 89, -1.25F, -24.75F, -0.375F, 2.5F, 2, 0.75F), c(53, 89, -0.75F, -26.25F, -0.375F, 1.5F, 1.5F, 0.75F));
        PartDefinition skirt = p(all, "skirt", 0, -1, 0, c(50, 68, -3.75F, -0.25F, -2.5F, 7.5F, 1.25F, 5));
        r(skirt, "skirtFR", -1.95F, 0.5F, -2.2F, -24, 8, 4, c(15, 81, -2.375F, 0, -0.375F, 4.75F, 3.5F, 0.75F));
        r(skirt, "skirtFL", 1.95F, 0.5F, -2.2F, -24, -8, -4, c(15, 81, -2.375F, 0, -0.375F, 4.75F, 3.5F, 0.75F));
        r(skirt, "skirtBR", -1.95F, 0.5F, 2.2F, 24, -8, 4, c(26, 81, -2.375F, 0, -0.375F, 4.75F, 3.5F, 0.75F));
        r(skirt, "skirtBL", 1.95F, 0.5F, 2.2F, 24, 8, -4, c(26, 81, -2.375F, 0, -0.375F, 4.75F, 3.5F, 0.75F));
        r(skirt, "skirtR", -3.35F, 0.5F, 0, -24, 90, 0, c(0, 81, -3.375F, 0, -0.375F, 6.75F, 3.5F, 0.75F));
        r(skirt, "skirtL", 3.35F, 0.5F, 0, 24, 90, 0, c(0, 81, -3.375F, 0, -0.375F, 6.75F, 3.5F, 0.75F));
        PartDefinition legR = p(all, "legR", -1.8F, 0, 0, c(86, 28, -1.625F, 0, -1.625F, 3.25F, 5.5F, 3.25F), c(97, 85, -1.625F, 3.9F, -1.625F, 3.25F, 0.75F, 3.25F, 0.15F), c(52, 75, -1.625F, -0.25F, -1.625F, 3.25F, 1.75F, 3.25F, 0.1F));
        PartDefinition shinR = p(legR, "shinR", 0, 5.5F, 0, c(85, 61, -1.5F, 0, -1.5F, 3, 4, 3));
        p(shinR, "footR", 0, 3.75F, 0, c(93, 74, -1.75F, -1.75F, -1.75F, 3.5F, 2, 3.5F), c(0, 75, -1.75F, 0.25F, -3, 3.5F, 0.75F, 4.75F), c(114, 37, -1.5F, -0.5F, -2.5F, 3, 0.75F, 1), c(24, 69, -1.875F, 1, -3.125F, 3.75F, 0.75F, 5));
        PartDefinition legL = p(all, "legL", 1.8F, 0, 0, c(86, 28, -1.625F, 0, -1.625F, 3.25F, 5.5F, 3.25F), c(97, 85, -1.625F, 3.9F, -1.625F, 3.25F, 0.75F, 3.25F, 0.15F), c(52, 75, -1.625F, -0.25F, -1.625F, 3.25F, 1.75F, 3.25F, 0.1F));
        PartDefinition shinL = p(legL, "shinL", 0, 5.5F, 0, c(85, 61, -1.5F, 0, -1.5F, 3, 4, 3));
        p(shinL, "footL", 0, 3.75F, 0, c(93, 74, -1.75F, -1.75F, -1.75F, 3.5F, 2, 3.5F), c(0, 75, -1.75F, 0.25F, -3, 3.5F, 0.75F, 4.75F), c(114, 37, -1.5F, -0.5F, -2.5F, 3, 0.75F, 1), c(24, 69, -1.875F, 1, -3.125F, 3.75F, 0.75F, 5));
        PartDefinition swordSky = r(root, "swordSky", -1.5F, 6, -11, 180, 0, 0);
        p(swordSky, "swordS", 0, 0, 0, c(30, 75, -0.5F, -2.25F, -0.5F, 1, 4.5F, 1), c(33, 89, -0.875F, 2.25F, -0.875F, 1.75F, 1.5F, 1.75F), c(75, 74, -2.5F, -5.75F, -1, 5, 3.75F, 2), c(40, 89, -4, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(40, 89, 2.5F, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(0, 0, -1.75F, -22.75F, -0.375F, 3.5F, 17, 0.75F), c(46, 89, -1.25F, -24.75F, -0.375F, 2.5F, 2, 0.75F), c(53, 89, -0.75F, -26.25F, -0.375F, 1.5F, 1.5F, 0.75F));
        PartDefinition swordSkyL = r(root, "swordSkyL", 1.5F, 6, -11, 180, 0, 0);
        p(swordSkyL, "swordSL", 0, 0, 0, c(30, 75, -0.5F, -2.25F, -0.5F, 1, 4.5F, 1), c(33, 89, -0.875F, 2.25F, -0.875F, 1.75F, 1.5F, 1.75F), c(75, 74, -2.5F, -5.75F, -1, 5, 3.75F, 2), c(40, 89, -4, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(40, 89, 2.5F, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(0, 0, -1.75F, -22.75F, -0.375F, 3.5F, 17, 0.75F), c(46, 89, -1.25F, -24.75F, -0.375F, 2.5F, 2, 0.75F), c(53, 89, -0.75F, -26.25F, -0.375F, 1.5F, 1.5F, 0.75F));
    }

    private void buildSword(PartDefinition root) {
        p(root, "sword", 0, 0, 0, c(30, 75, -0.5F, -2.25F, -0.5F, 1, 4.5F, 1), c(33, 89, -0.875F, 2.25F, -0.875F, 1.75F, 1.5F, 1.75F), c(75, 74, -2.5F, -5.75F, -1, 5, 3.75F, 2), c(40, 89, -4, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(40, 89, 2.5F, -4.75F, -0.625F, 1.5F, 2, 1.25F), c(0, 0, -1.75F, -22.75F, -0.375F, 3.5F, 17, 0.75F), c(46, 89, -1.25F, -24.75F, -0.375F, 2.5F, 2, 0.75F), c(53, 89, -0.75F, -26.25F, -0.375F, 1.5F, 1.5F, 0.75F));
    }
}
