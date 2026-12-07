package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.registries.ParticleRegistry;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class CavesClientEffects {
   private static final Map<String, ParticleOptions> OPTIONS = new HashMap<>();
   private static final ArrayList<Long> CLOUDS = new ArrayList<>();
   private static ClientLevel world;

   private static ParticleOptions particle(String id) {
      return OPTIONS.computeIfAbsent(id, key -> {
         ParticleType<?> type = (ParticleType<?>)BuiltInRegistries.PARTICLE_TYPE.get(ResourceLocation.fromNamespaceAndPath("alexscaves", key));
         return type instanceof SimpleParticleType simple ? simple : ParticleTypes.END_ROD;
      });
   }

   static void mushroom(ClientLevel level, Vec3 p) {
      if (world != level) {
         world = level;
         CLOUDS.clear();
         OPTIONS.clear();
      }

      CLOUDS.removeIf(t -> t < level.getGameTime());
      if (CavesCompat.available() && CLOUDS.size() < 2) {
         nativePoint("mushroom_cloud", p, new Vec3(1.1, 0.0, 0.0), false);
         CLOUDS.add(level.getGameTime() + 180L);
      }
   }

   private static void nativePoint(String id, Vec3 p, Vec3 parameters, boolean boundary) {
      NativeSpellEffects.nativeParticle(particle(id), p, id.equals("proton") ? p : parameters, boundary);
   }

   static void expansion(Spell s, Vec3 p, Vec3 velocity) {
      nativePoint(main(s), p, velocity, false);
   }

   private static String main(Spell s) {
      String var1 = s.definition.area();

      return switch (var1) {
         case "magnetic_caves" -> "scarlet_magnetic_flow";
         case "primordial_caves" -> s == Spell.LUX_EXTINCTION ? "luxtructosaurus_ash" : "amber_explosion";
         case "toxic_caves" -> s == Spell.ACID_GLOB ? "acid_bubble" : "proton";
         case "abyssal_chasm" -> "deep_one_magic";
         case "forlorn_hollows" -> "underzealot_magic";
         default -> "sugar_flake";
      };
   }

   static void visual(ClientLevel level, Spell s, SpellVisuals.Stage stage, Vec3 p, Vec3 end, double radius) {
      if (world != level) {
         world = level;
         CLOUDS.clear();
         OPTIONS.clear();
      }

      CLOUDS.removeIf(t -> t < level.getGameTime());
      double time = (double)level.getGameTime() * 0.13;
      Vec3 dir = end.subtract(p).normalize();
      if (dir.lengthSqr() < 0.01) {
         dir = new Vec3(0.0, 0.0, 1.0);
      }

      String id = main(s);
      boolean magnetic = s.definition.area().equals("magnetic_caves");
      if (stage != SpellVisuals.Stage.RITUAL_END) {
         if (stage != SpellVisuals.Stage.RITUAL_TARGET && stage != SpellVisuals.Stage.AREA) {
            if (stage == SpellVisuals.Stage.CHARGE && s == Spell.TREMORZILLA_BREATH) {
               int variant = (int)Math.clamp(Math.floor((radius - 0.6 + 1.0E-5) / 3.0), 0.0, 2.0);
               int rgb = variant == 1 ? 15239679 : (variant == 2 ? 16753991 : 7601992);

               for (int arm = 0; arm < 3; arm++) {
                  for (int i = 0; i < 16; i++) {
                     double t = (double)i / 16.0;
                     double a = time + (double)arm * Math.PI * 2.0 / 3.0 + t * 6.0;
                     double r = (1.0 - t) * 2.0 + 0.3;
                     Vec3 offset = new Vec3(Math.cos(a) * r, (1.0 - t) * 3.0, Math.sin(a) * r);
                     NativeSpellEffects.tinted(level, (ParticleOptions)ParticleRegistry.WISP_PARTICLE.get(), p.add(offset), offset.scale(-0.06), 12, rgb, 0.8F);
                  }
               }
            } else if (stage != SpellVisuals.Stage.CHARGE && stage != SpellVisuals.Stage.CAST) {
               if (stage != SpellVisuals.Stage.LINK || s != Spell.TREMORZILLA_BREATH) {
                  if (stage == SpellVisuals.Stage.LINK) {
                     int steps = (int)Math.clamp(p.distanceTo(end) * 1.6, 16.0, 96.0);
                     Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                     if (side.lengthSqr() < 0.01) {
                        side = new Vec3(1.0, 0.0, 0.0);
                     }

                     Vec3 up = side.cross(dir).normalize();

                     for (int i = 0; i <= steps; i++) {
                        for (int arm = 0; arm < 2; arm++) {
                           double t = (double)i / (double)steps;
                           double a = time + t * 30.0 + (double)arm * Math.PI;
                           Vec3 q = p.lerp(end, t).add(side.scale(Math.cos(a) * radius * 0.5)).add(up.scale(Math.sin(a) * radius * 0.5));
                           if ((!magnetic || i % 6 == 0) && (magnetic || i % 3 == 0)) {
                              nativePoint(
                                 magnetic ? (arm == 0 ? "scarlet_magnetic_flow" : "azure_magnetic_flow") : "proton",
                                 q,
                                 magnetic ? p.lerp(end, Math.min(1.0, t + 0.08)) : dir.scale(0.2),
                                 false
                              );
                           }
                        }
                     }

                     if (!magnetic) {
                        nativePoint("tremorzilla_explosion", end, Vec3.ZERO, false);
                     }
                  } else if (stage == SpellVisuals.Stage.STRIKE && s == Spell.LUX_EXTINCTION) {
                     for (int i = 0; i < 24; i++) {
                        double a = (double)i * Math.PI / 12.0;
                        nativePoint("tephra_flame", p.add(Math.cos(a) * 2.5, 0.1, Math.sin(a) * 2.5), new Vec3(0.0, 0.02, 0.0), false);
                     }
                  } else if (stage == SpellVisuals.Stage.STRIKE && s == Spell.FORSAKEN_SONAR) {
                     sonar(p, dir, true);
                  } else if (stage == SpellVisuals.Stage.FLIGHT && s == Spell.POLARITY_BOLT) {
                     for (int i = 0; i < 10; i++) {
                        Vec3 q = p.subtract(dir.scale((double)i * 0.12));
                        NativeSpellEffects.tinted(
                           level, (ParticleOptions)ParticleRegistry.ELECTRICITY_PARTICLE.get(), q, Vec3.ZERO, 8, i % 2 == 0 ? 16737877 : 5618687, 0.5F
                        );
                     }
                  } else if (stage == SpellVisuals.Stage.FLIGHT) {
                     for (int i = 0; i < 12; i++) {
                        Vec3 q = p.subtract(dir.scale((double)i * 0.12)).add(Math.sin(time + (double)i) * 0.12, Math.cos(time + (double)i) * 0.12, 0.0);
                        nativePoint(magnetic ? (i % 2 == 0 ? "scarlet_magnetic_flow" : "azure_magnetic_flow") : id, q, magnetic ? p : dir.scale(-0.025), false);
                     }

                     if (s == Spell.HULLBREAKER_SURGE) {
                        nativePoint("big_splash", p, new Vec3(0.6, 0.0, 0.0), false);

                        for (int i = 0; i < 6; i++) {
                           nativePoint("water_foam", p.add((double)(i - 3), 0.1, 0.0), dir.scale(0.15), false);
                        }
                     }
                  } else if (stage == SpellVisuals.Stage.IMPACT || stage == SpellVisuals.Stage.HIT || stage == SpellVisuals.Stage.TRAIL_BURST) {
                     if (s == Spell.NUCLEAR_STRIKE) {
                        if (stage == SpellVisuals.Stage.IMPACT && CLOUDS.size() < 2) {
                           nativePoint("mushroom_cloud", p, new Vec3(1.3, 0.0, 0.0), false);
                           CLOUDS.add(level.getGameTime() + 180L);
                        }
                     } else {
                        if (s == Spell.HULLBREAKER_SURGE && stage == SpellVisuals.Stage.IMPACT) {
                           nativePoint("big_splash", p, new Vec3(1.4, 0.0, 0.0), false);
                        }

                        if (s == Spell.ABYSSAL_DELUGE && stage == SpellVisuals.Stage.IMPACT) {
                           nativePoint("big_splash", p, new Vec3(1.5, 0.0, 0.0), false);
                        }

                        if (s == Spell.FORLORN_RECKONING) {
                           for (int i = 0; i < 8; i++) {
                              double a = (double)i * Math.PI / 4.0;
                              sonar(p.add(0.0, 1.0, 0.0), new Vec3(Math.cos(a), 0.05, Math.sin(a)), true);
                           }
                        }

                        if (s != Spell.EMP_SURGE) {
                           String burst = switch (s) {
                              case LUX_EXTINCTION -> "tephra_small";
                              case ACID_GLOB -> "acid_drop";
                              case ABYSSAL_DELUGE, BRINE_BUBBLE, HULLBREAKER_SURGE -> "water_foam";
                              case FORLORN_RECKONING, FORSAKEN_SONAR, DESOLATE_DAGGER -> "underzealot_explosion";
                              case FROSTMINT_HEX -> "frostmint_explosion";
                              case CANDY_CATASTROPHE, GUMBALL_VOLLEY -> "purple_witch_explosion";
                              case TREMORZILLA_BREATH -> "tremorzilla_explosion";
                              default -> id;
                           };
                           int count = stage == SpellVisuals.Stage.HIT ? 12 : 48;

                           for (int i = 0; i < count; i++) {
                              double a = (double)i * 2.39996;
                              double y = 1.0 - 2.0 * ((double)i + 0.5) / (double)count;
                              double r = Math.sqrt(1.0 - y * y);
                              Vec3 off = new Vec3(Math.cos(a) * r, y * 0.5, Math.sin(a) * r);
                              nativePoint(
                                 magnetic ? (i % 2 == 0 ? "scarlet_magnetic_flow" : "azure_magnetic_flow") : burst,
                                 p.add(off.scale(Math.max(0.5, radius * 0.5))),
                                 magnetic ? p : off.scale(0.18),
                                 false
                              );
                           }
                        } else {
                           for (int armx = 0; armx < 12; armx++) {
                              for (int i = 0; i < 10; i++) {
                                 double a = (double)armx * Math.PI / 6.0;
                                 double r = (double)i * 0.8;
                                 Vec3 q = p.add(Math.cos(a) * r, 0.05 + Math.sin((double)(i * 2)) * 0.12, Math.sin(a) * r);
                                 NativeSpellEffects.tinted(
                                    level,
                                    (ParticleOptions)ParticleRegistry.ELECTRICITY_PARTICLE.get(),
                                    q,
                                    Vec3.ZERO,
                                    10,
                                    armx % 2 == 0 ? 16737877 : 6732799,
                                    0.6F
                                 );
                              }
                           }
                        }
                     }
                  }
               }
            } else {
               int arms = CavesCompat.cataclysm(s) ? 4 : 2;
               int stepsx = CavesCompat.cataclysm(s) ? 20 : 10;

               for (int armx = 0; armx < arms; armx++) {
                  for (int i = 0; i < stepsx; i++) {
                     double t = (double)i / (double)stepsx;
                     double a = time + (double)armx * Math.PI * 2.0 / (double)arms + t * 7.0;
                     double r = (1.0 - t) * (CavesCompat.cataclysm(s) ? 4.0 : 1.6) + 0.25;
                     Vec3 q = p.add(Math.cos(a) * r, (1.0 - t) * 4.0 - 1.0, Math.sin(a) * r);
                     if (magnetic && i % 4 != 0) {
                        NativeSpellEffects.point(level, ParticleTypes.ELECTRIC_SPARK, q, p.subtract(q).normalize().scale(0.05), 12, false);
                     } else {
                        nativePoint(
                           magnetic ? (i % 2 == 0 ? "scarlet_magnetic_flow" : "azure_magnetic_flow") : id,
                           q,
                           magnetic ? p : p.subtract(q).normalize().scale(0.08),
                           false
                        );
                     }
                  }
               }
            }
         } else {
            ring(s, stage != SpellVisuals.Stage.AREA || s != Spell.EMP_SURGE && s != Spell.FORSAKEN_SONAR ? p : p.add(0.0, -0.95, 0.0), radius, time);
            if (stage != SpellVisuals.Stage.RITUAL_TARGET) {
               if (s == Spell.TECTONIC_STAMPEDE) {
                  for (int ix = 0; ix < 16; ix++) {
                     double a = (double)ix * Math.PI / 8.0 + time;
                     nativePoint("happiness", p.add(Math.cos(a) * 2.0, 1.0 + Math.sin(a) * 0.5, Math.sin(a) * 2.0), new Vec3(0.0, 0.03, 0.0), false);
                  }
               } else if (s == Spell.LUX_EXTINCTION) {
                  for (int ix = 0; ix < 28; ix++) {
                     double a = (double)ix * 2.39996 + time;
                     double r = radius * Math.sqrt(((double)ix + 0.5) / 28.0);
                     nativePoint(
                        ix % 3 == 0 ? "tephra_flame" : "luxtructosaurus_ash", p.add(Math.cos(a) * r, 0.15, Math.sin(a) * r), new Vec3(0.0, 0.06, 0.0), false
                     );
                  }
               } else if (s == Spell.HULLBREAKER_SURGE) {
                  nativePoint("water_tremor", p, Vec3.ZERO, false);
               } else if (s == Spell.NUCLEAR_STRIKE) {
                  for (int ix = 0; ix < 6; ix++) {
                     nativePoint("nuclear_siren_sonar", p.add(0.0, 1.0 + (double)ix * 0.15, 0.0), Vec3.ZERO, false);
                  }
               } else {
                  if (s == Spell.ABYSSAL_DELUGE) {
                     for (int ix = 0; ix < 36; ix++) {
                        double a = (double)ix * 2.39996 + time;
                        double r = radius * (0.2 + 0.8 * (double)ix / 36.0);
                        Vec3 off = new Vec3(Math.cos(a) * r, (double)(ix % 5) * 0.4, Math.sin(a) * r);
                        nativePoint(ix % 3 == 0 ? "water_foam" : "deep_one_magic", p.add(off), off.normalize().scale(-0.12), false);
                     }
                  }

                  if (s == Spell.FROSTMINT_HEX || s == Spell.CANDY_CATASTROPHE) {
                     for (int ix = 0; ix < 24; ix++) {
                        double a = (double)ix * Math.PI / 12.0 + time;
                        Vec3 off = new Vec3(Math.cos(a) * radius * 0.7, 1.0 + Math.sin(time + (double)ix) * 0.5, Math.sin(a) * radius * 0.7);
                        nativePoint(ix % 3 == 0 ? "purple_soda_fizz" : "sugar_flake", p.add(off), new Vec3(0.0, 0.03, 0.0), false);
                     }
                  }
               }
            }
         }
      }
   }

   static void tremor(ClientLevel level, Vec3 start, Vec3 end, int variant, boolean god) {
      if (level.getGameTime() % 2L == 0L) {
         int rgb = variant == 1 ? 15239679 : (variant == 2 ? 16753981 : 7536457);
         Vec3 dir = end.subtract(start).normalize();
         Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         if (side.lengthSqr() < 0.01) {
            side = new Vec3(1.0, 0.0, 0.0);
         }

         Vec3 up = side.cross(dir);
         int n = (int)Math.clamp(start.distanceTo(end), 12.0, 48.0);

         for (int i = 1; i <= n; i++) {
            double t = (double)i / (double)n;
            double a = t * 32.0 + (double)level.getGameTime() * 0.4;
            double r = (god ? 1.8 : 0.7) * t;
            Vec3 q = start.lerp(end, t).add(side.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
            NativeSpellEffects.tinted(level, ParticleTypes.END_ROD, q, dir.scale(0.12), 8, rgb, 0.7F);
         }

         if (level.getGameTime() % 6L == 0L) {
            nativePoint(
               variant == 1 ? "tremorzilla_retro_explosion" : (variant == 2 ? "tremorzilla_tectonic_explosion" : "tremorzilla_explosion"),
               end,
               Vec3.ZERO,
               false
            );
         }
      }
   }

   private static void sonar(Vec3 point, Vec3 dir, boolean large) {
      double yaw = Math.toDegrees(Math.atan2(-dir.x, dir.z));
      double pitch = Math.toDegrees(-Math.asin(Math.clamp(dir.y, -1.0, 1.0)));
      nativePoint(large ? "forsaken_sonar_large" : "forsaken_sonar", point, new Vec3(-1.0, pitch, yaw), false);
   }

   private static void ring(Spell s, Vec3 p, double radius, double time) {
      int n = (int)Math.clamp(radius * 12.0, 32.0, 128.0);
      boolean magnetic = s.definition.area().equals("magnetic_caves");

      for (int i = 0; i < n; i++) {
         double a = (double)i * Math.PI * 2.0 / (double)n;
         Vec3 q = p.add(Math.cos(a) * radius, 0.04, Math.sin(a) * radius);
         if (magnetic) {
            if (i % 8 == 0) {
               nativePoint(
                  i % 16 == 0 ? "scarlet_magnetic_flow" : "azure_magnetic_flow", q, q.add(Math.cos(a + 0.1) * 0.12, 0.0, Math.sin(a + 0.1) * 0.12), true
               );
            } else {
               NativeSpellEffects.point(
                  world, new DustParticleOptions(new Vector3f(i % 2 == 0 ? 1.0F : 0.2F, 0.4F, i % 2 == 0 ? 0.3F : 1.0F), 0.9F), q, Vec3.ZERO, 10, true
               );
            }
         } else {
            String var13 = s.definition.area();

            int color = switch (var13) {
               case "primordial_caves" -> 16759125;
               case "toxic_caves" -> 10288949;
               case "abyssal_chasm" -> 5562343;
               case "forlorn_hollows" -> 12223464;
               default -> 16753375;
            };
            NativeSpellEffects.point(
               world,
               new DustParticleOptions(
                  new Vector3f((float)(color >> 16 & 0xFF) / 255.0F, (float)(color >> 8 & 0xFF) / 255.0F, (float)(color & 0xFF) / 255.0F), 0.9F
               ),
               q,
               Vec3.ZERO,
               10,
               true
            );
         }
      }
   }

   private CavesClientEffects() {
   }
}
