package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class CaveVisual extends Entity implements BossSpellVisual {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "resonant_arcana");
    static final DeferredHolder<EntityType<?>, EntityType<CaveVisual>> TYPE = TYPES.register(
        "cave_spell_visual",
        () -> Builder.of(CaveVisual::new, MobCategory.MISC)
            .sized(2.0F, 3.0F)
            .noSave()
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("resonant_arcana:cave_spell_visual")
    );
    private static final EntityDataAccessor<Integer> MODEL = SynchedEntityData.defineId(CaveVisual.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(CaveVisual.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(CaveVisual.class, EntityDataSerializers.FLOAT);
    static final String[] MODELS = new String[]{
        "vallumraptor",
        "dinosaur_spirit",
        "luxtructosaurus",
        "tremorzilla",
        "hullbreaker",
        "forsaken",
        "nuclear_bomb",
        "desolate_dagger",
        "gumball",
        "spinning_peppermint",
        "sugar_staff_hex",
        "gum_worm",
        "tephra",
        "wave",
        "water_bolt"
    };
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(CaveVisual.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(CaveVisual.class, EntityDataSerializers.INT);
    long lastBeamFrame = -1L;
    Entity renderProxy;
    private static final EntityDataAccessor<Float> GRAVITY = SynchedEntityData.defineId(CaveVisual.class, EntityDataSerializers.FLOAT);

    CaveVisual(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    void arcTo(Vec3 destination, int ticks) {
        float gravity = 0.055F;
        this.entityData.set(GRAVITY, gravity);
        Vec3 v = destination.subtract(this.position()).scale(1.0 / ticks);
        this.setDeltaMovement(v.add(0.0, gravity * (ticks - 1) * 0.5, 0.0));
    }

    static CaveVisual spawn(SpellEngine.Cast cast, int model, Vec3 position, float scale, int ticks) {
        CaveVisual visual = TYPE.get().create(cast.level);
        visual.entityData.set(MODEL, model);
        visual.entityData.set(VARIANT, model == 18 ? 1 : CavesCompat.beamVariant(cast.caster));
        visual.entityData.set(OWNER, cast.caster.getId());
        visual.entityData.set(LIFE, ticks);
        visual.entityData.set(SCALE, scale);
        visual.setPos(position);
        visual.setYRot((float)Math.toDegrees(Math.atan2(-cast.dir.x, cast.dir.z)));
        visual.yRotO = visual.getYRot();
        cast.level.addFreshEntity(visual);
        cast.centrepieces.add(visual);
        return visual;
    }

    int variant() {
        return this.entityData.get(VARIANT);
    }

    int owner() {
        return this.entityData.get(OWNER);
    }

    int model() {
        return this.entityData.get(MODEL);
    }

    float scale() {
        return this.entityData.get(SCALE);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(GRAVITY, 0.0F).define(VARIANT, 0).define(OWNER, -1).define(MODEL, 0).define(LIFE, 60).define(SCALE, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getDeltaMovement().lengthSqr() > 0.0) {
            this.setPos(this.position().add(this.getDeltaMovement()));
        }

        if (this.entityData.get(GRAVITY) > 0.0F) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, -this.entityData.get(GRAVITY), 0.0));
        }

        if (this.tickCount > this.entityData.get(LIFE)) {
            this.discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
