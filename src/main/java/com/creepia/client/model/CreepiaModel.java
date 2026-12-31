package com.creepia.client.model;

import com.creepia.entity.AbstractCreepia;
import com.creepia.entity.CreepiaAction;
import com.creepia.entity.ElectrifiedCreepia;
import com.creepia.entity.SingularityCreepia;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class CreepiaModel extends EntityModel<AbstractCreepia> {
    private static final String[] FACES = {"neutral", "closed", "wink", "fierce", "hurt", "smile"};
    private static final String[] BACK_HAIR = {"A", "B", "C", "D", "E"}, SIDES = {"R", "L"};
    private static final float BLEND_TICKS = 4;

    private static final class Bone {
        final ModelPart part;
        final int index;

        Bone(ModelPart part, int index) {
            this.part = part;
            this.index = index * 9;
        }
    }

    private static final class Memory {
        int action;
        String played = "";
        float since = -100;
        final float[] from, shown;

        Memory(int size) {
            from = new float[size];
            shown = new float[size];
        }
    }

    private final ModelPart root;
    private final Map<String, Bone> bones = new HashMap<>();
    private final List<Bone> list = new ArrayList<>();
    private final float[] pose;
    private final Map<AbstractCreepia, Memory> memories = new WeakHashMap<>();
    private final Vector3f up = new Vector3f(0, 1, 0);
    private float partial;
    private boolean dying;

    public CreepiaModel(ModelPart root) {
        this.root = root;
        collect(root);
        pose = new float[list.size() * 9];
    }

    private void collect(ModelPart part) {
        part.children.forEach((name, child) -> {
            Bone bone = new Bone(child, list.size());
            list.add(bone);
            bones.put(name, bone);
            collect(child);
        });
    }

    public void setUp(PoseStack stack) {
        stack.last().normal().transform(up.set(0, 1, 0));
    }

    @Override
    public void prepareMobModel(AbstractCreepia entity, float walk, float walkAmount, float partial) {
        this.partial = partial;
    }

    @Override
    public void setupAnim(AbstractCreepia entity, float walk, float walkAmount, float age, float headYaw, float headPitch) {
        CreepiaAction action = entity.action();
        boolean idle = action == CreepiaAction.IDLE;
        String name = idle ? entity.idleAnimation() : entity.animation();
        Animation animation = Animations.get(name);
        if (animation == null) {
            return;
        }
        float time = idle ? age : entity.actionTime(partial);
        dying = entity.deathTime > 0;

        Memory memory = memories.computeIfAbsent(entity, e -> new Memory(pose.length));
        if (memory.action != entity.actionKey() || !memory.played.equals(name)) {
            memory.played = name;
            memory.action = entity.actionKey();
            memory.since = age;
            System.arraycopy(memory.shown, 0, memory.from, 0, pose.length);
        }
        java.util.Arrays.fill(pose, 0);
        animation.sample(time, (bone, channel, x, y, z) -> {
            int i = bones.get(bone).index + channel * 3;
            float base = channel == Animation.SCALE ? 1 : 0;
            pose[i] = x - base;
            pose[i + 1] = y - base;
            pose[i + 2] = z - base;
        });
        float blend = Mth.clamp((age - memory.since) / BLEND_TICKS, 0, 1);
        if (blend < 1) {
            blend = blend * blend * (3 - 2 * blend);
            for (int i = 0; i < pose.length; i++) {
                pose[i] = Mth.lerp(blend, memory.from[i], pose[i]);
            }
        }
        System.arraycopy(pose, 0, memory.shown, 0, pose.length);

        Animation parry = Animations.get("parry");
        float parried = entity.parryTime(partial);
        boolean parrying = parry != null && parried < parry.length;
        if (parrying) {
            float weight = Math.min(1, (parried + 0.5F) / 1.5F) * Mth.clamp((parry.length - parried) / 4, 0, 1);
            parry.sample(parried, (bone, channel, x, y, z) -> {
                int i = bones.get(bone).index + channel * 3;
                pose[i] = Mth.lerp(weight, pose[i], x);
                pose[i + 1] = Mth.lerp(weight, pose[i + 1], y);
                pose[i + 2] = Mth.lerp(weight, pose[i + 2], z);
            });
        }

        Animation devour = Animations.get("devour");
        float struck = entity instanceof SingularityCreepia singular && !dying ? singular.devourTime(partial) : Float.MAX_VALUE;
        boolean devouring = devour != null && struck < devour.length;
        if (devouring) {
            devour.sample(struck, (bone, channel, x, y, z) -> {
                if (channel == Animation.ROTATION) {
                    add(bone, x, y, z);
                }
            });
        }

        if (idle && !(entity instanceof SingularityCreepia)) {
            walk(walk, Math.min(1, walkAmount), entity.sword());
        }
        if (!devouring && !(entity instanceof SingularityCreepia singular && singular.isAsleep())) {
            look(action, headYaw, headPitch);
        }
        if (action == CreepiaAction.OVERLOAD && entity instanceof ElectrifiedCreepia electrified) {
            follow(electrified, time);
        }
        cloth(entity, age);

        for (Bone bone : list) {
            PartPose bind = bone.part.getInitialPose();
            int i = bone.index;
            bone.part.setPos(bind.x + pose[i + 3], bind.y + pose[i + 4], bind.z + pose[i + 5]);
            bone.part.setRotation(bind.xRot + pose[i] * Mth.DEG_TO_RAD, bind.yRot + pose[i + 1] * Mth.DEG_TO_RAD, bind.zRot + pose[i + 2] * Mth.DEG_TO_RAD);
            bone.part.xScale = 1 + pose[i + 6];
            bone.part.yScale = 1 + pose[i + 7];
            bone.part.zScale = 1 + pose[i + 8];
        }

        String hood = animation.hood(time);
        if (hood == null) {
            hood = entity.hood();
        }
        boolean hoodUp = !hood.equals("down");
        show("hoodOpen", hood.equals("up"));
        show("hoodDeep", hood.equals("deep"));
        show("hoodUp", hoodUp);
        show("collarUp", hoodUp);
        show("hoodDown", !hoodUp);
        show("hairBack", !hoodUp);
        String face = devouring ? devour.face(struck) : parrying ? parry.face(parried) : idle && entity.hurtTime > 4 ? "hurt" : animation.face(time);
        for (String f : FACES) {
            show("face_" + f, f.equals(face));
        }
        String sword = animation.sword(time);
        if (sword == null) {
            sword = entity.sword();
        }
        if (parrying && sword.equals("back")) {
            sword = "hand";
        }
        boolean dual = sword.equals("dual"), ground = sword.equals("ground");
        show("swordHand", dual || sword.equals("hand"));
        show("swordHandL", dual);
        show("greatHand", sword.equals("great"));
        show("swordSky", ground || sword.equals("sky"));
        show("swordSkyL", ground);
        show("swordBack", sword.equals("back"));
    }

    private void walk(float walk, float amount, String sword) {
        float phase = walk * 0.75F, swing = Mth.cos(phase) * 34 * amount;
        add("legR", swing, 0, 0);
        add("legL", -swing, 0, 0);
        add("shinR", Math.max(0, Mth.sin(phase)) * 44 * amount, 0, 0);
        add("shinL", Math.max(0, -Mth.sin(phase)) * 44 * amount, 0, 0);
        add("torso", 5 * amount, -swing * 0.10F, Mth.cos(phase) * 1.6F * amount);
        add("head", -4 * amount, swing * 0.10F, -Mth.cos(phase) * 1.6F * amount);
        move("all", 0, (Math.abs(Mth.sin(phase)) * -0.9F + 0.35F) * amount, 0);
        if (!sword.equals("none")) {
            add("armR", swing * 0.12F, 0, 0);
        }
        if (sword.equals("dual")) {
            add("armL", -swing * 0.12F, 0, 0);
        }
    }

    private void look(CreepiaAction action, float yaw, float pitch) {
        float weight = switch (action) {
            case IDLE -> 1;
            case FAN, COUNTER, X_BLAST, WINK, SLASH, THROW, CATCH, DASH, FLURRY, RIFT -> 0.6F;
            default -> 0;
        };
        add("head", Mth.clamp(pitch, -50, 45) * weight * 0.8F, Mth.clamp(Mth.wrapDegrees(yaw), -65, 65) * weight, 0);
    }

    private void follow(ElectrifiedCreepia entity, float time) {
        float weight = Mth.clamp((time - ElectrifiedCreepia.BEAM_FROM + 6) / 6, 0, 1) * Mth.clamp((ElectrifiedCreepia.BEAM_TO + 8 - time) / 8, 0, 1);
        float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(entity.aim(partial).y, -1, 1))) * weight;
        add("torso", pitch * 0.25F, 0, 0);
        add("armR", pitch * 0.75F, 0, 0);
        add("armL", pitch * 0.75F, 0, 0);
        add("head", pitch * 0.4F, 0, 0);
    }

    public CreepiaModel withoutFace() {
        bones.get("head").part.skipDraw = true;
        for (String face : FACES) {
            bones.get("face_" + face).part.skipDraw = true;
        }
        return this;
    }

    public void renderHead(PoseStack stack, VertexConsumer buffer, int light, int overlay, String hood) {
        for (Bone bone : list) {
            bone.part.resetPose();
        }
        show("hoodUp", true);
        show("hoodOpen", hood.equals("up"));
        show("hoodDeep", hood.equals("deep"));
        show("hairBack", false);
        for (String side : SIDES) {
            show("lock" + side + "2", false);
        }
        for (String f : FACES) {
            show("face_" + f, f.equals("neutral"));
        }
        ModelPart head = bones.get("head").part;
        head.setPos(0, 0, 0);
        head.render(stack, new SoftNormals(buffer, up), light, overlay, 1, 1, 1, 1);
    }

    public void toHand(PoseStack stack, String side) {
        to(stack, "all", "torso", "arm" + side, "foreArm" + side, "hand" + side);
        stack.translate(0, 1.5F / 16, 0);
    }

    public void toHead(PoseStack stack) {
        to(stack, "all", "torso", "head");
    }

    private void to(PoseStack stack, String... way) {
        for (String bone : way) {
            bones.get(bone).part.translateAndRotate(stack);
        }
    }

    private void cloth(AbstractCreepia entity, float age) {
        float right = rx("legR"), left = rx("legL");
        add("skirtFR", Mth.clamp((right + 18) * 0.9F, -80, 0), 0, 0);
        add("skirtFL", Mth.clamp((left + 18) * 0.9F, -80, 0), 0, 0);
        add("skirtBR", Mth.clamp((right - 18) * 0.9F, 0, 70), 0, 0);
        add("skirtBL", Mth.clamp((left - 18) * 0.9F, 0, 70), 0, 0);

        float tilt = rx("torso") + rx("head") + Mth.clamp(rx("all"), -60, 0);
        float yaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        double dx = entity.getX() - entity.xo, dz = entity.getZ() - entity.zo, dy = entity.getY() - entity.yo;
        float ahead = (float) Mth.clamp((-Mth.sin(yaw) * dx + Mth.cos(yaw) * dz) * 130, -20, 48);
        float lift = (float) Mth.clamp(-dy * 60, 0, 60);
        float turn = Mth.clamp(Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO), -20, 20);
        float back = Mth.clamp(-tilt, 0, 70) * 0.7F - Mth.clamp((tilt - 30) * 0.3F, 0, 12) + ahead + lift;
        for (int i = 0; i < BACK_HAIR.length; i++) {
            float sway = Mth.sin(age * 0.07F + i * 0.9F);
            add("back" + BACK_HAIR[i] + "1", back + sway * 1.2F, 0, turn * 0.8F + sway * 0.6F);
            add("back" + BACK_HAIR[i] + "2", back * 0.12F + Mth.sin(age * 0.07F + i * 0.9F - 0.8F) * 2, 0, turn * 0.5F);
            add("back" + BACK_HAIR[i] + "3", Mth.sin(age * 0.07F + i * 0.9F - 1.6F) * 2.6F, 0, turn * 0.4F);
        }
        for (String side : SIDES) {
            float sway = Mth.sin(age * 0.06F + (side.equals("R") ? 0 : 1.3F));
            add("lock" + side + "1", Mth.clamp(-tilt * 0.8F, -60, 12) + ahead * 0.35F + sway, 0, turn * 0.4F);
            add("lock" + side + "2", ahead * 0.2F + sway * 1.5F, 0, turn * 0.3F);
        }
        add("ahoge", Mth.sin(age * 0.09F) * 2.5F - ahead * 0.4F, 0, turn * 0.5F + Mth.sin(age * 0.05F) * 2);
    }

    private float rx(String bone) {
        return pose[bones.get(bone).index];
    }

    private void add(String bone, float x, float y, float z) {
        int i = bones.get(bone).index;
        pose[i] += x;
        pose[i + 1] += y;
        pose[i + 2] += z;
    }

    private void move(String bone, float x, float y, float z) {
        int i = bones.get(bone).index;
        pose[i + 3] += x;
        pose[i + 4] += y;
        pose[i + 5] += z;
    }

    private void show(String bone, boolean visible) {
        bones.get(bone).part.visible = visible;
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        if (dying) {
            overlay = OverlayTexture.pack(overlay & 0xFFFF, OverlayTexture.v(false));
        }
        root.render(stack, new SoftNormals(buffer, up), light, overlay, r, g, b, a);
    }
}
