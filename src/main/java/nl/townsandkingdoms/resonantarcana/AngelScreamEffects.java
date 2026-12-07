package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.registries.ParticleRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

final class AngelScreamEffects {
   static void visual(ClientLevel level, SpellVisuals.Stage stage, Vec3 point, Vec3 end, double size) {
      TacticalSurfaces.update(level, Spell.ANGEL_SCREAM, stage, point, end, size);
      Vec3 axis = end.subtract(point).normalize();
      Vec3 side = axis.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      if (side.lengthSqr() < 0.01) {
         side = new Vec3(1.0, 0.0, 0.0);
      }

      Vec3 up = side.cross(axis).normalize();
      if (stage == SpellVisuals.Stage.FLIGHT) {
         for (int band = 0; band < 5; band++) {
            for (int i = 0; i < 96; i++) {
               double angle = (double)i * Math.PI / 48.0;
               double theta = (Math.PI / 3) - (double)band * 0.08;
               double r = Math.max(0.1, size - (double)band * 0.45);
               Vec3 radial = side.scale(Math.cos(angle) * Math.sin(theta) * r).add(up.scale(Math.sin(angle) * Math.sin(theta) * r));
               Vec3 q = point.add(axis.scale(Math.cos(theta) * r)).add(radial);
               NativeSpellEffects.tinted(
                  level,
                  (ParticleOptions)ParticleRegistry.WISP_PARTICLE.get(),
                  q,
                  q.subtract(point).normalize().scale(0.15),
                  10,
                  band == 0 ? 16773838 : 16761418,
                  0.9F
               );
            }
         }
      } else if (stage == SpellVisuals.Stage.IMPACT) {
         for (int i = 0; i < 32; i++) {
            double a = (double)i * Math.PI / 16.0;
            NativeSpellEffects.tinted(
               level,
               (ParticleOptions)ParticleRegistry.WISP_PARTICLE.get(),
               point.add(side.scale(Math.cos(a) * 0.7)).add(up.scale(Math.sin(a) * 0.7)),
               axis.scale(0.16),
               20,
               16771765,
               0.8F
            );
         }
      } else if (stage == SpellVisuals.Stage.AREA) {
         double time = (double)level.getGameTime() * 0.05;

         for (int ring = 0; ring < 2; ring++) {
            for (int i = 0; i < 24; i++) {
               double angle = (double)i * Math.PI / 12.0 + time * (double)(ring == 0 ? 1 : -1);
               Vec3 p = point.add(Math.cos(angle) * 0.65, ring == 0 ? 0.12 : 1.8, Math.sin(angle) * 0.65);
               NativeSpellEffects.tinted(level, (ParticleOptions)ParticleRegistry.WISP_PARTICLE.get(), p, Vec3.ZERO, 8, ring == 0 ? 16764758 : 16774619, 0.5F);
            }
         }
      } else if (stage == SpellVisuals.Stage.CHARGE || stage == SpellVisuals.Stage.CAST) {
         for (int i = 0; i < 24; i++) {
            double angle = (double)i * Math.PI / 12.0;
            Vec3 offset = side.scale(Math.cos(angle) * size * 0.6).add(up.scale(Math.sin(angle) * size * 0.6));
            NativeSpellEffects.point(level, ParticleTypes.END_ROD, point.add(offset), offset.scale(-0.04), 10, false);
         }
      }
   }

   private AngelScreamEffects() {
   }
}
