package nl.townsandkingdoms.resonantarcana;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags.EntityTypes;

final class GodSpells {
    private static final Map<UUID, GodSpells.Lock> LOCKED = new HashMap<>();

    static boolean handles(Spell s) {
        return s.kind == Spell.Kind.GOD_ART;
    }

    static void clear() {
        LOCKED.clear();
    }

    private static Vec3 mark(ServerPlayer p, Spell s) {
        if (s != Spell.TREMORZILLA_CATACLYSM && s != Spell.DRAGON_PRIMORDIAL_INFERNO) {
            Vec3 eye = p.getEyePosition();
            Vec3 end = SpellEngine.clipLoaded(p.serverLevel(), eye, p.getLookAngle(), s.range, p);
            LivingEntity victim = SpellEngine.target(p, eye, end, 0.5);
            return BossesRiseCompat.ground(p.serverLevel(), victim == null ? end : victim.position());
        } else {
            return p.position();
        }
    }

    static boolean canStart(ServerPlayer p, Spell s) {
        if (s != Spell.TREMORZILLA_CATACLYSM && s != Spell.DRAGON_PRIMORDIAL_INFERNO) {
            GodSpells.Lock locked = LOCKED.get(p.getUUID());
            Vec3 point = locked != null && locked.level() == p.serverLevel() && locked.spell() == s ? locked.point() : mark(p, s);
            if (point == null || p.position().distanceToSqr(point) > s.range * s.range || !visiblePoint(p, point.add(0.0, 0.5, 0.0))) {
                return false;
            } else if (s == Spell.HELVAR_FINAL_EDICT) {
                return SpellEngine.clipLoaded(p.serverLevel(), point.add(0.0, 1.0, 0.0), new Vec3(0.0, 1.0, 0.0), 28.0, p).y - point.y > 11.3125;
            } else {
                return s == Spell.WARDENS_JUDGEMENT
                    ? SpellEngine.clipLoaded(p.serverLevel(), point.add(0.0, 1.0, 0.0), new Vec3(0.0, 1.0, 0.0), 42.0, p).y - point.y >= 12.0
                    : true;
            }
        } else {
            return true;
        }
    }

    private static boolean visiblePoint(ServerPlayer p, Vec3 point) {
        Vec3 eye = p.getEyePosition();
        return SpellEngine.clipLoaded(p.serverLevel(), eye, point.subtract(eye).normalize(), eye.distanceTo(point), p).distanceToSqr(point) < 0.02;
    }

    static void lock(ServerPlayer p, Spell s) {
        Vec3 point = mark(p, s);
        if (LOCKED.size() >= 128) {
            LOCKED.clear();
        }

        if (point != null) {
            LOCKED.put(p.getUUID(), new GodSpells.Lock(p.serverLevel(), s, point));
        }
    }

    static void unlock(ServerPlayer p) {
        LOCKED.remove(p.getUUID());
    }

    static String chargeSound(Spell s) {
        return NativeSoundDesign.profile(s).charge();
    }

    static String castSound(Spell s) {
        return NativeSoundDesign.profile(s).release();
    }

    static void charge(ServerPlayer p, Spell s, double progress, int elapsed) {
        if (elapsed % 4 == 0) {
            GodSpells.Lock lock = LOCKED.get(p.getUUID());
            if (lock != null && lock.level() == p.serverLevel()) {
                SpellLoops.sync(p, s, true, false, 0, progress);
                Vec3 focus = s != Spell.EVENTIDE_HORIZON && s != Spell.TREMORZILLA_CATACLYSM
                    ? (s != Spell.WARDENS_JUDGEMENT && s != Spell.PRIMORDIAL_SOVEREIGN ? p.position() : lock.point()).add(0.0, 0.05, 0.0)
                    : SpellEngine.clipLoaded(p.serverLevel(), BeamRitual.body(p, 1.0F), p.getLookAngle(), 2.5, p);
                SpellVisuals.send(p.serverLevel(), s, SpellVisuals.Stage.CHARGE, focus, lock.point(), 5.0 + progress * 3.0);
                SpellVisuals.send(
                    p.serverLevel(), s, SpellVisuals.Stage.RITUAL_TARGET, lock.point().add(0.0, 0.05, 0.0), lock.point().add(0.0, 1.0, 0.0), s.radius
                );
            }
        }
    }

    static boolean begin(SpellEngine.Cast c) {
        c.god = new GodSpells.State();
        c.duration = c.spell.duration();
        GodSpells.Lock locked = LOCKED.remove(c.owner);
        c.pos = locked != null && locked.level() == c.level && locked.spell() == c.spell ? locked.point() : mark(c.caster, c.spell);
        if (c.pos == null) {
            return false;
        } else {
            c.pos = c.pos.add(0.0, 0.1, 0.0);
            if (c.spell == Spell.TREMORZILLA_CATACLYSM) {
                CaveVisual.spawn(c, 18, BeamRitual.origin(c.caster), 1.0F, c.duration);
                SpellAudio.world(c.level, c.caster.position(), "alexscaves:tremorzilla_charge_complete", 1.0F, 1.0F);
                return true;
            } else {
                if (c.spell == Spell.SANDWORM_WORLD_DEVOURER || c.spell == Spell.YETI_WORLD_HEART) {
                    c.god.avatar = GodAvatar.create(c.caster, c.spell == Spell.SANDWORM_WORLD_DEVOURER ? 0 : 1, c.pos);
                    c.centrepieces.add(c.god.avatar);
                    c.god.avatar.keepAlive(0, false);
                }

                if (c.spell == Spell.WARDENS_JUDGEMENT) {
                    c.god.top = SpellEngine.clipLoaded(c.level, c.pos.add(0.0, 1.0, 0.0), new Vec3(0.0, 1.0, 0.0), 42.0, c.caster).add(0.0, -2.0, 0.0);
                }

                if (c.spell == Spell.HELVAR_FINAL_EDICT) {
                    double ceiling = SpellEngine.clipLoaded(c.level, c.pos.add(0.0, 0.2, 0.0), new Vec3(0.0, 1.0, 0.0), 28.0, c.caster).y;
                    c.god.top = c.pos.add(0.0, Math.max(2.8125, Math.min(16.0, ceiling - c.pos.y - 7.5 - 0.3)), 0.0);
                    c.god.focus = BossesRiseBridge.sword(c, c.god.top);
                    c.bossVisuals.add(c.god.focus);
                }

                if (c.spell == Spell.CONFECTION_APOCALYPSE) {
                    for (int i = 0; i < 6; i++) {
                        double a = i * Math.PI / 3.0;
                        CaveVisual.spawn(c, 19, c.pos.add(Math.cos(a) * 12.0, 3.0, Math.sin(a) * 12.0), 5.0F, c.duration);
                    }
                }

                SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.AREA, c.pos, c.pos.add(0.0, 1.0, 0.0), c.spell.radius);
                return true;
            }
        }
    }

    private static List<LivingEntity> enemies(SpellEngine.Cast c, Vec3 center, double radius) {
        return SpellEngine.near(c.caster, center, radius)
            .stream()
            .filter(
                e -> e.getBoundingBox().getCenter().distanceToSqr(center) <= radius * radius
                    && SpellEngine.visible(c, center.add(0.0, 0.6, 0.0), e.getBoundingBox().getCenter())
            )
            .limit(64L)
            .toList();
    }

    private static void hitAt(SpellEngine.Cast c, LivingEntity enemy, Vec3 from, float multiplier) {
        float old = c.weaponBonus;
        c.weaponBonus = old + c.spell.damage * (multiplier - 1.0F);

        try {
            SpellEngine.hit(c, enemy, from, true);
        } finally {
            c.weaponBonus = old;
        }
    }

    private static void pulse(SpellEngine.Cast c, Vec3 point, double radius, float multiplier) {
        pulse(c, point, radius, multiplier, true);
    }

    private static void pulse(SpellEngine.Cast c, Vec3 point, double radius, float multiplier, boolean audio) {
        c.hit.clear();

        for (LivingEntity enemy : enemies(c, point, radius)) {
            if (enemy.getBoundingBox().getCenter().distanceToSqr(c.pos) <= c.spell.radius * c.spell.radius) {
                hitAt(c, enemy, point, multiplier);
            }
        }

        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.IMPACT, point, point.add(0.0, 1.0, 0.0), Math.min(32.0, radius));
        if (audio) {
            GodSoundtrack.impact(c, point, false);
        }
    }

    private static void pull(SpellEngine.Cast c, Vec3 point, double speed) {
        for (LivingEntity enemy : enemies(c, c.pos, c.spell.radius)) {
            if (!enemy.getType().is(EntityTypes.BOSSES)) {
                Vec3 d = point.subtract(enemy.position()).normalize().scale(speed * (1.0 - enemy.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
                enemy.setDeltaMovement(enemy.getDeltaMovement().scale(0.5).add(d));
                enemy.hurtMarked = true;
            }
        }
    }

    private static void support(SpellEngine.Cast c) {
        for (LivingEntity ally : SpellActions.allies(c, c.pos, c.spell.radius)) {
            switch (c.spell) {
                case HEAVENS_COVENANT:
                    SpellActions.heal(c, ally, 10.0F);
                    ally.removeEffect(MobEffects.POISON);
                    ally.removeEffect(MobEffects.WITHER);
                    SpellEngine.effect(ally, ArcanaEffects.COVENANT_GRACE, 45, 0);
                    SpellEngine.effect(ally, MobEffects.DAMAGE_RESISTANCE, 45, 1);
                    break;
                case VERDANT_AWAKENING:
                    SpellActions.heal(c, ally, 10.0F);
                    SpellEngine.effect(ally, MobEffects.DAMAGE_RESISTANCE, 45, 0);
                    SpellEngine.effect(ally, MobEffects.REGENERATION, 45, 1);
                    break;
                case PRIMORDIAL_SOVEREIGN:
                    SpellEngine.effect(ally, ArcanaEffects.PRIMAL_INSTINCT, 60, 0);
                    SpellEngine.effect(ally, MobEffects.DAMAGE_RESISTANCE, 60, 1);
                    SpellEngine.effect(ally, MobEffects.REGENERATION, 60, 1);
                    break;
                case ABYSSAL_WORLD_TIDE:
                    SpellEngine.effect(ally, MobEffects.WATER_BREATHING, 60, 0);
                    SpellEngine.effect(ally, MobEffects.DAMAGE_RESISTANCE, 60, 1);
                    break;
                case CONFECTION_APOCALYPSE:
                    CavesSpells.nativeEffect(ally, "sugar_rush", 45);
            }
        }
    }

    private static Vec3 sector(SpellEngine.Cast c, int index, int count, double radius) {
        double a = index * Math.PI * 2.0 / count;
        return c.pos.add(Math.cos(a) * radius, 0.0, Math.sin(a) * radius);
    }

    private static void bolt(SpellEngine.Cast c, Vec3 point, float multiplier) {
        if (c.level.hasChunkAt(BlockPos.containing(point))) {
            Vec3 ground = BossesRiseCompat.ground(c.level, point);
            if (ground != null) {
                pulse(c, ground.add(0.0, 0.5, 0.0), 3.0, multiplier);
                SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.STRIKE, ground, ground.add(0.0, 36.0, 0.0), 2.0);
            }
        }
    }

    static Vec3 tremorMuzzle(Entity caster) {
        return BeamRitual.body(caster, 1.0F).add(caster.getLookAngle().normalize().scale(0.18));
    }

    static Vec3 tremorEnd(Entity caster, Vec3 muzzle) {
        Vec3 eye = caster.getEyePosition();
        Vec3 aim = caster.level().clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(64.0)), Block.COLLIDER, Fluid.NONE, caster)).getLocation();
        EntityHitResult victim = ProjectileUtil.getEntityHitResult(
            caster,
            eye,
            aim,
            new AABB(eye, aim).inflate(1.0),
            e -> e instanceof LivingEntity && e != caster && !e.isSpectator() && !(e instanceof BossSpellVisual),
            4096.0
        );
        if (victim != null) {
            aim = victim.getLocation();
        }

        return caster.level().clip(new ClipContext(muzzle, aim, Block.COLLIDER, Fluid.NONE, caster)).getLocation();
    }

    private static void finale(SpellEngine.Cast c, Vec3 point, double radius, float multiplier) {
        pulse(c, point, radius, multiplier, false);
        GodSoundtrack.impact(c, point, true);
        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.HIT, point, point.add(0.0, 1.0, 0.0), radius);
    }

    private static void nativePulse(SpellEngine.Cast c, Vec3 point, double radius, float multiplier, ResourceKey<DamageType> type) {
        c.hit.clear();
        DamageSource source = new DamageSource(c.level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), c.caster, c.caster);

        for (LivingEntity enemy : enemies(c, point, radius)) {
            float before = enemy.getHealth();
            if (enemy.hurt(
                source, (float)((c.spell.damage + c.weaponBonus) * multiplier * ArcanaConfig.DAMAGE.get() * (c.book == null ? 1.0F : c.book.power()))
            )) {
                MartialSpells.drain(c, Math.max(0.0F, before - enemy.getHealth()));
                SpellEngine.impactFeedback(c, enemy.getBoundingBox().getCenter());
            }
        }

        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.IMPACT, point, point.add(0.0, 1.0, 0.0), radius);
        if (c.spell != Spell.WARDENS_JUDGEMENT) {
            GodSoundtrack.impact(c, point, false);
        }
    }

    private static void oceanWave(SpellEngine.Cast c, int side) {
        Vec3 edge = sector(c, side, 4, c.spell.radius);
        Vec3 inward = c.pos.subtract(edge).normalize();
        CaveVisual wave = CaveVisual.spawn(c, 13, edge, 4.5F, 68);
        wave.setYRot(BossesRiseBridge.tentacleYaw(inward));
        wave.setDeltaMovement(inward.scale(0.44));
    }

    private static void dragonBlast(SpellEngine.Cast c) {
        c.god.blastFrom = c.caster.getEyePosition().add(c.caster.getLookAngle().scale(2.0));
        c.god.blastEnd = SpellEngine.clipLoaded(c.level, c.god.blastFrom, c.caster.getLookAngle(), c.spell.range, c.caster);
        Vec3 axis = c.god.blastEnd.subtract(c.god.blastFrom);
        double length = axis.length();
        Vec3 direction = axis.normalize();
        c.hit.clear();

        for (LivingEntity enemy : SpellEngine.near(c.caster, c.god.blastFrom.lerp(c.god.blastEnd, 0.5), length * 0.5 + 15.0).stream().limit(128L).toList()) {
            Vec3 offset = enemy.getBoundingBox().getCenter().subtract(c.god.blastFrom);
            double along = offset.dot(direction);
            double width = 2.0 + Math.max(0.0, along) * 0.26;
            boolean cone = along >= 0.0 && along <= length + 2.0 && offset.subtract(direction.scale(along)).lengthSqr() < width * width;
            boolean impact = enemy.getBoundingBox().getCenter().distanceToSqr(c.god.blastEnd) < 196.0;
            if ((cone || impact) && SpellEngine.visible(c, c.god.blastFrom, enemy.getBoundingBox().getCenter())) {
                hitAt(c, enemy, c.god.blastFrom, 8.0F);
                enemy.igniteForSeconds(15.0F);
                if (!enemy.getType().is(EntityTypes.BOSSES)) {
                    enemy.push(direction.x * 1.8, 0.6, direction.z * 1.8);
                    enemy.hurtMarked = true;
                }
            }
        }

        BossesRiseBridge.dragonImpact(c.level, c.god.blastEnd, 64);
        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.HIT, c.god.blastEnd, c.god.blastEnd.add(0.0, 1.0, 0.0), 26.0);
        GodSoundtrack.impact(c, c.god.blastEnd, true);
    }

    static boolean tick(SpellEngine.Cast c) {
        int age = c.age;
        if (c.spell != Spell.TREMORZILLA_CATACLYSM && age % 8 == 1) {
            SpellLoops.sync(c.caster, c.spell, true, true, 0, (double)age / c.duration);
        }

        if (c.god.avatar != null) {
            c.god.avatar.keepAlive(age, false);
        }

        if (c.spell == Spell.TREMORZILLA_CATACLYSM) {
            c.pos = BeamRitual.origin(c.caster);
            Vec3 end = tremorEnd(c.caster, c.pos);

            for (LivingEntity enemy : SpellEngine.lineTargets(c, c.pos, end, 4.0)) {
                if (SpellEngine.visible(c, c.pos, enemy.getBoundingBox().getCenter())) {
                    SpellEngine.hit(c, enemy, c.pos, true);
                }
            }

            if (age % 4 == 1) {
                SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.LINK, c.pos, end, 4.0);
            }

            if (age % 6 == 1) {
                SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.IMPACT, end, end.add(0.0, 1.0, 0.0), 4.0);
            }

            if (age % 20 == 1) {
                GodSoundtrack.impact(c, end, false);
            }

            if (age % 8 == 1) {
                SpellLoops.sync(c.caster, c.spell, true, true, 1);
            }

            return true;
        } else {
            if (c.spell == Spell.DRAGON_PRIMORDIAL_INFERNO) {
                c.pos = c.caster.position();
            }

            if (age % 4 == 1) {
                Vec3 end = c.pos.add(0.0, (double)age / c.duration, 0.0);
                SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.AREA, c.pos, end, c.spell.radius);
            }

            switch (c.spell) {
                case HEAVENS_COVENANT:
                    if (age % 30 == 1 && age <= 121) {
                        pulse(c, c.pos, c.spell.radius, 1.0F);
                        support(c);
                    }

                    if (age % 20 == 1) {
                        for (LivingEntity ally : SpellActions.allies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(ally, ArcanaEffects.COVENANT_GRACE, 30, 0);
                            SpellEngine.effect(ally, MobEffects.DAMAGE_RESISTANCE, 30, 1);
                        }
                    }

                    if (age == 170) {
                        finale(c, c.pos, c.spell.radius, 2.0F);
                    }
                    break;
                case VERDANT_AWAKENING:
                    if (age % 30 == 1 && age <= 151) {
                        pulse(c, c.pos, c.spell.radius, 1.0F);
                        pull(c, c.pos, 0.3);

                        for (LivingEntity enemyxxx : enemies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(enemyxxx, MobEffects.POISON, 60, 1);
                        }

                        support(c);
                    }

                    if (age == 195) {
                        finale(c, c.pos, c.spell.radius, 3.0F);
                    }
                    break;
                case PRIMORDIAL_SOVEREIGN:
                    if (age % 30 == 1 && age <= 121) {
                        pulse(c, c.pos, c.spell.radius, 1.0F);
                        support(c);
                        volcanicEruption(c, age / 30);
                    }

                    if (age == 170) {
                        finale(c, c.pos, c.spell.radius, 2.0F);
                        volcanicEruption(c, 5);
                    }
                    break;
                case ABYSSAL_WORLD_TIDE:
                    if (age == 1 || age == 65 || age == 129) {
                        for (int side = 0; side < 4; side++) {
                            oceanWave(c, side);
                        }
                    }

                    if (age % 28 == 1 && age <= 141) {
                        pulse(c, c.pos, c.spell.radius, 1.0F);
                        pull(c, c.pos, 0.45);
                        support(c);
                        if (age == 141) {
                            SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.HIT, c.pos, c.pos.add(0.0, 1.0, 0.0), c.spell.radius);

                            for (LivingEntity enemyxxxxx : enemies(c, c.pos, c.spell.radius)) {
                                if (!enemyxxxxx.getType().is(EntityTypes.BOSSES)) {
                                    CavesSpells.nativeEffect(enemyxxxxx, "bubbled", 40);
                                }
                            }
                        }
                    }
                    break;
                case CONFECTION_APOCALYPSE:
                case ARCANE_CREATION:
                    if (age >= 20 && (age - 20) % 20 == 0 && age <= 120) {
                        int index = (age - 20) / 20;
                        Vec3 point = sector(c, index, 6, 12.0);
                        if (c.spell == Spell.CONFECTION_APOCALYPSE) {
                            CaveVisual ball = CaveVisual.spawn(c, 8, point.add(0.0, 8.0, 0.0), 10.0F, 20);
                            ball.setDeltaMovement(0.0, -0.4, 0.0);
                        }

                        pulse(c, point, 14.0, 1.0F);
                    }

                    if (age == 150) {
                        finale(c, c.pos, c.spell.radius, c.spell == Spell.ARCANE_CREATION ? 2.0F : 3.0F);
                    }

                    if (c.spell == Spell.CONFECTION_APOCALYPSE && age % 20 == 1) {
                        support(c);
                    }
                    break;
                case THUNDER_OF_THE_HEAVENS:
                    if (age % 4 == 1) {
                        int wave = (age - 1) / 4;
                        List<LivingEntity> victims = enemies(c, c.pos, c.spell.radius);

                        for (int i = 0; i < 4; i++) {
                            double a = (wave * 4 + i) * 2.399963;
                            double r = c.spell.radius * Math.sqrt(((wave * 17 + i * 23) % 97 + 1) / 98.0);
                            Vec3 point = i == 0 && !victims.isEmpty()
                                ? victims.get(wave % victims.size()).position()
                                : c.pos.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
                            bolt(c, point, 1.0F);
                        }

                        if (age % 20 == 1) {
                            SpellAudio.world(c.level, c.pos, "entity.lightning_bolt.thunder", 0.65F, 0.8F);
                        }
                    }
                    break;
                case DRAGON_PRIMORDIAL_INFERNO:
                    SpellEngine.effect(c.caster, MobEffects.FIRE_RESISTANCE, 60, 0);
                    if (age < 90 && age % 30 == 1) {
                        SpellAudio.world(c.level, c.pos, "block_factorys_bosses:entity.dragon.roar", 1.1F, 0.85F);
                    }

                    if (age == 90) {
                        dragonBlast(c);
                    }

                    if (age >= 90 && age <= 120 && age % 2 == 0) {
                        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.LINK, c.god.blastFrom, c.god.blastEnd, 14.0);
                    }
                    break;
                case CRIMSON_APOTHEOSIS:
                    if (age >= 20 && age <= 100 && age % 20 == 0) {
                        List<LivingEntity> victims = enemies(c, c.pos, c.spell.radius);
                        pulse(c, c.pos, c.spell.radius, 1.0F);
                        if (!victims.isEmpty() && c.god.healing < 20.0F) {
                            float heal = Math.min(4.0F, 20.0F - c.god.healing);
                            SpellActions.heal(c, c.caster, heal);
                            c.god.healing += heal;
                        }

                        for (LivingEntity enemyx : victims.stream().limit(8L).toList()) {
                            SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.LINK, enemyx.getBoundingBox().getCenter(), BeamRitual.origin(c.caster), 1.0);
                        }
                    }

                    if (age == 130) {
                        finale(c, c.pos, c.spell.radius, 2.0F);
                    }
                    break;
                case SOLAR_SUPERNOVA:
                    if (age == 105) {
                        finale(c, c.pos, c.spell.radius, 1.0F);

                        for (LivingEntity enemyxxxxxx : enemies(c, c.pos, c.spell.radius)) {
                            enemyxxxxxx.igniteForSeconds(8.0F);
                        }
                    }
                    break;
                case ABSOLUTE_GLACIATION:
                    if (age <= 40) {
                        double radius = c.spell.radius * age / 40.0;

                        for (LivingEntity enemyx : enemies(c, c.pos, radius)) {
                            if (c.god.fronts.add(enemyx.getUUID())) {
                                hitAt(c, enemyx, c.pos, 1.0F);
                                enemyx.setTicksFrozen(240);
                                SpellEngine.effect(enemyx, MobEffects.MOVEMENT_SLOWDOWN, 80, 3);
                            }
                        }
                    }

                    if (age == 60 || age == 80 || age == 100 || age == 120) {
                        pulse(c, c.pos, c.spell.radius, 1.0F);

                        for (LivingEntity enemyxx : enemies(c, c.pos, c.spell.radius)) {
                            enemyxx.setTicksFrozen(240);
                            SpellEngine.effect(enemyxx, MobEffects.MOVEMENT_SLOWDOWN, 60, 3);
                        }
                    }

                    if (age == 155) {
                        finale(c, c.pos, c.spell.radius, 2.0F);
                    }
                    break;
                case EVENTIDE_HORIZON:
                    if (age == 25 || age == 50 || age == 75 || age == 100) {
                        double a = (age / 25 - 1) * Math.PI / 4.0;
                        Vec3 axis = new Vec3(Math.cos(a), 0.0, Math.sin(a));
                        Vec3 start = c.pos.subtract(axis.scale(24.0)).add(0.0, 1.0, 0.0);
                        Vec3 end = c.pos.add(axis.scale(24.0)).add(0.0, 1.0, 0.0);
                        c.hit.clear();

                        for (LivingEntity enemyxx : SpellEngine.lineTargets(c, start, end, 4.0)) {
                            if (enemyxx.getBoundingBox().getCenter().distanceToSqr(c.pos) <= c.spell.radius * c.spell.radius
                                && SpellEngine.visible(c, c.pos, enemyxx.getBoundingBox().getCenter())) {
                                hitAt(c, enemyxx, c.pos, 1.0F);
                                SpellEngine.effect(enemyxx, MobEffects.WEAKNESS, 60, 1);
                            }
                        }

                        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.STRIKE, start, end, 4.0);
                        GodSoundtrack.impact(c, c.pos, false);
                    }

                    if (age == 145) {
                        finale(c, c.pos, c.spell.radius, 2.0F);
                    }
                    break;
                case SOUL_ASCENDANCY:
                    if (age % 25 == 1 && age <= 101) {
                        pulse(c, c.pos, c.spell.radius, 1.0F);
                        SpellEngine.effect(c.caster, MobEffects.ABSORPTION, 100, 3);

                        for (LivingEntity enemyxxx : enemies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(enemyxxx, MobEffects.WEAKNESS, 60, 1);
                        }
                    }

                    if (age == 150) {
                        finale(c, c.pos, c.spell.radius, 2.0F);
                    }
                    break;
                case PLANETARY_POLARITY:
                    if (age == 1) {
                        int n = 0;

                        for (Projectile shot : c.level.getEntitiesOfClass(Projectile.class, c.caster.getBoundingBox().inflate(24.0))) {
                            if (n < 32
                                && shot.getOwner() != c.caster
                                && (shot.getOwner() == null || SpellEngine.allowed(c.caster, shot.getOwner()))
                                && SpellEngine.visible(c, c.pos, shot.position())) {
                                shot.discard();
                                n++;
                            }
                        }
                    }

                    if (age < 120 && age % 4 == 1) {
                        pull(c, c.pos, 0.65);
                    }

                    if (age == 120) {
                        finale(c, c.pos, c.spell.radius, 8.0F);

                        for (LivingEntity enemyxxxxxx : enemies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(enemyxxxxxx, MobEffects.MOVEMENT_SLOWDOWN, 100, 2);
                            enemyxxxxxx.push(0.0, -0.6, 0.0);
                        }
                    }
                    break;
                case FORSAKEN_ECLIPSE:
                    if (age >= 65 && age < 120 && age % 8 == 1) {
                        pull(c, c.pos, 0.3);
                    }

                    if (age == 120) {
                        finale(c, c.pos, c.spell.radius, 6.0F);

                        for (LivingEntity enemyxxxxx : enemies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(enemyxxxxx, MobEffects.BLINDNESS, 120, 0);
                            SpellEngine.effect(enemyxxxxx, MobEffects.DARKNESS, 160, 0);
                            SpellEngine.effect(enemyxxxxx, MobEffects.WEAKNESS, 100, 1);
                        }
                    }
                    break;
                case KRAKEN_WORLD_DROWN:
                    if (age == 8) {
                        for (int ix = 0; ix < 8; ix++) {
                            Vec3 anchor = sector(c, ix, 8, 19.0);
                            Vec3 floor = BossesRiseCompat.ground(c.level, anchor);
                            if (floor == null) {
                                floor = anchor;
                            }

                            c.bossVisuals.add(BossesRiseBridge.tentacle(c, floor, c.pos.subtract(floor).normalize()));
                        }
                    }

                    if (age < 155 && age % 4 == 1) {
                        pull(c, c.pos, 0.6);

                        for (LivingEntity enemyxxxx : enemies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(enemyxxxx, MobEffects.MOVEMENT_SLOWDOWN, 30, 2);
                            enemyxxxx.setAirSupply(0);
                            if (!enemyxxxx.getType().is(EntityTypes.BOSSES)) {
                                enemyxxxx.setDeltaMovement(enemyxxxx.getDeltaMovement().add(0.0, -0.2, 0.0));
                                enemyxxxx.hurtMarked = true;
                            }
                        }
                    }

                    if (age == 40 || age == 80 || age == 120 || age == 155) {
                        SpellAudio.world(c.level, c.pos, "entity.generic.splash", 1.4F, 0.6F);
                        nativePulse(c, c.pos, c.spell.radius, age == 155 ? 2.0F : 2.0F, DamageTypes.DROWN);
                        if (age == 155) {
                            SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.HIT, c.pos, c.pos.add(0.0, 1.0, 0.0), c.spell.radius);
                        }
                    }
                    break;
                case YETI_WORLD_HEART:
                    if (age == 36 || age == 76 || age == 116 || age == 156) {
                        for (int i = 0; i < 12; i++) {
                            Vec3 point = BossesRiseCompat.ground(c.level, sector(c, i, 12, 6 + age / 40 * 5));
                            if (point != null) {
                                c.bossVisuals.add(BossesRiseBridge.ice(c, point, 0));
                            }
                        }

                        finale(c, c.pos, c.spell.radius, age == 156 ? 2.0F : 1.33F);

                        for (LivingEntity enemyxxxx : enemies(c, c.pos, c.spell.radius)) {
                            enemyxxxx.setTicksFrozen(300);
                            SpellEngine.effect(enemyxxxx, MobEffects.MOVEMENT_SLOWDOWN, 90, 3);
                        }

                        SpellAudio.world(c.level, c.pos, "entity.ravager.step", 1.6F, 0.6F);
                    }
                    break;
                case HELVAR_FINAL_EDICT:
                    if (age == 24 || age == 48 || age == 72) {
                        pulse(c, c.pos, c.spell.radius * age / 72.0, 1.0F);
                    }

                    if (age >= 88 && age <= 112 && c.god.focus != null) {
                        c.god.focus.setPos(c.god.top.lerp(c.pos.add(0.0, 2.8125, 0.0), Math.pow((age - 88) / 24.0, 2.0)));
                    }

                    if (age == 112) {
                        finale(c, c.pos, c.spell.radius, 3.0F);
                        BossesRiseBridge.godSwordImpact(c.level, c.pos);
                    }
                    break;
                case SANDWORM_WORLD_DEVOURER:
                    int wave = (age - 1) / 40;
                    int phase = (age - 1) % 40;
                    if (wave < 4) {
                        if (phase == 0) {
                            c.god.fronts.clear();
                            c.hit.clear();
                        }

                        double radius = c.spell.radius * Math.min(1.0, (phase + 1) / 32.0);

                        for (LivingEntity enemyxxx : enemies(c, c.pos, radius)) {
                            if (c.god.fronts.add(enemyxxx.getUUID())) {
                                hitAt(c, enemyxxx, c.pos, wave == 3 ? 2.0F : 1.5F);
                                if (!enemyxxx.getType().is(EntityTypes.BOSSES)) {
                                    Vec3 d = enemyxxx.position().subtract(c.pos).multiply(1.0, 0.0, 1.0).normalize();
                                    enemyxxx.push(d.x * 0.7, 0.45, d.z * 0.7);
                                    enemyxxx.hurtMarked = true;
                                }
                            }
                        }

                        if (phase == 0) {
                            GodSoundtrack.impact(c, c.pos, wave == 3);
                            if (wave == 3) {
                                SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.HIT, c.pos, c.pos.add(0.0, 1.0, 0.0), c.spell.radius);
                            }
                        }
                    }
                    break;
                case WARDENS_JUDGEMENT:
                    if (age < 120 && age % 20 == 1) {
                        SpellAudio.world(c.level, c.god.top, "entity.warden.heartbeat", 1.0F, 0.65F);
                    }

                    if (age >= 80 && age < 120 && age % 4 == 0) {
                        double t = (age - 80) / 40.0;
                        Vec3 head = c.god.top.lerp(c.pos, t * t);
                        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.STRIKE, head, c.pos, 8.0);
                    }

                    if (age == 120) {
                        nativePulse(c, c.pos, c.spell.radius, 1.5F, DamageTypes.SONIC_BOOM);

                        for (LivingEntity enemyxxxx : enemies(c, c.pos, c.spell.radius)) {
                            SpellEngine.effect(enemyxxxx, ArcanaEffects.DEAFENED, 160, 0);
                            SpellEngine.effect(enemyxxxx, MobEffects.DARKNESS, 60, 0);
                        }

                        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.HIT, c.pos, c.pos.add(0.0, 1.0, 0.0), c.spell.radius);
                        GodSoundtrack.impact(c, c.pos, true);
                    }
            }

            return true;
        }
    }

    static void cleanup(SpellEngine.Cast c) {
        if (c.spell == Spell.DRAGON_PRIMORDIAL_INFERNO && c.caster.hasEffect(ArcanaEffects.DRAGON_WINGS)) {
            c.caster.removeEffect(ArcanaEffects.DRAGON_WINGS);
            SpellEngine.effect(c.caster, MobEffects.SLOW_FALLING, 100, 0);
        }
    }

    private static void volcanicEruption(SpellEngine.Cast c, int wave) {
        for (int i = 0; i < 10; i++) {
            double distance = 7 + i % 3 * 5;
            double angle = i * Math.PI / 5.0 + wave * 0.37;
            Vec3 destination = c.pos.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
            Vec3 source = c.pos.add(0.0, 5.0, 0.0);
            int life = 24;
            CaveVisual rock = CaveVisual.spawn(c, 12, source, 2.3F, life);
            rock.arcTo(destination.add(0.0, 0.8, 0.0), life);
        }

        SpellVisuals.send(c.level, c.spell, SpellVisuals.Stage.STRIKE, c.pos.add(0.0, 3.0, 0.0), c.pos.add(0.0, 14.0, 0.0), 12.0);
    }

    private GodSpells() {
    }

    private record Lock(ServerLevel level, Spell spell, Vec3 point) {
    }

    static final class State {
        Entity focus;
        GodAvatar avatar;
        Vec3 top;
        Vec3 blastFrom;
        Vec3 blastEnd;
        final Set<UUID> fronts = new HashSet<>();
        float healing;
        int lastAudioAge = -100;
        int lastFinalAudioAge = -100;
    }
}
