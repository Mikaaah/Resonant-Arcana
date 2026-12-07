package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import java.util.function.BiConsumer;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Mana sustain, real damage hooks, three-plane interception and native instant casting. */
final class RhoAiasChecks {
    static void run(ServerLevel level,BiConsumer<Boolean,String> check){
        var p=new ExpansionChecks.CombatPlayer(level,new GameProfile(UUID.fromString("188a48ce-5f3f-4abd-a1a6-4000271268e4"),"RhoTest"));
        // FakePlayer.tick() does not count down vanilla's initial spawn grace.
        try{var grace=net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");grace.setAccessible(true);grace.setInt(p,0);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        p.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MAX_MANA).setBaseValue(10000);
        var data=MagicData.getPlayerMagicData(p);data.setServerPlayer(p);if(data.getSyncedData()==null)data.setSyncedData(new io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData(p));
        var team=level.getScoreboard().addPlayerTeam("rho_test");team.setAllowFriendlyFire(false);level.getScoreboard().addPlayerToTeam(p.getScoreboardName(),team);
        var front=ExpansionChecks.enemy(level,0,12);var rear=ExpansionChecks.enemy(level,0,-6);var friend=ExpansionChecks.enemy(level,0,-2);var side=ExpansionChecks.enemy(level,12,0);level.getScoreboard().addPlayerToTeam(friend.getScoreboardName(),team);
        List<Entity> spawned=new ArrayList<>();var difficulty=level.getDifficulty();level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
        try{
            reset(p);check.accept(SpellEngine.cast(p,Spell.RHO_AIAS),"Rho Aias instantly starts without a target or upfront charge");
            check.accept(RhoAias.SHIELDS==3&&RhoAias.RADIUS==6&&RhoAias.GAP>1,"twelve-block flower has three separate forward shield planes");
            check.accept(!SpellEngine.canStart(p,Spell.RHO_AIAS),"a caster cannot stack sustained Rho Aias");
            var hit=event(level,p,front,100000);check.accept(hit.isCanceled()&&hit.getAmount()==0&&data.getMana()==1000,"an arbitrarily large frontal hit is fully negated without capacity or extra hit cost");
            for(int i=0;i<100;i++)event(level,p,front,1000);check.accept(RhoAias.active(p)!=null&&data.getMana()==1000,"repeated heavy hits cannot shatter the shield or charge per-hit mana");
            hit=event(level,p,rear,6);check.accept(!hit.isCanceled(),"rear attacks still bypass the forward barrier");
            hit=event(level,p,side,6);check.accept(!hit.isCanceled(),"side attacks outside all four planes pass");
            hit=event(level,friend,front,500);check.accept(hit.isCanceled(),"allies behind the barrier receive complete frontal protection");
            friend.setPos(0,81,10);hit=event(level,friend,front,9);check.accept(!hit.isCanceled(),"an ally in front of every shield receives no remote immunity");friend.setPos(0,81,-2);
            var fire=new LivingIncomingDamageEvent(p,new net.neoforged.neoforge.common.damagesource.DamageContainer(level.damageSources().onFire(),6));NeoForge.EVENT_BUS.post(fire);check.accept(!fire.isCanceled(),"environmental damage is not a frontal attack");
            p.hurt(level.damageSources().indirectMagic(front,front),10000);check.accept(p.getHealth()==20,"real massive spell damage is canceled by the registered NeoForge hook");
            tick(20);check.accept(data.getMana()==980&&RhoAias.active(p)!=null,"stationary sustain drains exactly twenty mana per second");
            tick(300);check.accept(RhoAias.active(p)!=null&&data.getMana()==680,"mana sustains the shield beyond its former fixed ten-second duration");
            p.setYRot(90);SpellEngine.tick();check.accept(RhoAias.active(p).normal.x<-.99,"looking around turns the barrier without canceling it");
            p.setPos(.1,81,0);SpellEngine.tick();check.accept(RhoAias.active(p)==null,"walking cancels the barrier");
            check.accept(SpellEngine.canStart(p,Spell.RHO_AIAS)&&SpellEngine.cast(p,Spell.RHO_AIAS),"movement cancellation has no recast cooldown");
            p.setPos(.1,81.1,0);SpellEngine.tick();check.accept(RhoAias.active(p)==null,"vertical movement including jumping cancels the barrier");
            reset(p);SpellEngine.cast(p,Spell.RHO_AIAS);p.setPos(10,81,0);hit=event(level,p,front,6);check.accept(!hit.isCanceled(),"teleporting invalidates protection before the next engine tick");SpellEngine.tick();check.accept(RhoAias.active(p)==null,"teleport cleanup removes the projection");
            reset(p);data.setMana(3);SpellEngine.cast(p,Spell.RHO_AIAS);tick(3);check.accept(data.getMana()==0&&RhoAias.active(p)==null,"running out of mana cancels without a negative balance");check.accept(!SpellEngine.canStart(p,Spell.RHO_AIAS),"zero mana cannot start a free barrier");
            reset(p);data.setMana(.5f);check.accept(!SpellEngine.canStart(p,Spell.RHO_AIAS),"less than one tick of mana cannot start the shield");
            reset(p);SpellEngine.cast(p,Spell.RHO_AIAS);
            var huge=arrow(level,front,new Vec3(0,85,9),new Vec3(0,0,-20));huge.setBaseDamage(10000);spawned.add(huge);SpellEngine.tick();check.accept(huge.isRemoved(),"even an oversized projectile is intercepted without damage overflow");
            var friendly=arrow(level,p,new Vec3(0,85,0),new Vec3(0,0,10));spawned.add(friendly);SpellEngine.tick();check.accept(!friendly.isRemoved(),"the caster's outgoing arrows pass through");
            var allied=arrow(level,friend,new Vec3(0,85,9),new Vec3(0,0,-10));spawned.add(allied);SpellEngine.tick();check.accept(!allied.isRemoved(),"allied incoming arrows pass without mana cost");
            var grazing=arrow(level,front,new Vec3(8,85,9),new Vec3(0,0,-10));spawned.add(grazing);SpellEngine.tick();check.accept(!grazing.isRemoved(),"shots outside the giant silhouette remain live");
            // Each disc intercepts a shot originating inside the plane in front of it.
            for(int layer=1;layer<=3;layer++){
                var state=RhoAias.active(p);double z=state.center.z+layer*RhoAias.GAP;
                var shot=arrow(level,front,new Vec3(0,85,z+.2),new Vec3(0,0,-.4));spawned.add(shot);SpellEngine.tick();check.accept(shot.isRemoved(),"independent shield disc intercepts at depth "+layer);
            }
            var fast=arrow(level,front,new Vec3(0,85,20),new Vec3(0,0,-40));spawned.add(fast);var impact=new net.neoforged.neoforge.event.entity.ProjectileImpactEvent(fast,new BlockHitResult(new Vec3(0,85,0),net.minecraft.core.Direction.NORTH,new BlockPos(0,85,0),false));NeoForge.EVENT_BUS.post(impact);check.accept(impact.isCanceled()&&fast.isRemoved(),"fast arrows cannot tunnel through the barrier at an impact");
            reset(p);level.setBlockAndUpdate(new BlockPos(0,86,5),Blocks.STONE.defaultBlockState());try{SpellEngine.cast(p,Spell.RHO_AIAS);SpellEngine.tick();check.accept(RhoAias.active(p).blocked,"a wall ahead suppresses the four-plane projection");}finally{level.setBlockAndUpdate(new BlockPos(0,86,5),Blocks.AIR.defaultBlockState());}
            for(int i=0;i<196;i++){double a=i*Math.PI*2/196;check.accept(RhoAias.outline(a)>=4.31&&RhoAias.outline(a)<=6.001,"giant seven-petal geometry stays within six blocks "+i);}
            var v=new WandNetwork.Visual(Spell.RHO_AIAS.ordinal(),SpellVisuals.Stage.AREA.ordinal(),0,86,3.5,0,86,4.5,3);var msg=new WandNetwork.RhoFocus(p.getId(),3,v);var buf=new RegistryFriendlyByteBuf(Unpooled.buffer(),level.registryAccess());try{WandNetwork.RhoFocus.CODEC.encode(buf,msg);check.accept(WandNetwork.RhoFocus.CODEC.decode(buf).equals(msg),"three-disc visual packet codec round trip");}finally{buf.release();}
            check.accept(!new WandNetwork.RhoFocus(p.getId(),4,v).valid()&&!new WandNetwork.RhoFocus(p.getId(),Float.NaN,v).valid(),"visual packets reject invalid shield counts");
            nativeCast(level,p,check);
        }finally{level.getServer().setDifficulty(difficulty,true);spawned.forEach(Entity::discard);front.discard();rear.discard();friend.discard();side.discard();SpellEngine.clear();level.getScoreboard().removePlayerTeam(team);p.discard();}
    }
    private static void tick(int n){for(int i=0;i<n;i++)SpellEngine.tick();}
    private static void reset(ExpansionChecks.CombatPlayer p){ExpansionChecks.reset(p);MagicData.getPlayerMagicData(p).setMana(1000);}
    private static LivingIncomingDamageEvent event(ServerLevel l,LivingEntity victim,LivingEntity attacker,float amount){var event=new LivingIncomingDamageEvent(victim,new net.neoforged.neoforge.common.damagesource.DamageContainer(l.damageSources().mobAttack(attacker),amount));NeoForge.EVENT_BUS.post(event);return event;}
    private static Arrow arrow(ServerLevel l,Entity owner,Vec3 pos,Vec3 velocity){var a=new Arrow(EntityType.ARROW,l);a.setOwner(owner);a.setPos(pos);a.setDeltaMovement(velocity);a.setBaseDamage(2);l.addFreshEntity(a);return a;}
    private static void nativeCast(ServerLevel level,ExpansionChecks.CombatPlayer p,BiConsumer<Boolean,String> check){
        reset(p);var data=MagicData.getPlayerMagicData(p);level.addNewPlayer(p);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var regen=p.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MANA_REGEN);double old=regen.getBaseValue();regen.setBaseValue(0);
        var spell=io.redspace.ironsspellbooks.api.registry.SpellRegistry.REGISTRY.get(IronsCompat.id(Spell.RHO_AIAS));var manager=(io.redspace.ironsspellbooks.capabilities.magic.MagicManager)io.redspace.ironsspellbooks.api.magic.MagicHelper.MAGIC_MANAGER;var source=io.redspace.ironsspellbooks.api.spells.CastSource.SPELLBOOK;
        try{
            data.resetCastingState();data.getPlayerCooldowns().clearCooldowns();check.accept(spell.getEffectiveCastTime(1,p)==0&&spell.getSpellCooldown()==0&&spell.getManaCost(1)==0,"native Rho Aias has no windup, cooldown or upfront mana cost");
            check.accept(spell.attemptInitiateCast(net.minecraft.world.item.ItemStack.EMPTY,1,level,p,source,true,"mainhand"),"native Iron's casting accepts instant Rho Aias");manager.tick(level);check.accept(RhoAias.active(p)!=null&&data.getMana()==1000,"native release immediately creates the barrier without a delayed cast bar");
            tick(20);check.accept(data.getMana()==980,"native barrier uses the player's shared Iron's mana pool");p.setPos(0,81,1);SpellEngine.tick();check.accept(RhoAias.active(p)==null,"native-cast barrier cancels on movement");
            manager.tick(level);check.accept(!data.getPlayerCooldowns().isOnCooldown(spell),"native cancellation leaves no cooldown");data.resetCastingState();check.accept(spell.attemptInitiateCast(net.minecraft.world.item.ItemStack.EMPTY,1,level,p,source,true,"mainhand"),"native spell can restart immediately after movement cancellation");
        }finally{regen.setBaseValue(old);data.resetCastingState();data.getPlayerCooldowns().clearCooldowns();SpellEngine.clear();}
    }
    private RhoAiasChecks(){}
}
