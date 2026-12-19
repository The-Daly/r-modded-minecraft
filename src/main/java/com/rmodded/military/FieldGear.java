package com.rmodded.military;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.joml.Vector3f;

/** Retain vanilla animation pivots, arm poses and hand transforms for held items. */
final class FieldGear extends HumanoidModel<Marine> {
    private record Vertex(float x, float y, float z, float u, float v) {
        Vertex(DataInputStream in) throws IOException {
            this(in.readFloat()/16, in.readFloat()/16, in.readFloat()/16, in.readFloat(), in.readFloat());
        }

        Vector3f minus(Vertex other) {
            return new Vector3f(x-other.x, y-other.y, z-other.z);
        }
    }

    private record Face(Vertex[] corners, Vector3f normal, int shade) {}
    private static final Face[][][] KITS = load();
    private final ModelPart[] bones = {head, body, rightArm, leftArm, rightLeg, leftLeg};
    private int kit, badge, unit, standing;
    private boolean fieldGrip;

    FieldGear() {
        super(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot());
    }

    // Baked once per client. tools/soldier_mesh.py writes a count then four XYZ/UV vertices per quad.
    private static Face[][][] load() {
        Face[][][] kits = new Face[4][6][];
        try (var stream = FieldGear.class.getResourceAsStream("/assets/rmodded/soldier.mesh.gz")) {
            if (stream == null) throw new IOException("Missing soldier geometry");
            try (var in = new DataInputStream(new GZIPInputStream(stream))) {
                for (var parts : kits) {
                    for (int i=0; i<parts.length; i++) {
                        var faces = parts[i] = new Face[in.readUnsignedShort()];
                        for (int j=0; j<faces.length; j++) {
                            int shade = in.readUnsignedByte();
                            Vertex[] v = {new Vertex(in), new Vertex(in), new Vertex(in), new Vertex(in)};
                            var normal = v[1].minus(v[0]).cross(v[2].minus(v[0])).normalize();
                            faces[j] = new Face(v, normal, shade);
                        }
                    }
                }
                if (in.read()!=-1) throw new IOException("Unexpected trailing soldier geometry");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read soldier geometry", e);
        }
        return kits;
    }

    @Override public void setupAnim(Marine marine, float walk, float speed, float age, float yaw, float pitch) {
        rightArm.z = leftArm.z = 0;
        super.setupAnim(marine,walk,speed,age,yaw,pitch);
        // Bring shoulders forward with the weapon so the forearms clear the carrier.
        if (rightArmPose == ArmPose.CROSSBOW_HOLD) {
            rightArm.z = -1.45F;
            leftArm.z = -1.45F;
        }
        fieldGrip = false;
        if (rightArmPose == ArmPose.CROSSBOW_HOLD && marine.getMainArm() == HumanoidArm.RIGHT) {
            var model = Minecraft.getInstance().getItemRenderer().getModel(
                marine.getMainHandItem(), marine.level(), marine, marine.getId());
            var transform = model.getTransforms().getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
            fieldGrip = transform.rotation.equals(75F,0F,0F);
            fieldGrip = fieldGrip && transform.translation.equals(0F,3F/16,0F)
                && transform.scale.equals(.85F,.85F,.85F);
        }
        kit = marine.kit();
        badge = marine.trim();
        unit = marine.unitColor();
        standing = marine.standingColor();
    }

    @Override public void translateToHand(HumanoidArm arm, PoseStack pose) {
        super.translateToHand(arm, pose);
        if (!fieldGrip || arm != HumanoidArm.RIGHT) return;
        // Anchor the V5/V6 mesh at the palm. Undo the inward crossbow yaw,
        // then compensate for the item layer and the OBJ display transform.
        pose.translate(-1/16F, 8/16F, 0);
        pose.mulPose(Axis.XP.rotation(-rightArm.xRot));
        pose.mulPose(Axis.YP.rotation(head.yRot - rightArm.yRot));
        pose.mulPose(Axis.XP.rotation(head.xRot));
        pose.translate(0, -2.1F/16, -3.5F/16);
        pose.mulPose(Axis.XP.rotationDegrees(-105));
        pose.translate(1/16F, -5/16F, -10/16F);
        pose.mulPose(Axis.XP.rotationDegrees(90));
    }

    @Override public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int color) {
        for (int i=0; i<bones.length; i++) {
            if (!bones[i].visible) continue;
            pose.pushPose();
            bones[i].translateAndRotate(pose);
            var matrix = pose.last();
            for (Face face : KITS[kit][i]) {
                int tint = switch (face.shade) {
                    case 0 -> badge;
                    case 1 -> unit;
                    case 2 -> standing;
                    default -> 0xff000000 | face.shade*0x010101;
                };
                var n = face.normal;
                for (Vertex v : face.corners) {
                    out.addVertex(matrix,v.x,v.y,v.z).setColor((color & 0xff000000) | (tint & 0xffffff))
                        .setUv(v.u,v.v).setOverlay(overlay).setLight(light).setNormal(matrix,n.x,n.y,n.z);
                }
            }
            pose.popPose();
        }
    }
}
