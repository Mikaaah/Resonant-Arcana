package nl.townsandkingdoms.resonantarcana;

import com.github.alexmodguy.alexscaves.client.model.TremorzillaBeamModel;
import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

final class TremorBeamRenderer {
   private static final TremorzillaBeamModel END = new TremorzillaBeamModel();

   private static ResourceLocation texture(int variant, String part) {
      String name = variant == 1 ? "tremorzilla_retro" : (variant == 2 ? "tremorzilla_tectonic" : "tremorzilla");
      return ResourceLocation.fromNamespaceAndPath("alexscaves", "textures/entity/tremorzilla/" + name + "_beam_" + part + ".png");
   }

   static void render(CaveVisual marker, float partial, float length, float near, float localScale, PoseStack pose, MultiBufferSource buffers) {
      float time = (float)marker.tickCount + partial;
      float fade = Math.clamp(time / 5.0F, 0.0F, 1.0F);
      float width = (marker.model() == 18 ? 2.1F : 0.8F) * localScale * fade * (1.0F + 0.035F * (float)Math.sin((double)time * 0.7));
      tube(pose, buffers.getBuffer(RenderType.entityTranslucentCull(texture(marker.variant(), "inner"))), length, near, 0.18F, width, 4, -time * 0.125F, 1.0F);
      tube(
         pose,
         buffers.getBuffer(RenderType.entityTranslucentCull(texture(marker.variant(), "outer"))),
         length,
         near,
         0.24F,
         width * 1.5F,
         8,
         -time * 0.25F,
         0.5F
      );
      pose.pushPose();
      pose.translate(0.0, 0.0, (double)length - 0.3);
      pose.mulPose(Axis.XP.rotationDegrees(90.0F));
      pose.scale(width, width, width);
      END.resetToDefaultPose();
      END.renderToBuffer(
         pose,
         buffers.getBuffer(ACRenderTypes.getTremorzillaBeam(texture(marker.variant(), "end_" + marker.tickCount / 2 % 3), false)),
         240,
         OverlayTexture.NO_OVERLAY,
         -1
      );
      pose.popPose();
   }

   private static void tube(PoseStack pose, VertexConsumer out, float length, float near, float start, float end, int sides, float scroll, float alpha) {
      if (!(length <= near)) {
         float radius = start + (end - start) * near / length;

         for (int i = 0; i < sides; i++) {
            double a = (double)i * Math.PI * 2.0 / (double)sides;
            double b = (double)(i + 1) * Math.PI * 2.0 / (double)sides;
            vertex(pose, out, (float)Math.cos(a) * radius, (float)Math.sin(a) * radius, near, (float)i / (float)sides, scroll + near * 0.3F, alpha);
            vertex(pose, out, (float)Math.cos(b) * radius, (float)Math.sin(b) * radius, near, (float)(i + 1) / (float)sides, scroll + near * 0.3F, alpha);
            vertex(pose, out, (float)Math.cos(b) * end, (float)Math.sin(b) * end, length, (float)(i + 1) / (float)sides, scroll + length * 0.3F, alpha);
            vertex(pose, out, (float)Math.cos(a) * end, (float)Math.sin(a) * end, length, (float)i / (float)sides, scroll + length * 0.3F, alpha);
         }
      }
   }

   private static void vertex(PoseStack pose, VertexConsumer out, float x, float y, float z, float u, float v, float alpha) {
      out.addVertex(pose.last().pose(), x, y, z)
         .setColor(1.0F, 1.0F, 1.0F, alpha)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(240)
         .setNormal(pose.last(), 0.0F, 1.0F, 0.0F);
   }

   private TremorBeamRenderer() {
   }
}
