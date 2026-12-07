package nl.townsandkingdoms.resonantarcana;

import net.minecraft.world.phys.Vec3;

final class BeamMesh {
   static void square(float width, float near, float length, float scroll, float repeats, BeamMesh.Vertex out) {
      if (width > 0.0F && length > near && !(near < 0.0F)) {
         float h = width * 0.5F;
         float v0 = scroll + near * repeats;
         float v1 = scroll + length * repeats;
         face(out, -h, -h, h, -h, near, length, v0, v1, 0.0F, -1.0F);
         face(out, h, -h, h, h, near, length, v0, v1, 1.0F, 0.0F);
         face(out, h, h, -h, h, near, length, v0, v1, 0.0F, 1.0F);
         face(out, -h, h, -h, -h, near, length, v0, v1, -1.0F, 0.0F);
      }
   }

   private static void face(BeamMesh.Vertex out, float x0, float y0, float x1, float y1, float near, float length, float v0, float v1, float nx, float ny) {
      out.emit(x0, y0, near, 0.0F, v0, nx, ny);
      out.emit(x1, y1, near, 1.0F, v0, nx, ny);
      out.emit(x1, y1, length, 1.0F, v1, nx, ny);
      out.emit(x0, y0, length, 0.0F, v1, nx, ny);
   }

   static float near(double cameraAlongBeam, boolean firstPerson) {
      return firstPerson ? (float)Math.max(0.0, cameraAlongBeam + 4.0) : 0.0F;
   }

   static Vec3 presentationStart(Vec3 start, Vec3 end, Vec3 cameraUp, boolean firstPerson) {
      if (!firstPerson) {
         return start;
      } else {
         Vec3 axis = end.subtract(start).normalize();
         Vec3 up = cameraUp.subtract(axis.scale(cameraUp.dot(axis))).normalize();
         return start.subtract(up.scale(0.48));
      }
   }

   private BeamMesh() {
   }

   @FunctionalInterface
   interface Vertex {
      void emit(float var1, float var2, float var3, float var4, float var5, float var6, float var7);
   }
}
