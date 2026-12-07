package nl.townsandkingdoms.resonantarcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

/** Attackable, non-saving anchor; presentation is supplied by particles and item displays. */
final class ExpansionConstruct extends PathfinderMob implements BossSpellVisual {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,ResonantArcana.ID);
    static final DeferredHolder<EntityType<?>,EntityType<ExpansionConstruct>> TYPE=TYPES.register("tactical_construct",()->EntityType.Builder.<ExpansionConstruct>of(ExpansionConstruct::new,MobCategory.MISC).sized(1,2).noSave().clientTrackingRange(8).updateInterval(2).build("resonant_arcana:tactical_construct"));
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> OWNER=net.minecraft.network.syncher.SynchedEntityData.defineId(ExpansionConstruct.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> STYLE=net.minecraft.network.syncher.SynchedEntityData.defineId(ExpansionConstruct.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(OWNER,-1).define(STYLE,0);}
    void appearance(int owner,boolean echo){entityData.set(OWNER,owner);entityData.set(STYLE,echo?0:1);}
    void shadowOf(int target){entityData.set(OWNER,target);entityData.set(STYLE,2);}
    boolean shadow(){return entityData.get(STYLE)==2;}
    int owner(){return entityData.get(OWNER);}boolean echo(){return entityData.get(STYLE)==0;}
    ExpansionSpells.State controller;
    ExpansionConstruct(EntityType<? extends PathfinderMob> type,Level level){super(type,level);setNoAi(true);setNoGravity(true);setSilent(true);}
    static void register(IEventBus bus){TYPES.register(bus);bus.addListener((EntityAttributeCreationEvent event)->event.put(TYPE.get(),Mob.createMobAttributes().build()));}
    @Override public void tick(){super.tick();if(!level().isClientSide&&(controller==null||controller.done||controller.c.age>=controller.c.duration))discard();}
    @Override protected void registerGoals(){}
    @Override public boolean isPushable(){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
}
