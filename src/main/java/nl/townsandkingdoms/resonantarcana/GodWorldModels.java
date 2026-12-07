package nl.townsandkingdoms.resonantarcana;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

final class GodWorldModels {
    private static final ResourceLocation SUN = vanilla("environment/sun");
    private static final ResourceLocation MOON = vanilla("environment/moon_phases");
    private static final ResourceLocation PETAL = vanilla("block/red_mushroom_block");
    private static final ResourceLocation FLESH = vanilla("block/mushroom_stem");
    private static final ResourceLocation THROAT = vanilla("block/brown_mushroom_block");
    private static final ResourceLocation ROOT = vanilla("block/moss_block");

    private static ResourceLocation vanilla(String name) {
        return ResourceLocation.withDefaultNamespace("textures/" + name + ".png");
    }

    static void render(Spell spell, double progress, boolean charge, double age, double unfold, double fade, PoseStack pose, MultiBufferSource buffers) {
        if (!(fade <= 0.0)) {
            double ticks = progress * spell.duration();
            pose.pushPose();
            double grow = charge ? 0.3 + 0.35 * progress : Math.min(1.0, 0.35 + ticks / 55.0);
            switch (spell) {
                case SOLAR_SUPERNOVA:
                    if (charge || !(ticks >= 105.0)) {
                        double size = charge ? 7.0 * grow : 8.0 + Math.min(8.0, ticks * 0.08);
                        celestial(pose, buffers, SUN, new Vec3(0.0, charge ? 11.0 : 18.0, 0.0), size, 0.0F, 0.0F, 1.0F, 1.0F, -1);
                    }
                    break;
                case PLANETARY_POLARITY:
                    if (charge || !(ticks >= 120.0)) {
                        double fall = Math.clamp((ticks - 60.0) / 60.0, 0.0, 1.0);
                        double y = charge ? 15.0 : 42.0 - 35.0 * fall * fall;
                        celestial(pose, buffers, MOON, new Vec3(0.0, y, 0.0), charge ? 7.0 * grow : 12.0, 0.0F, 0.0F, 0.25F, 0.5F, -1);
                    }
                    break;
                case FORSAKEN_ECLIPSE:
                    if (charge || !(ticks >= 120.0)) {
                        double t = charge ? progress * 0.25 : Math.clamp(ticks / 120.0, 0.0, 1.0);
                        double apart = 17.0 * (1.0 - t * t);
                        celestial(
                            pose,
                            buffers,
                            SUN,
                            new Vec3(-apart, 18.0 + Math.sin(t * Math.PI) * 4.0, 0.0),
                            charge ? 5.0 * grow : 9.0,
                            0.0F,
                            0.0F,
                            1.0F,
                            1.0F,
                            -1
                        );
                        celestial(
                            pose,
                            buffers,
                            MOON,
                            new Vec3(apart, 18.0 - Math.sin(t * Math.PI) * 4.0, 0.0),
                            charge ? 5.0 * grow : 9.0,
                            0.0F,
                            0.0F,
                            0.25F,
                            0.5F,
                            -1
                        );
                    }
                    break;
                case PRIMORDIAL_SOVEREIGN:
                    pose.scale((float)grow, (float)grow, (float)grow);
                    volcano(pose, buffers);
                    break;
                case VERDANT_AWAKENING:
                    pose.scale((float)grow, (float)grow, (float)grow);
                    rafflesia(pose, buffers, age);
            }

            pose.popPose();
        }
    }

    private static void volcano(PoseStack pose, MultiBufferSource buffers) {
        ResourceLocation basalt = vanilla("block/smooth_basalt");
        ResourceLocation magma = vanilla("block/magma");

        for (int tier = 0; tier < 5; tier++) {
            double radius = 8.0 - tier * 1.25;

            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8.0;
                Vec3 c = polar(a, radius, 0.8 + tier * 0.85);
                cube(pose, buffers, basalt, c, 2.9, 0.0F, 0.0F, 1.0F, 1.0F, tier % 2 == 0 ? -6184536 : -9211011);
            }
        }

        for (int stream = 0; stream < 5; stream++) {
            for (int step = 0; step < 6; step++) {
                double radius = 2.5 + step * 1.15;
                double a = stream * Math.PI * 2.0 / 5.0;
                cube(pose, buffers, magma, polar(a, radius, 4.9 - step * 0.58), 1.1, 0.0F, 0.0F, 1.0F, 1.0F, -1);
            }
        }

        cube(pose, buffers, magma, new Vec3(0.0, 4.7, 0.0), 3.2, 0.0F, 0.0F, 1.0F, 1.0F, -1);
    }

    private static void celestial(
        PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, Vec3 center, double side, float u0, float v0, float u1, float v1, int color
    ) {
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        VertexConsumer out = buffers.getBuffer(RenderType.eyes(texture));
        double h = side / 2.0;
        float du = (u1 - u0) * 0.34375F;
        float dv = (v1 - v0) * 0.34375F;
        quad(pose, out, new Vec3(-h, -h, 0.0), new Vec3(h, -h, 0.0), new Vec3(h, h, 0.0), new Vec3(-h, h, 0.0), u0 + du, v0 + dv, u1 - du, v1 - dv, color);
        pose.popPose();
    }

    private static void cube(
        PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, Vec3 c, double side, float u0, float v0, float u1, float v1, int color
    ) {
        double h = side / 2.0;
        Vec3[] p = new Vec3[8];

        for (int i = 0; i < 8; i++) {
            p[i] = c.add((i & 1) == 0 ? -h : h, (i & 2) == 0 ? -h : h, (i & 4) == 0 ? -h : h);
        }

        int[][] faces = new int[][]{{0, 1, 3, 2}, {5, 4, 6, 7}, {4, 0, 2, 6}, {1, 5, 7, 3}, {2, 3, 7, 6}, {4, 5, 1, 0}};
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));

        for (int[] f : faces) {
            quad(pose, out, p[f[0]], p[f[1]], p[f[2]], p[f[3]], u0, v0, u1, v1, color);
        }
    }

    private static void rafflesia(PoseStack pose, MultiBufferSource buffers, double age) {
        VertexConsumer root = buffers.getBuffer(RenderType.entityCutoutNoCull(ROOT));

        for (int leaf = 0; leaf < 7; leaf++) {
            double a = leaf * Math.PI * 2.0 / 7.0;
            Vec3 center = new Vec3(0.0, 0.15, 0.0);
            Vec3 tip = polar(a, 11.0, 0.2);
            Vec3 l = polar(a - 0.3, 7.0, 0.7);
            Vec3 r = polar(a + 0.3, 7.0, 0.7);
            quad(pose, root, center, l, tip, r, 0.0F, 0.0F, 1.0F, 1.0F, -8931749);
        }

        VertexConsumer red = buffers.getBuffer(RenderType.entityCutoutNoCull(PETAL));

        for (int petal = 0; petal < 5; petal++) {
            double a = petal * Math.PI * 2.0 / 5.0;
            Vec3 dir = polar(a, 1.0, 0.0);
            Vec3 side = polar(a + (Math.PI / 2), 1.0, 0.0);

            for (int seg = 0; seg < 14; seg++) {
                double t0 = seg / 14.0;
                double t1 = (seg + 1) / 14.0;
                double r0 = 2.1 + 7.8 * t0;
                double r1 = 2.1 + 7.8 * t1;
                double w0 = 0.6 + 3.7 * Math.pow(Math.sin(t0 * Math.PI), 0.72);
                double w1 = 0.6 + 3.7 * Math.pow(Math.sin(t1 * Math.PI), 0.72);
                double y0 = 2.1 + Math.sin(t0 * Math.PI) * 1.7 - t0 * 1.9;
                double y1 = 2.1 + Math.sin(t1 * Math.PI) * 1.7 - t1 * 1.9;
                Vec3 c0 = dir.scale(r0).add(0.0, y0, 0.0);
                Vec3 c1 = dir.scale(r1).add(0.0, y1, 0.0);
                Vec3 l0 = c0.subtract(side.scale(w0));
                Vec3 r0p = c0.add(side.scale(w0));
                Vec3 l1 = c1.subtract(side.scale(w1));
                Vec3 r1p = c1.add(side.scale(w1));
                quad(pose, red, l0, l1, r1p, r0p, 0.0F, (float)t0, 1.0F, (float)t1, -1921119);
                quad(
                    pose,
                    red,
                    l0.add(0.0, -0.5, 0.0),
                    r0p.add(0.0, -0.5, 0.0),
                    r1p.add(0.0, -0.5, 0.0),
                    l1.add(0.0, -0.5, 0.0),
                    0.0F,
                    (float)t0,
                    1.0F,
                    (float)t1,
                    -6005424
                );
                quad(pose, red, l0.add(0.0, -0.5, 0.0), l1.add(0.0, -0.5, 0.0), l1, l0, 0.0F, 0.0F, 1.0F, 1.0F, -4687511);
                quad(pose, red, r0p, r1p, r1p.add(0.0, -0.5, 0.0), r0p.add(0.0, -0.5, 0.0), 0.0F, 0.0F, 1.0F, 1.0F, -4687511);
            }
        }

        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24.0;
            double b = (i + 1) * Math.PI / 24.0;
            quad(pose, red, polar(a, 3.3, 1.2), polar(b, 3.3, 1.2), polar(b, 2.9, 3.3), polar(a, 2.9, 3.3), 0.0F, 0.0F, 1.0F, 1.0F, -1);
        }

        VertexConsumer flesh = buffers.getBuffer(RenderType.entityCutoutNoCull(FLESH));

        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24.0;
            double b = (i + 1) * Math.PI / 24.0;
            quad(pose, flesh, polar(a, 2.9, 3.3), polar(b, 2.9, 3.3), polar(b, 1.65, 3.1), polar(a, 1.65, 3.1), 0.0F, 0.0F, 1.0F, 1.0F, -1522010);
        }

        VertexConsumer dark = buffers.getBuffer(RenderType.entityCutoutNoCull(THROAT));

        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24.0;
            double b = (i + 1) * Math.PI / 24.0;
            quad(pose, dark, polar(a, 1.65, 3.1), polar(b, 1.65, 3.1), polar(b, 1.3, 0.7), polar(a, 1.3, 0.7), 0.0F, 0.0F, 1.0F, 1.0F, -9420495);
            quad(
                pose,
                dark,
                Vec3.ZERO.add(0.0, 0.7, 0.0),
                polar(a, 1.3, 0.7),
                polar(b, 1.3, 0.7),
                Vec3.ZERO.add(0.0, 0.7, 0.0),
                0.0F,
                0.0F,
                1.0F,
                1.0F,
                -10801112
            );
        }

        for (int i = 0; i < 17; i++) {
            double a = i * 2.39996;
            double r = Math.sqrt(i / 17.0) * 1.05;
            cube(pose, buffers, FLESH, polar(a, r, 1.1 + 0.25 * Math.sin(i)), 0.18, 0.0F, 0.0F, 1.0F, 1.0F, -2051182);
        }
    }

    private static Vec3 polar(double a, double r, double y) {
        return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
    }

    private static void quad(PoseStack p, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, int color) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a)).normalize();
        vertex(p, out, a, u0, v1, color, normal);
        vertex(p, out, b, u1, v1, color, normal);
        vertex(p, out, c, u1, v0, color, normal);
        vertex(p, out, d, u0, v0, color, normal);
    }

    private static void vertex(PoseStack p, VertexConsumer out, Vec3 v, float u, float texV, int color, Vec3 n) {
        out.addVertex(p.last().pose(), (float)v.x, (float)v.y, (float)v.z)
            .setColor(color)
            .setUv(u, texV)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(p.last(), (float)n.x, (float)n.y, (float)n.z);
    }

    private GodWorldModels() {
    }
}
