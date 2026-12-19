package com.rmodded.towns;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.npc.Villager;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import org.joml.Vector3f;

/** Independent articulated parts for adult civilian geometry. */
final class CivilianModel extends HumanoidModel<Villager> {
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
    private int kit;

    CivilianModel() {
        super(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE,0),64,64).bakeRoot());
    }

    // Baked once per client. tools/civilian_model.py writes a count then four XYZ/UV vertices per quad.
    private static Face[][][] load() {
        Face[][][] kits = new Face[18][6][];
        try (var stream = CivilianModel.class.getResourceAsStream("/assets/rmodded/civilian.mesh.gz")) {
            if (stream == null) throw new IOException("Missing civilian geometry");
            try (var in = new DataInputStream(new GZIPInputStream(stream))) {
                for (var parts : kits) {
                    for (int i=0; i<parts.length; i++) {
                        int count=in.readUnsignedShort();
                        if(count>4096) throw new IOException("Invalid face count");
                        var faces = parts[i] = new Face[count];
                        for (int j=0; j<faces.length; j++) {
                            int shade = in.readUnsignedByte();
                            Vertex[] v = {new Vertex(in), new Vertex(in), new Vertex(in), new Vertex(in)};
                            var normal = v[1].minus(v[0]).cross(v[2].minus(v[0])).normalize();
                            faces[j] = new Face(v, normal, shade);
                        }
                    }
                }
                if (in.read()!=-1) throw new IOException("Unexpected trailing civilian geometry");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read civilian geometry", e);
        }
        return kits;
    }


    @Override public void setupAnim(Villager v,float walk,float speed,float age,float yaw,float pitch) {
        super.setupAnim(v,walk,speed,age,yaw,pitch);
        rightArm.y=leftArm.y=1F;
        rightArm.x=-4.97F; leftArm.x=4.97F;
        rightLeg.y=leftLeg.y=10.5F;
        rightLeg.x=-1.88F; leftLeg.x=1.88F;
        kit=CivilianWardrobe.kit(v);
    }

    @Override public void renderToBuffer(PoseStack pose,VertexConsumer out,int light,int overlay,int color) {
        pose.pushPose();
        // Align shorter preview rig boots to the vanilla model ground plane.
        pose.translate(0,(24F-22.13F)/16F,0);
        for(int i=0;i<bones.length;i++) {
            if(!bones[i].visible) continue;
            pose.pushPose();
            bones[i].translateAndRotate(pose);
            var matrix=pose.last();
            for(Face face:KITS[kit][i]) {
                int shade=face.shade;
                int tint=(color&0xff000000)|(((color>>>16&255)*shade/255)<<16)|
                    (((color>>>8&255)*shade/255)<<8)|((color&255)*shade/255);
                var n=face.normal;
                for(Vertex v:face.corners) {
                    out.addVertex(matrix,v.x,v.y,v.z).setColor(tint)
                        .setUv(v.u,v.v).setOverlay(overlay).setLight(light).setNormal(matrix,n.x,n.y,n.z);
                }
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
