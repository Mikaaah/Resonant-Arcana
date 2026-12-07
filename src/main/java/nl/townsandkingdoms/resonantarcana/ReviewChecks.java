package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import java.util.function.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Regressions exercise real spell releases, block changes, return selection and damage events. */
final class ReviewChecks {
    static void run(ServerLevel level,BiConsumer<Boolean,String> check){
        var caster=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("12a33ec7-4f12-4133-bbb4-b85e44dfae33"),"ReviewTest"));
        caster.setPos(0,81,0);caster.setYRot(0);caster.setXRot(0);SpellEngine.clear();
        var team=level.getScoreboard().addPlayerTeam("review_allies");team.setAllowFriendlyFire(false);level.getScoreboard().addPlayerToTeam(caster.getScoreboardName(),team);
        Zombie enemy=zombie(level,0,6),side=zombie(level,3,6),behind=zombie(level,0,-4),outside=zombie(level,9,3),ally=zombie(level,-2,6),covered=zombie(level,0,10);
        level.getScoreboard().addPlayerToTeam(ally.getScoreboardName(),team);
        for(int x=-1;x<=1;x++)for(int y=81;y<=84;y++)level.setBlockAndUpdate(new BlockPos(x,y,8),Blocks.STONE.defaultBlockState());
        try{
            check.accept(SpellEngine.cast(caster,Spell.ANGEL_SCREAM),"Angel Scream releases without a selected target");SpellEngine.tick();
            check.accept(!enemy.hasEffect(MobEffects.WEAKNESS),"travelling scream does not hit a six-block target at the muzzle");for(int t=1;t<8;t++)SpellEngine.tick();
            check.accept(enemy.getEffect(MobEffects.WEAKNESS).getAmplifier()==1&&side.hasEffect(MobEffects.WEAKNESS),"holy scream captures multiple visible frontal enemies with Weakness II");
            check.accept(List.of(behind,outside,ally,covered).stream().noneMatch(e->e.hasEffect(MobEffects.WEAKNESS)),"holy scream respects cone, walls and teammate protection");
            enemy.setPos(1,81,6);enemy.setDeltaMovement(1,.5,1);SpellEngine.tick();
            check.accept(enemy.position().equals(new Vec3(0,81,6))&&enemy.getDeltaMovement().equals(Vec3.ZERO),"holy scream restores held position and suppresses movement");
            for(int i=9;i<72;i++)SpellEngine.tick();enemy.setPos(1,81,6);SpellEngine.tick();
            check.accept(enemy.getX()==1&&SpellEngine.activeCount()==0&&enemy.getHealth()==1024,"holy scream releases at three seconds without direct damage");
            check.accept(enemy.getEffect(MobEffects.WEAKNESS).getDuration()==100,"holy scream applies five-second base weakness");
        }finally{
            for(var e:List.of(enemy,side,behind,outside,ally,covered))e.discard();level.getScoreboard().removePlayerTeam(team);SpellEngine.clear();
            for(int x=-1;x<=1;x++)for(int y=81;y<=84;y++)level.setBlockAndUpdate(new BlockPos(x,y,8),Blocks.AIR.defaultBlockState());
        }
        returnSafety(level,check);tithes(level,caster,check);numbers(level,caster,check);orbital(level,caster,check);translations(check);
    }
    private static void returnSafety(ServerLevel level,BiConsumer<Boolean,String> check){
        Vec3 origin=new Vec3(40,81,40);var target=zombie(level,40,40);level.getChunkAt(BlockPos.containing(origin));
        for(int x=36;x<=44;x++)for(int z=36;z<=44;z++)for(int y=80;y<=90;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);
        try{
            check.accept(VoidExile.safeReturn(level,target,origin,false)==null,"destroyed platform does not qualify empty air as a safe return");
            check.accept(origin.equals(VoidExile.safeReturn(level,target,origin,true)),"an originally airborne target can retain its unobstructed original position");
            BlockPos floor=new BlockPos(42,80,40);level.setBlockAndUpdate(floor,Blocks.STONE.defaultBlockState());
            Vec3 safe=VoidExile.safeReturn(level,target,origin,false);
            check.accept(safe!=null&&safe.x==42&&safe.y==81,"return search finds a supported neighboring landing");
            level.setBlockAndUpdate(floor.above(2),Blocks.LAVA.defaultBlockState());
            check.accept(VoidExile.safeReturn(level,target,origin,false)==null,"upper-body lava is rejected even when feet are in air");
            level.setBlockAndUpdate(floor.above(2),Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(floor.above(),Blocks.FIRE.defaultBlockState());
            check.accept(VoidExile.safeReturn(level,target,origin,false)==null,"return search rejects fire on the only landing");
        }finally{target.discard();for(int x=36;x<=44;x++)for(int z=36;z<=44;z++)for(int y=80;y<=90;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    }
    private static void tithes(ServerLevel level,net.minecraft.server.level.ServerPlayer caster,BiConsumer<Boolean,String> check){
        caster.setPos(0,81,0);caster.setYRot(0);caster.setXRot(0);caster.removeAllEffects();var enemy=zombie(level,0,6);var times=new ArrayList<Integer>();int[] tick={0};
        Consumer<LivingIncomingDamageEvent> listener=e->{if(e.getEntity()==enemy)times.add(tick[0]);};NeoForge.EVENT_BUS.addListener(listener);
        try{
            SpellEngine.clear();check.accept(SpellEngine.cast(caster,Spell.CRIMSON_APOTHEOSIS),"Crimson Apotheosis regression starts");
            for(tick[0]=1;tick[0]<=131;tick[0]++){if(enemy.invulnerableTime>0)enemy.invulnerableTime--;SpellEngine.tick();}
            check.accept(times.equals(List.of(20,40,60,80,100,130)),"Crimson Apotheosis delivers five tithes then the final nova under normal immunity");
            check.accept(Math.abs(1024-enemy.getHealth()-Spell.CRIMSON_APOTHEOSIS.damage*7)<.01,"five normal tithes and double finale deal the advertised sequence");
        }finally{NeoForge.EVENT_BUS.unregister(listener);enemy.discard();SpellEngine.clear();}
    }
    private static void numbers(ServerLevel level,net.minecraft.server.level.ServerPlayer caster,BiConsumer<Boolean,String> check){
        double damage=ArcanaConfig.DAMAGE.get(),healing=ArcanaConfig.HEALING.get();var enemy=zombie(level,0,6);
        try{
            ArcanaConfig.DAMAGE.set(2.0);ArcanaConfig.HEALING.set(.5);SpellEngine.clear();
            check.accept(SpellEngine.cast(caster,Spell.FROST_NEEDLE),"configured damage fixture starts");for(int i=0;i<35;i++)SpellEngine.tick();
            check.accept(Math.abs(1024-enemy.getHealth()-SpellInfo.damage(Spell.FROST_NEEDLE,1))<.01,"tooltip damage equals actual direct damage with a non-default server multiplier");
            caster.setHealth(5);SpellEngine.clear();check.accept(SpellEngine.cast(caster,Spell.SANCTUARY),"configured healing fixture starts");
            check.accept(Math.abs(caster.getHealth()-5-SpellInfo.healing(Spell.SANCTUARY,1))<.01,"tooltip healing equals actual healing with a non-default server multiplier");
        }finally{ArcanaConfig.DAMAGE.set(damage);ArcanaConfig.HEALING.set(healing);enemy.discard();SpellEngine.clear();}
    }
    private static void orbital(ServerLevel level,net.minecraft.server.level.ServerPlayer caster,BiConsumer<Boolean,String> check){
        caster.setPos(0,81,0);caster.setYRot(0);caster.setXRot(0);var enemy=zombie(level,0,6);
        try{
            OrbitalRay.lock(caster);OrbitalRay.routeScansForChecks=0;
            for(int elapsed=0;elapsed<300;elapsed++)OrbitalRay.charge(caster,elapsed/300.0,elapsed);
            check.accept(OrbitalRay.routeScansForChecks==30,"full orbital charge scans the ascent route thirty times instead of three hundred");
            Vec3 top=SpellEngine.clipLoaded(level,new Vec3(0,81.45,6),new Vec3(0,1,0),32,caster).add(0,-.4,0);
            BlockPos obstruction=BlockPos.containing(OrbitalRay.flight(OrbitalRay.focus(caster),top,.5));level.setBlockAndUpdate(obstruction,Blocks.STONE.defaultBlockState());
            SpellEngine.clear();check.accept(!SpellEngine.cast(caster,Spell.ORBITAL_RAY),"orbital release still rejects a newly obstructed ascent path immediately");level.setBlockAndUpdate(obstruction,Blocks.AIR.defaultBlockState());
        }finally{OrbitalRay.cancel(caster);enemy.discard();SpellEngine.clear();}
    }
    private static void translations(BiConsumer<Boolean,String> check){
        try(var input=Spell.class.getResourceAsStream("/assets/resonant_arcana/lang/en_us.json")){
            var lang=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(Spell s:Spell.values()){
                String key="spell.resonant_arcana."+s.bookId();
                check.accept(lang.has(key)&&lang.has(key+".description"),"translation resource covers name and description: "+s);
                if(!SpellInfo.sequence(s).isEmpty())check.accept(lang.has(key+".sequence")&&lang.get(key+".sequence").getAsString().equals(SpellInfo.sequence(s)),"sequence translation matches authoritative information: "+s);
            }
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    private static Zombie zombie(ServerLevel level,double x,double z){var e=new Zombie(EntityType.ZOMBIE,level);e.setNoAi(true);e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);e.getAttribute(Attributes.ARMOR).setBaseValue(0);e.setHealth(1024);e.setPos(x,81,z);level.addFreshEntity(e);return e;}
    private ReviewChecks(){}
}
