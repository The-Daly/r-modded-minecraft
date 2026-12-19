package com.rmodded.military;

import com.mojang.blaze3d.vertex.PoseStack;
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
    private int kit, badge;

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
        kit = marine.kit();
        badge = marine.trim();
    }

    @Override public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int color) {
        for (int i=0; i<bones.length; i++) {
            if (!bones[i].visible) continue;
            pose.pushPose();
            bones[i].translateAndRotate(pose);
            var matrix = pose.last();
            for (Face face : KITS[kit][i]) {
                int tint = face.shade==0 ? badge : 0xff000000 | face.shade*0x010101;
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
