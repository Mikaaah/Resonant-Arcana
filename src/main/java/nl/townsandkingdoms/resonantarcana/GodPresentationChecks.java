package nl.townsandkingdoms.resonantarcana;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

final class GodPresentationChecks {
    static void run(ServerLevel level, BiConsumer<Boolean, String> check) {
        FakePlayer caster = FakePlayerFactory.get(level, new GameProfile(UUID.fromString("698e4f87-5ebc-433c-b4d5-8bba4f612442"), "GodAudioTest"));
        caster.setGameMode(GameType.CREATIVE);
        caster.setPos(0.0, 81.0, 0.0);
        caster.setYRot(0.0F);
        caster.setXRot(25.0F);
        ArrayList<GodSoundtrack.Impact> events = new ArrayList<>();
        GodSoundtrack.testSink = events::add;
        Map<Spell, Integer> contacts = Map.of(
            Spell.SOLAR_SUPERNOVA,
            105,
            Spell.PLANETARY_POLARITY,
            120,
            Spell.FORSAKEN_ECLIPSE,
            120,
            Spell.HELVAR_FINAL_EDICT,
            112,
            Spell.PRIMORDIAL_SOVEREIGN,
            170,
            Spell.EVENTIDE_HORIZON,
            145
        );

        try {
            for (Spell spell : Spell.values()) {
                if (GodSpells.handles(spell) && spell.available()) {
                    SpellEngine.clear();
                    events.clear();
                    caster.removeAllEffects();
                    check.accept(SpellEngine.cast(caster, spell), "empty-ground God audio fixture starts: " + spell);

                    for (int tick = 0; tick < spell.duration() + 2; tick++) {
                        SpellEngine.tick();
                    }

                    check.accept(events.stream().anyMatch(e -> e.spell() == spell), "God impacts are audible without a damage target: " + spell);
                    if (contacts.containsKey(spell)) {
                        check.accept(
                            events.stream().anyMatch(e -> e.finale() && e.age() == contacts.get(spell)), "finale audio matches visible contact: " + spell
                        );
                    }
                }
            }

            for (Spell spellx : List.of(Spell.DRAGON_PRIMORDIAL_INFERNO, Spell.TREMORZILLA_CATACLYSM)) {
                if (spellx.available()) {
                    SpellEngine.clear();
                    GodSpells.lock(caster, spellx);

                    for (int elapsed = 0; elapsed < 200; elapsed += 4) {
                        GodSpells.charge(caster, spellx, elapsed / 200.0, elapsed);
                    }

                    check.accept(
                        level.getEntitiesOfClass(GodAvatar.class, caster.getBoundingBox().inflate(96.0)).isEmpty(),
                        "charge has no obstructing wings or head: " + spellx
                    );
                    check.accept(SpellEngine.cast(caster, spellx), "unobstructed God fixture starts: " + spellx);
                    SpellEngine.tick();
                    check.accept(!caster.hasEffect(ArcanaEffects.DRAGON_WINGS), "God spells do not grant broken dragon flight: " + spellx);
                    check.accept(
                        level.getEntitiesOfClass(GodAvatar.class, caster.getBoundingBox().inflate(96.0)).isEmpty(),
                        "release has no obstructing wings or head: " + spellx
                    );
                }
            }

            check.accept(
                GodSpells.tremorMuzzle(caster).distanceTo(BeamRitual.body(caster, 1.0F)) < 0.181, "god atomic beam originates from the shared hand muzzle"
            );
            if (Spell.PRIMORDIAL_SOVEREIGN.available()) {
                SpellEngine.clear();
                check.accept(SpellEngine.cast(caster, Spell.PRIMORDIAL_SOVEREIGN), "volcano fixture starts");
                SpellEngine.tick();
                List<CaveVisual> rocks = level.getEntitiesOfClass(CaveVisual.class, caster.getBoundingBox().inflate(96.0));
                check.accept(rocks.stream().filter(e -> e.model() == 12).count() == 10L, "volcano erupts ten native tephra rocks");
                check.accept(rocks.stream().noneMatch(e -> e.model() == 1 || e.model() == 17), "volcano no longer spawns dinosaur spirits");
                CaveVisual rock = rocks.stream().filter(e -> e.model() == 12).findFirst().orElseThrow();
                double vertical = rock.getDeltaMovement().y;
                rock.tick();
                check.accept(rock.getDeltaMovement().y < vertical, "tephra follows a synchronized gravity arc");
            }
        } finally {
            GodSoundtrack.testSink = null;
            SpellEngine.clear();
            caster.removeAllEffects();
        }
    }
}
