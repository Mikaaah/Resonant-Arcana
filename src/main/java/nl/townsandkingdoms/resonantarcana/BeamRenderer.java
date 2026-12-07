package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class BeamRenderer {
    static boolean firstPerson(Entity caster) {
        Minecraft mc = Minecraft.getInstance();
        return mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == caster;
    }

    static float near(Entity caster, Vec3 start, Vec3 end) {
        Vec3 axis = end.subtract(start).normalize();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        return BeamMesh.near(camera.subtract(start).dot(axis), firstPerson(caster));
    }

    static Vec3 presentationStart(Entity caster, Vec3 start, Vec3 end) {
        Vector3f up = Minecraft.getInstance().gameRenderer.getMainCamera().getUpVector();
        return BeamMesh.presentationStart(start, end, new Vec3(up.x(), up.y(), up.z()), firstPerson(caster));
    }

    static Vec3 particleStart(Entity caster, Vec3 start, Vec3 end) {
        return start;
    }

    static void square(PoseStack pose, VertexConsumer out, float width, float near, float length, int r, int g, int b, int alpha, float scroll, float repeats) {
        BeamMesh.square(
            width,
            near,
            length,
            scroll,
            repeats,
            (x, y, z, u, v, nx, ny) -> out.addVertex(pose.last().pose(), x, y, z)
                .setColor(r, g, b, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(240)
                .setNormal(pose.last(), nx, ny, 0.0F)
        );
    }

    private BeamRenderer() {
    }
}
