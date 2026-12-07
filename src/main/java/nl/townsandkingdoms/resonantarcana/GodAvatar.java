package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** Unsaved, invulnerable model carrier. It never instantiates a boss on the server. */
final class GodAvatar extends Entity implements BossSpellVisual {
    static final int SANDWORM=0,YETI=1,DRAGON_WINGS=2,TREMOR_HEAD=3;
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,ResonantArcana.ID);
    static final DeferredHolder<EntityType<?>,EntityType<GodAvatar>> TYPE=TYPES.register("god_avatar",()->EntityType.Builder.<GodAvatar>of(GodAvatar::new,MobCategory.MISC).sized(2,3).noSave().clientTrackingRange(12).updateInterval(1).build("resonant_arcana:god_avatar"));
    private static final EntityDataAccessor<Integer> KIND=SynchedEntityData.defineId(GodAvatar.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER=SynchedEntityData.defineId(GodAvatar.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE=SynchedEntityData.defineId(GodAvatar.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CHARGING=SynchedEntityData.defineId(GodAvatar.class,EntityDataSerializers.BOOLEAN);
    private long expires;
    Object clientActor;
    GodAvatar(EntityType<?> type,Level level){super(type,level);noPhysics=true;setNoGravity(true);setInvulnerable(true);setSilent(true);}
    static void register(IEventBus bus){TYPES.register(bus);}
    static GodAvatar create(net.minecraft.server.level.ServerPlayer owner,int kind,Vec3 position){
        GodAvatar avatar=TYPE.get().create(owner.serverLevel());
        avatar.entityData.set(KIND,kind);avatar.entityData.set(OWNER,owner.getId());avatar.setPos(position);
        avatar.setYRot(owner.getYRot());avatar.yRotO=avatar.getYRot();avatar.keepAlive(0,true);
        owner.serverLevel().addFreshEntity(avatar);return avatar;
    }
    int kind(){return entityData.get(KIND);} int ownerId(){return entityData.get(OWNER);}
    int age(){return entityData.get(AGE);} boolean charging(){return entityData.get(CHARGING);}
    boolean attached(){return kind()==DRAGON_WINGS||kind()==TREMOR_HEAD;}
    void keepAlive(int age,boolean charging){entityData.set(AGE,Math.max(0,age));entityData.set(CHARGING,charging);expires=level().getGameTime()+24;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){b.define(KIND,0).define(OWNER,-1).define(AGE,0).define(CHARGING,true);}
    @Override public void tick(){
        super.tick();
        if(attached()){
            Entity owner=level().getEntity(ownerId());
            if(owner!=null){setPos(owner.position());setYRot(owner.getYRot());}
            else if(!level().isClientSide()){discard();return;}
        }
        if(!level().isClientSide()&&level().getGameTime()>expires)discard();
    }
    @Override public boolean isPickable(){return false;}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeCollidedWith(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag nbt){discard();}
    @Override protected void addAdditionalSaveData(CompoundTag nbt){}
}
