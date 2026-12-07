package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import java.util.function.BiConsumer;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Real tactical release and lifecycle fixtures, extended with per-mechanic regressions. */
final class ExpansionChecks {
    static void run(ServerLevel level,BiConsumer<Boolean,String> check){
        var p=new CombatPlayer(level,new GameProfile(UUID.fromString("72d5f9de-73de-4502-9a7a-ae8fc83b08b9"),"TacticalTest"));p.setPos(0,81,0);p.setYRot(0);p.setXRot(0);
        var spells=Arrays.stream(Spell.values()).filter(ExpansionSpells::handles).toList();check.accept(spells.size()==20,"all twenty tactical spells exist");
        var team=level.getScoreboard().addPlayerTeam("tactical_team");team.setAllowFriendlyFire(false);level.getScoreboard().addPlayerToTeam(p.getScoreboardName(),team);
        try{
            for(var s:spells){
                check.accept(s.available()==((!CavesCompat.optional(s)||CavesCompat.available())&&(!BossesRiseCompat.optional(s)||BossesRiseCompat.available())),"tactical optional registration gate: "+s);
                if(!s.available())continue;
                reset(p);Zombie a=enemy(level,0,6),b=enemy(level,3,6),friend=enemy(level,0,4);level.getScoreboard().addPlayerToTeam(friend.getScoreboardName(),team);
                try{check.accept(SpellEngine.cast(p,s),"tactical spell releases: "+s);for(int i=0;i<650;i++)SpellEngine.tick();check.accept(SpellEngine.activeCount()==0,"tactical spell expires: "+s);check.accept(level.getEntitiesOfClass(ExpansionConstruct.class,p.getBoundingBox().inflate(64)).isEmpty(),"tactical constructs clean up: "+s);check.accept(level.getBlockState(new BlockPos(0,80,6)).is(Blocks.STONE),"tactical spell preserves terrain: "+s);}
                finally{a.discard();b.discard();friend.discard();SpellEngine.clear();}
            }
            mechanics(level,p,team,check);boundaries(level,p,team,check);nativeCasting(level,p,team,check);
        }finally{SpellEngine.clear();level.getScoreboard().removePlayerTeam(team);p.discard();}
    }
    private static void mechanics(ServerLevel level,CombatPlayer p,net.minecraft.world.scores.PlayerTeam team,BiConsumer<Boolean,String> check){
        var a=enemy(level,0,6);var b=enemy(level,3,6);var friend=enemy(level,0,4);level.getScoreboard().addPlayerToTeam(friend.getScoreboardName(),team);
        var temporary=new ArrayList<Entity>();
        try{
            reset(p);var drop=new net.minecraft.world.entity.item.ItemEntity(level,3,81,0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));drop.setNoPickUpDelay();drop.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);level.addFreshEntity(drop);temporary.add(drop);
            var delayed=new net.minecraft.world.entity.item.ItemEntity(level,4,81,0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));delayed.setPickUpDelay(100);delayed.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);level.addFreshEntity(delayed);temporary.add(delayed);
            var foreign=new net.minecraft.world.entity.item.ItemEntity(level,5,81,0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));foreign.setNoPickUpDelay();foreign.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);foreign.setTarget(UUID.randomUUID());level.addFreshEntity(foreign);temporary.add(foreign);
            start(p,Spell.ARCANE_HAND,check);tick(1);check.accept(drop.getDeltaMovement().x<0&&delayed.getDeltaMovement().lengthSqr()==0&&foreign.getDeltaMovement().lengthSqr()==0,"Arcane Hand attracts eligible drops and respects pickup delay and ownership");
            reset(p);var prism=start(p,Spell.SPELL_PRISM,check);var arrow=arrow(level,p,prism.first,prism.second.subtract(prism.first).normalize());temporary.add(arrow);tick(1);
            check.accept(prism.used&&arrow.getPersistentData().getBoolean("resonant_arcana_redirected")&&prism.paths.size()==1,"Spell Prism redirects one owned arrow and records a one-time route");var untouched=arrow(level,p,prism.first,new net.minecraft.world.phys.Vec3(0,0,1));temporary.add(untouched);tick(2);check.accept(!untouched.getPersistentData().getBoolean("resonant_arcana_redirected"),"used prism cannot redirect a second projectile");
            reset(p);check.accept(SpellEngine.cast(p,Spell.BLOOD_PRICE)&&p.getHealth()==16&&friend.getAbsorptionAmount()==6,"Blood Price trades four health for six ally absorption");
            reset(p);p.setHealth(2);friend.removeAllEffects();friend.setAbsorptionAmount(0);SpellEngine.cast(p,Spell.BLOOD_PRICE);check.accept(p.getHealth()==1&&friend.getAbsorptionAmount()==1.5f,"Blood Price clamps its donation to one surviving health");friend.removeAllEffects();friend.setAbsorptionAmount(0);
            reset(p);var fuse=start(p,Spell.CINDER_FUSE,check);tick(39);check.accept(a.getHealth()==1024&&b.getHealth()==1024,"Cinder Fuse waits two seconds before damage");tick(1);check.accept(a.getHealth()<1024&&b.getHealth()<1024&&friend.getHealth()==1024,"Cinder Fuse detonates marked enemies without hurting allies");restore(a,b,friend);
            reset(p);var passage=start(p,Spell.FOLDED_PASSAGE,check);var end=passage.second;tick(1);check.accept(p.position().distanceToSqr(end)<.001,"Folded Passage transports the caster to a supported exit");tick(50);check.accept(p.position().distanceToSqr(end)<.001,"Folded Passage arrival latch prevents stationary return loops after cooldown");
            reset(p);var swap=start(p,Spell.ORBIT_EXCHANGE,check);var pa=a.position();var pb=b.position();tick(20);check.accept(a.position().equals(pb)&&b.position().equals(pa),"Orbit Exchange swaps the two warned targets after one second");a.setPos(0,81,6);b.setPos(3,81,6);
            reset(p);var rail=start(p,Spell.STORM_RAIL,check);tick(1);float health=a.getHealth();tick(15);check.accept(health<1024&&a.getHealth()==health,"Storm Rail shocks each crossing enemy only once");check.accept(ExpansionSpells.recast(p,Spell.STORM_RAIL)&&p.position().distanceToSqr(rail.second)<.001,"Storm Rail recast dashes to its clear endpoint");restore(a,b,friend);
            reset(p);a.setTarget(friend);var echo=start(p,Spell.ECHO_DECOY,check);tick(1);check.accept(a.getTarget()==echo.construct,"Echo Decoy attracts ordinary hostile mob targeting");echo.construct.hurt(level.damageSources().mobAttack(a),100);check.accept(echo.stored==48&&echo.construct.isAlive(),"Echo Decoy is attackable and caps stored hostile damage at forty-eight");echo.construct.hurt(level.damageSources().onFire(),10);check.accept(echo.stored==48,"Echo Decoy ignores environmental damage for stored attacks");tick(119);check.accept(a.getHealth()<=988&&a.getTarget()==friend,"Echo Decoy releases stored sonic damage and restores prior targeting");restore(a,b,friend);
            reset(p);var choir=start(p,Spell.CHOIR_OF_THE_LOST,check);for(int i=0;i<9;i++){var doomed=enemy(level,2,5);temporary.add(doomed);doomed.hurt(level.damageSources().playerAttack(p),2000);}check.accept(choir.souls==8,"Choir of the Lost caps nearby caster-kill souls at eight");p.setHealth(5);p.setShiftKeyDown(true);ExpansionSpells.recast(p,Spell.CHOIR_OF_THE_LOST);tick(81);check.accept(p.getHealth()>5&&choir.souls==0,"sneak-recast choir spends its souls on healing exactly once");
            reset(p);var relay=start(p,Spell.MYCELIAL_RELAY,check);friend.setHealth(900);friend.setPos(relay.second);p.setHealth(5);p.heal(8);check.accept(p.getHealth()==13&&friend.getHealth()==904&&relay.spent==4,"Mycelial Relay copies half effective healing without recursive echoes");p.setHealth(1);p.heal(19);check.accept(relay.spent==12&&friend.getHealth()==912,"Mycelial Relay enforces its twelve-health total budget");restore(a,b,friend);friend.setPos(0,81,4);
            reset(p);var aegis=start(p,Spell.MARTYRS_AEGIS,check);friend.hurt(level.damageSources().mobAttack(a),10);check.accept(Math.abs(p.getHealth()-16.5)<.001&&Math.abs(friend.getHealth()-1017.5)<.001,"Martyr's Aegis transfers thirty-five percent of eligible incoming damage");p.setHealth(2);friend.invulnerableTime=0;friend.hurt(level.damageSources().mobAttack(a),100);check.accept(p.getHealth()==1&&aegis.spent==4.5,"Martyr's Aegis cannot spend the caster's final health");restore(a,b,friend);
            reset(p);var mirror=start(p,Spell.MIRROR_ICE,check);var incoming=arrow(level,a,mirror.first.add(0,0,1),new net.minecraft.world.phys.Vec3(0,0,-1));var friendly=arrow(level,p,mirror.first.add(1,0,1),new net.minecraft.world.phys.Vec3(0,0,-1));temporary.add(incoming);temporary.add(friendly);tick(1);check.accept(incoming.isRemoved()&&!friendly.isRemoved()&&mirror.shots.size()==1,"Mirror Ice captures hostile frontal arrows while preserving allied arrows");ExpansionSpells.recast(p,Spell.MIRROR_ICE);var reflected=level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Arrow.class,p.getBoundingBox().inflate(4),e->e!=friendly&&e!=arrow&&e!=untouched&&!e.isRemoved()&&e.getOwner()==p&&e.getPersistentData().getBoolean("resonant_arcana_redirected"));temporary.addAll(reflected);check.accept(reflected.size()==1&&reflected.get(0).pickup==net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED&&!reflected.get(0).getUUID().equals(incoming.getUUID()),"Mirror Ice releases a new caster-owned arrow with pickup disabled");check.accept(mirror.shots.isEmpty(),"Mirror Ice consumes its stored projectile exactly once");
            if(Spell.LODESTONE_SNARE.available()){
                reset(p);var snare=start(p,Spell.LODESTONE_SNARE,check);a.setPos(snare.c.pos);a.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);tick(1);check.accept(a.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)&&a.getDeltaMovement().lengthSqr()>0,"Lodestone Snare pulls and slows enemies crossing its line");a.setPos(0,81,6);restore(a,b,friend);
                reset(p);var amber=start(p,Spell.AMBER_STASIS,check);p.hurt(level.damageSources().mobAttack(a),10);check.accept(p.getHealth()==20&&!SpellEngine.canStart(p,Spell.SPARK),"Amber Stasis blocks ordinary damage and new spell releases");p.setPos(1,81,0);tick(1);check.accept(p.position().equals(amber.first)&&p.getDeltaMovement().lengthSqr()==0,"Amber Stasis holds the caster in place");var event=new io.redspace.ironsspellbooks.api.events.SpellPreCastEvent(p,IronsCompat.id(Spell.SPARK).toString(),1,io.redspace.ironsspellbooks.api.registry.SchoolRegistry.EVOCATION.get(),io.redspace.ironsspellbooks.api.spells.CastSource.SPELLBOOK);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);check.accept(event.isCanceled(),"Amber Stasis vetoes other Iron's spell casts through the native pre-cast event");p.hurt(level.damageSources().fellOutOfWorld(),2);check.accept(p.getHealth()<20,"Amber Stasis permits invulnerability-bypassing damage");tick(39);check.accept(!ExpansionSpells.inStasis(p),"Amber Stasis ends after two seconds");
                reset(p);p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON,100));p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER,100));var bloom=start(p,Spell.FALLOUT_BLOOM,check);check.accept(bloom.souls==2&&!p.hasEffect(net.minecraft.world.effect.MobEffects.POISON)&&!p.hasEffect(net.minecraft.world.effect.MobEffects.WITHER),"Fallout Bloom counts and removes allied poison and wither");tick(20);check.accept(Math.abs(1024-a.getHealth()-20)<.001,"Fallout Bloom adds four base damage per cleansed affliction");restore(a,b,friend);
                reset(p);var bell=start(p,Spell.PRESSURE_BELL,check);friend.setPos(bell.c.pos);friend.setAirSupply(0);for(int i=0;i<13;i++){var shot=arrow(level,a,bell.c.pos.add(5,1,0),new net.minecraft.world.phys.Vec3(-1,0,0));temporary.add(shot);}tick(1);check.accept(bell.souls==12&&friend.getAirSupply()==friend.getMaxAirSupply()&&friend.hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING),"Pressure Bell supplies breath and caps interception at twelve incoming shots");ExpansionSpells.recast(p,Spell.PRESSURE_BELL);check.accept(a.getHealth()<1024&&friend.getHealth()==1024,"Pressure Bell collapse damages enemies while protecting allies");friend.setPos(0,81,4);restore(a,b,friend);
                reset(p);var shadow=start(p,Spell.STOLEN_SHADOW,check);friend.hurt(level.damageSources().mobAttack(a),30);check.accept(shadow.releasing&&shadow.stored==30,"Stolen Shadow records the next successful attack and caps its amplified echo");tick(9);check.accept(a.getHealth()==1024,"Stolen Shadow warns before the half-second echo");tick(1);check.accept(a.getHealth()==994,"Stolen Shadow returns its thirty-damage capped slash once");restore(a,b,friend);
                reset(p);var pad=start(p,Spell.CARAMEL_CATAPULT,check);friend.setPos(pad.c.pos);tick(1);check.accept(friend.getDeltaMovement().y==0,"Caramel Catapult waits for its visible spring windup");tick(8);check.accept(friend.getDeltaMovement().y>1.4&&friend.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)&&a.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"Caramel Catapult launches allies with Slow Falling and sticks enemies");friend.setPos(0,81,4);restore(a,b,friend);
            }
            if(Spell.OATHBREAKER_CHAINS.available()){
                reset(p);var oath=start(p,Spell.OATHBREAKER_CHAINS,check);oath.construct.hurt(level.damageSources().playerAttack(p),20);check.accept(a.getHealth()==1009&&b.getHealth()==1009&&friend.getHealth()==1024&&oath.spent==30,"Oathbreaker anchor transmits allied melee damage only to chained enemies");tick(10);a.invulnerableTime=b.invulnerableTime=0;oath.construct.hurt(level.damageSources().playerAttack(p),100);check.accept(oath.spent==60,"Oathbreaker Chains cannot exceed its total sixty-health budget");restore(a,b,friend);
                reset(p);a.setTarget(friend);start(p,Spell.WHITEOUT_HUNT,check);tick(1);check.accept(a.getTarget()==null&&a.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING),"Whiteout Hunt disrupts hostile mob targeting and reveals enemy tracks");
            }
        }finally{temporary.forEach(Entity::discard);a.discard();b.discard();friend.discard();SpellEngine.clear();}
    }
    private static ExpansionSpells.State start(CombatPlayer p,Spell spell,BiConsumer<Boolean,String> check){check.accept(SpellEngine.cast(p,spell),"mechanic fixture releases: "+spell);return ExpansionSpells.active(p,spell);}
    private static void tick(int n){for(int i=0;i<n;i++)SpellEngine.tick();}
    private static void restore(Zombie... entities){for(var v:entities){v.setHealth(1024);v.removeAllEffects();v.setAbsorptionAmount(0);v.invulnerableTime=0;v.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);}}
    private static net.minecraft.world.entity.projectile.Arrow arrow(ServerLevel level,Entity owner,net.minecraft.world.phys.Vec3 point,net.minecraft.world.phys.Vec3 velocity){var shot=new net.minecraft.world.entity.projectile.Arrow(EntityType.ARROW,level);shot.setOwner(owner);shot.setPos(point);shot.setDeltaMovement(velocity);level.addFreshEntity(shot);return shot;}

    private static void boundaries(ServerLevel level,CombatPlayer p,net.minecraft.world.scores.PlayerTeam team,BiConsumer<Boolean,String> check){
        var friend=enemy(level,0,4);var a=enemy(level,0,6);level.getScoreboard().addPlayerToTeam(friend.getScoreboardName(),team);var temporary=new ArrayList<Entity>();
        try{
            reset(p);var rail=start(p,Spell.STORM_RAIL,check);BlockPos obstruction=BlockPos.containing(rail.second).above();level.setBlockAndUpdate(obstruction,Blocks.LAVA.defaultBlockState());
            try{ExpansionSpells.recast(p,Spell.STORM_RAIL);check.accept(p.position().equals(new net.minecraft.world.phys.Vec3(0,81,0)),"Storm Rail rejects newly hazardous upper-body exit fluid");}finally{level.setBlockAndUpdate(obstruction,Blocks.AIR.defaultBlockState());}
            reset(p);var mirror=start(p,Spell.MIRROR_ICE,check);for(int i=0;i<5;i++)temporary.add(arrow(level,a,mirror.first.add(i*.1,0,1),new net.minecraft.world.phys.Vec3(0,0,-1)));tick(1);check.accept(mirror.shots.size()==4&&temporary.stream().filter(Entity::isRemoved).count()==4,"Mirror Ice captures at most four projectiles");tick(160);check.accept(mirror.shots.isEmpty()&&!ExpansionSpells.canRecast(p,Spell.MIRROR_ICE),"unused mirror discards stored shots and recast permission on expiry");
            var shot=arrow(level,p,p.position().add(0,1,0),new net.minecraft.world.phys.Vec3(0,0,1));temporary.add(shot);shot.getPersistentData().putBoolean("resonant_arcana_redirected",true);var impact=new net.neoforged.neoforge.event.entity.ProjectileImpactEvent(shot,new net.minecraft.world.phys.EntityHitResult(friend));net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(impact);check.accept(impact.isCanceled(),"redirected projectiles pass through protected allies without damage");
            reset(p);var fuse=start(p,Spell.CINDER_FUSE,check);a.setPos(0,81,50);tick(1);a.setPos(0,81,6);tick(39);check.accept(a.getHealth()==1024&&fuse.marked.isEmpty(),"a severed Cinder Fuse does not reattach when its target returns");
            reset(p);var prism=start(p,Spell.SPELL_PRISM,check);check.accept(SpellEngine.cast(p,Spell.SPARK),"Spell Prism accepts an owned virtual bolt");tick(20);check.accept(prism.used&&a.getHealth()<1024,"Spell Prism bends a real Arcane Spark into the marked target");restore(a,friend);
            reset(p);var echo=start(p,Spell.ECHO_DECOY,check);echo.construct.hurt(level.damageSources().onFire(),10);check.accept(echo.stored==0,"Echo Decoy cannot generate stored damage from fire");
            reset(p);a.setPos(10,81,6);var boss=new net.minecraft.world.entity.boss.wither.WitherBoss(EntityType.WITHER,level);boss.setNoAi(true);boss.setPos(0,81,6);level.addFreshEntity(boss);temporary.add(boss);boss.setTarget(friend);
            check.accept(!SpellEngine.canStart(p,Spell.ORBIT_EXCHANGE),"Orbit Exchange refuses a tagged boss as the aimed swap target");var bossEcho=start(p,Spell.ECHO_DECOY,check);tick(1);check.accept(boss.getTarget()==friend,"Echo Decoy does not replace boss targeting");
            if(Spell.WHITEOUT_HUNT.available()){reset(p);start(p,Spell.WHITEOUT_HUNT,check);tick(1);check.accept(boss.getTarget()==friend,"Whiteout Hunt preserves boss targeting");}
            if(Spell.LODESTONE_SNARE.available()){reset(p);var snare=start(p,Spell.LODESTONE_SNARE,check);boss.setPos(snare.c.pos);boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);boss.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);tick(1);check.accept(boss.getDeltaMovement().lengthSqr()==0,"Lodestone Snare preserves tagged boss position even without knockback resistance");}
        }finally{temporary.forEach(Entity::discard);a.discard();friend.discard();SpellEngine.clear();}
    }

    private static void nativeCasting(ServerLevel level,CombatPlayer p,net.minecraft.world.scores.PlayerTeam team,BiConsumer<Boolean,String> check){
        var data=io.redspace.ironsspellbooks.api.magic.MagicData.getPlayerMagicData(p);
        if(data.getSyncedData()==null)data.setSyncedData(new io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData(p));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MAX_MANA).setBaseValue(1000);level.addNewPlayer(p);
        var manager=(io.redspace.ironsspellbooks.capabilities.magic.MagicManager)io.redspace.ironsspellbooks.api.magic.MagicHelper.MAGIC_MANAGER;
        var regen=p.getAttribute(io.redspace.ironsspellbooks.api.registry.AttributeRegistry.MANA_REGEN);double oldRegen=regen.getBaseValue();regen.setBaseValue(0);
        try{for(var selected:Arrays.stream(Spell.values()).filter(ExpansionSpells::handles).filter(Spell::available).toList()){
            reset(p);data.resetCastingState();data.getPlayerCooldowns().clearCooldowns();data.getPlayerRecasts().tick(10000);data.getPlayerCooldowns().clearCooldowns();data.setMana(1000);
            var a=enemy(level,0,6);var b=enemy(level,3,6);var friend=enemy(level,0,4);level.getScoreboard().addPlayerToTeam(friend.getScoreboardName(),team);
            var spell=io.redspace.ironsspellbooks.api.registry.SpellRegistry.REGISTRY.get(IronsCompat.id(selected));var source=io.redspace.ironsspellbooks.api.spells.CastSource.SPELLBOOK;
            try{
                check.accept(spell.attemptInitiateCast(net.minecraft.world.item.ItemStack.EMPTY,1,level,p,source,true,"mainhand"),"native request accepts tactical spell: "+selected);
                if(selected.castTicks()>0){
                    check.accept(data.isCasting()&&SpellEngine.activeCount()==0&&data.getMana()==1000,"native tactical windup has no early gameplay or mana cost: "+selected);
                    for(int t=0;t<spell.getEffectiveCastTime(1,p);t++)manager.tick(level);
                    check.accept(SpellEngine.activeCount()==0&&data.getMana()==1000,"tactical release waits for the complete native cast bar: "+selected);manager.tick(level);
                }else manager.tick(level);
                check.accept(data.getMana()==1000-spell.getManaCost(1),"native tactical release charges mana once: "+selected+" actual="+data.getMana()+" cost="+spell.getManaCost(1));
                if(ExpansionSpells.recastable(selected)){
                    check.accept(data.getPlayerRecasts().hasRecastForSpell(spell)&&!data.getPlayerCooldowns().isOnCooldown(spell),"tactical first release opens native recast: "+selected);
                    data.setMana(0);check.accept(spell.getEffectiveCastTime(1,p)==0&&spell.attemptInitiateCast(net.minecraft.world.item.ItemStack.EMPTY,1,level,p,source,true,"mainhand"),"tactical native recast works instantly with zero mana: "+selected);
                    check.accept(data.getMana()==0&&!data.getPlayerRecasts().hasRecastForSpell(spell)&&data.getPlayerCooldowns().isOnCooldown(spell),"free tactical recast starts normal native cooldown: "+selected);
                }
                reset(p);data.resetCastingState();data.getPlayerRecasts().tick(10000);data.getPlayerCooldowns().clearCooldowns();data.setMana(1000);
                if(selected.castTicks()>0){check.accept(spell.attemptInitiateCast(net.minecraft.world.item.ItemStack.EMPTY,1,level,p,source,true,"mainhand"),"tactical cancellation fixture starts: "+selected);manager.tick(level);IronsCompat.cancel(p);tick(300);check.accept(SpellEngine.activeCount()==0&&data.getMana()==1000&&!data.getPlayerRecasts().hasRecastForSpell(spell),"cancelled tactical spell leaves no mana cost, effect or recast: "+selected);}
            }finally{a.discard();b.discard();friend.discard();SpellEngine.clear();}
        }}finally{regen.setBaseValue(oldRegen);data.resetCastingState();data.getPlayerRecasts().tick(10000);data.getPlayerCooldowns().clearCooldowns();p.discard();}
    }
    static void reset(FakePlayer p){SpellEngine.clear();p.removeAllEffects();p.setHealth(20);p.invulnerableTime=0;p.setAbsorptionAmount(0);p.setPos(0,81,0);p.setYRot(0);p.setXRot(0);p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.setShiftKeyDown(false);}
    static Zombie enemy(ServerLevel level,double x,double z){var e=new Zombie(EntityType.ZOMBIE,level);e.setNoAi(true);e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);e.getAttribute(Attributes.ARMOR).setBaseValue(0);e.setHealth(1024);e.setPos(x,81,z);level.addFreshEntity(e);return e;}
    static final class CombatPlayer extends FakePlayer {
        CombatPlayer(ServerLevel level,GameProfile profile){super(level,profile);}
        @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
        @Override public void teleportTo(double x,double y,double z){setPos(x,y,z);}
    }
    private ExpansionChecks(){}
}
