package nl.townsandkingdoms.resonantarcana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

final class SpellLoopAudio {
    private static final Map<SpellLoopAudio.Key, SpellLoopAudio.Playing> ACTIVE = new HashMap<>();
    private static ClientLevel world;
    private static int ticks;

    static void handle(WandNetwork.Loop cue) {
        if (cue.valid()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                if (world != mc.level) {
                    clear();
                    world = mc.level;
                }

                SpellLoopAudio.Key key = new SpellLoopAudio.Key(cue.caster(), cue.spell(), cue.release());
                if (!cue.play()) {
                    stop(key);
                } else {
                    Entity owner = mc.level.getEntity(cue.caster());
                    if (owner != null && owner.isAlive()) {
                        SpellLoopAudio.Playing playing = ACTIVE.get(key);
                        if (playing != null && playing.variant != cue.variant()) {
                            stop(key);
                            playing = null;
                        }

                        if (playing == null) {
                            if (ACTIVE.size() >= 32) {
                                return;
                            }

                            playing = new SpellLoopAudio.Playing();
                            playing.born = ticks;
                            playing.variant = cue.variant();
                            Spell spell = Spell.values()[cue.spell()];
                            if (cue.release()) {
                                if (spell != Spell.TREMORZILLA_BREATH && spell != Spell.TREMORZILLA_CATACLYSM && !GodSpells.handles(spell)) {
                                    return;
                                }

                                if (spell == Spell.TREMORZILLA_BREATH || spell == Spell.TREMORZILLA_CATACLYSM) {
                                    SpellLoopAudio.BeamLoop sound = new SpellLoopAudio.BeamLoop(owner);
                                    playing.sounds.add(sound);
                                    playing.nativeLoop = true;
                                    mc.getSoundManager().play(sound);
                                }
                            }

                            ACTIVE.put(key, playing);
                        }

                        playing.progress = cue.progress();
                        playing.expires = ticks + 14;
                    }
                }
            }
        }
    }

    private static void note(SpellLoopAudio.Playing p, Entity owner, String id, float gain, float pitch) {
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        p.sounds.removeIf(s -> !manager.isActive(s));
        if (p.sounds.size() < 8) {
            EntityBoundSoundInstance sound = new EntityBoundSoundInstance(
                SpellAudio.event(id), SoundSource.PLAYERS, SpellAudio.volume(gain), pitch, owner, owner.getRandom().nextLong()
            );
            p.sounds.add(sound);
            manager.play(sound);
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isPaused()) {
            ticks++;
            if (mc.level != world) {
                clear();
                world = mc.level;
            }

            Iterator<Entry<SpellLoopAudio.Key, SpellLoopAudio.Playing>> it = ACTIVE.entrySet().iterator();

            while (it.hasNext()) {
                Entry<SpellLoopAudio.Key, SpellLoopAudio.Playing> entry = it.next();
                SpellLoopAudio.Key key = entry.getKey();
                SpellLoopAudio.Playing p = entry.getValue();
                Entity owner = world == null ? null : world.getEntity(key.caster());
                if (owner == null || !owner.isAlive() || p.expires < ticks) {
                    p.sounds.forEach(mc.getSoundManager()::stop);
                    it.remove();
                } else if (!p.nativeLoop) {
                    Spell s = Spell.values()[key.spell()];
                    if (s != Spell.TREMORZILLA_BREATH && s != Spell.TREMORZILLA_CATACLYSM) {
                        NativeSoundDesign.Profile profile = NativeSoundDesign.profile(s);
                        int elapsed = ticks - p.born;
                        if (p.last < 0) {
                            note(p, owner, key.release() ? profile.pulse() : profile.charge(), GodSpells.handles(s) ? 1.0F : 0.65F, profile.pitch());
                            p.last = ticks;
                            p.initialCharge = !key.release();
                        } else if (ticks - p.last
                            >= (
                                p.initialCharge && GodSpells.handles(s)
                                    ? NativeSoundDesign.chargeTicks(s)
                                    : (GodSpells.handles(s) ? NativeSoundDesign.pulseTicks(s) : profile.cadence())
                            )) {
                            note(
                                p,
                                owner,
                                profile.pulse(),
                                GodSpells.handles(s) ? (key.release() ? 0.65F : 0.8F) + p.progress * 0.2F : 0.35F + Math.min(0.2F, p.progress * 0.2F),
                                profile.pitch() * (0.95F + p.progress * 0.1F)
                            );
                            p.last = ticks;
                            p.initialCharge = false;
                        }
                    } else if (ticks - p.last >= 52) {
                        note(p, owner, "alexscaves:tremorzilla_charge_normal", 0.9F, 1.0F);
                        p.last = ticks;
                    }
                }
            }
        }
    }

    private static void stop(SpellLoopAudio.Key key) {
        SpellLoopAudio.Playing old = ACTIVE.remove(key);
        if (old != null) {
            old.sounds.forEach(Minecraft.getInstance().getSoundManager()::stop);
        }
    }

    private static void clear() {
        ACTIVE.values().forEach(p -> p.sounds.forEach(Minecraft.getInstance().getSoundManager()::stop));
        ACTIVE.clear();
    }

    private SpellLoopAudio() {
    }

    private static final class BeamLoop extends AbstractTickableSoundInstance {
        private final Entity owner;

        BeamLoop(Entity owner) {
            super(SpellAudio.event("alexscaves:tremorzilla_beam_loop"), SoundSource.PLAYERS, owner.getRandom());
            this.owner = owner;
            this.looping = true;
            this.delay = 0;
            this.tick();
        }

        @Override
        public void tick() {
            if (!this.owner.isAlive()) {
                this.stop();
            } else {
                this.x = this.owner.getX();
                this.y = this.owner.getY() + this.owner.getBbHeight() * 0.4;
                this.z = this.owner.getZ();
                this.volume = SpellAudio.volume(0.85F);
                this.pitch = 1.0F;
            }
        }
    }

    private record Key(int caster, int spell, boolean release) {
    }

    private static final class Playing {
        final List<SoundInstance> sounds = new ArrayList<>();
        int expires;
        int born;
        int last = -100;
        int variant;
        float progress;
        boolean nativeLoop;
        boolean initialCharge;
    }
}
