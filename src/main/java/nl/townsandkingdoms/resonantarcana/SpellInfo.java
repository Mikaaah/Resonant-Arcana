package nl.townsandkingdoms.resonantarcana;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Public information uses the same values as the native spell definitions. */
final class SpellInfo {
    private SpellInfo(){}
    static String school(Spell.Theme t){return switch(t){
        case MAGIC->"Evocation";case BLOOD->"Blood";case FIRE->"Fire";case DARK,GRAVITY->"Ender";
        case THUNDER->"Lightning";case SOUL->"Eldritch";case POISON->"Nature";case HOLY->"Holy";case ICE->"Ice";
    };}
    static float damage(Spell s,float power){return (float)(s.damage*power*ArcanaConfig.DAMAGE.get());}
    static float healing(Spell s,float power){return (float)(s.healing()*power*ArcanaConfig.HEALING.get());}
    static List<MutableComponent> overview(Spell s,float power,double castSeconds){
        var out=new ArrayList<MutableComponent>();
        out.add(SpellText.text("tooltip.identity","%s • %s • %s",SpellText.label("school",school(s.theme)),SpellText.label("category",s.category().title),SpellText.label("tier",SpellIndex.tier(s))).withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
        out.add(s.descriptionText().withStyle(net.minecraft.ChatFormatting.GRAY));
        if(s==Spell.RHO_AIAS)out.add(SpellText.text("tooltip.rho_aias_sustain","Complete frontal negation • %s mana/second • Movement cancels",format(RhoAias.MANA_PER_SECOND)).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        if(s.damage>0)out.add(SpellText.text("tooltip.damage","Damage / hit: %s",format(damage(s,power))).withStyle(net.minecraft.ChatFormatting.GOLD));
        String sequence=sequence(s);if(!sequence.isEmpty())out.add(net.minecraft.network.chat.Component.translatableWithFallback("spell.resonant_arcana."+s.bookId()+".sequence",sequence).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        if(s.healing()>0)out.add(SpellText.text("tooltip.healing","Healing / pulse: %s health",format(healing(s,power))).withStyle(net.minecraft.ChatFormatting.GREEN));
        if(s==Spell.RHO_AIAS)out.add(SpellText.text("tooltip.rho_aias_allies","Ally protection: within %s blocks, behind the barrier",format(s.range)).withStyle(net.minecraft.ChatFormatting.GRAY));
        else if(s.range>0)out.add(SpellText.text("tooltip.range","Range: %s blocks",format(s.range)).withStyle(net.minecraft.ChatFormatting.GRAY));
        String extent=switch(s.kind){
            case TARGET,CONFUSE,STUN,CAPTURE,CHOKE,SUSPEND,LAUNCH,PUSH,PULL,SIPHON,TETHER,EXECUTE,EXILE,HOLY_SCREAM -> "";
            case PETAL_WARD -> "barrier";
            case CANNON -> "blast";
            case CHANNEL,LANCE,RAIL,DEVASTATOR,BLADE_THRUST -> "beam";
            default -> "area";
        };
        if(s==Spell.TREMORZILLA_BREATH||s==Spell.MAGNETAR_ANNIHILATION)extent="beam";
        if(CavesCompat.optional(s))out.add(SpellText.text("tooltip.caves","Alex’s Caves • %s",SpellText.label("cave",s.definition.area().replace('_',' '))).withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
        if(s.radius>0&&!extent.isEmpty())out.add(SpellText.text("tooltip.radius_"+extent,switch(extent){case "blast"->"Blast radius: %s blocks";case "beam"->"Beam half-width: %s blocks";case "barrier"->"Barrier radius: %s blocks";default->"Area radius: %s blocks";},format(s.radius)).withStyle(net.minecraft.ChatFormatting.GRAY));
        if(s==Spell.TECTONIC_STAMPEDE)out.add(SpellText.text("tooltip.buff_duration","Buff duration: %ss",format(20*Math.clamp(power,1,2))).withStyle(net.minecraft.ChatFormatting.GRAY));
        if(s.duration()>0&&s!=Spell.TECTONIC_STAMPEDE&&s!=Spell.WARSCREAM&&s!=Spell.EXPLOSION&&s!=Spell.I_AM_ATOMIC)out.add(SpellText.text("tooltip.duration","Base duration: %ss",format(s.duration()/20.0)).withStyle(net.minecraft.ChatFormatting.GRAY));
        if(castSeconds>0)out.add(SpellText.text(RecordedSpells.handles(s)||s==Spell.ORBITAL_RAY?"tooltip.cast_fixed":"tooltip.cast",RecordedSpells.handles(s)||s==Spell.ORBITAL_RAY?"Cast time: %ss (fixed)":"Cast time: %ss",format(castSeconds)).withStyle(net.minecraft.ChatFormatting.GRAY));
        out.addAll(martial(s,power));return out;
    }
    static String sequence(Spell s){if(GodSpells.handles(s))return switch(s){
        case THUNDER_OF_THE_HEAVENS -> "200 local lightning strikes; each has a 3-block radius.";
        case SOLAR_SUPERNOVA,TREMORZILLA_CATACLYSM -> "One damage hit per enemy per cast.";
        case ARCANE_CREATION -> "Six sector impacts; final area hit ×2.";
        case CONFECTION_APOCALYPSE -> "Six native gumball impacts; final candy burst ×3.";
        case DRAGON_PRIMORDIAL_INFERNO -> "Native dragon wings grant flight; one aimed cone and impact hit ×8 per enemy.";
        case EVENTIDE_HORIZON -> "Four crossing cuts; final area hit ×2.";
        case ABSOLUTE_GLACIATION -> "Advancing front, four pulses; final shatter ×2.";
        case VERDANT_AWAKENING -> "Six pulses; final seedburst ×3.";
        case FORSAKEN_ECLIPSE -> "Sun and moon collide: one hit ×6, six seconds of Blindness and eight seconds of Darkness.";
        case YETI_WORLD_HEART -> "Four native Yeti slams: three hits ×1.33, final hit ×2; freezing and Slowness IV.";
        case WARDENS_JUDGEMENT -> "Descending sonic impact ×1.5; eight seconds of Deafened: muffled hearing, −25% movement and −30% attack speed.";
        case HELVAR_FINAL_EDICT -> "Three fracture waves; final sword hit ×3.";
        case KRAKEN_WORLD_DROWN -> "Eight simultaneous inward tentacles; four drowning slams ×2 with a central undertow.";
        case SANDWORM_WORLD_DEVOURER -> "Invincible native sandworm; four expanding sand shockwaves: three hits ×1.5, final hit ×2.";
        case ABYSSAL_WORLD_TIDE -> "Six tidal collapses.";
        case PLANETARY_POLARITY -> "Magnetic pull, then one falling-moon impact ×8.";
        default -> "Five normal pulses; final area hit ×2.";
    };return switch(s){
        case RHO_AIAS -> "Giant flower → three forward shield discs. Instant activation; no cooldown or damage capacity.";
        case ANGEL_SCREAM -> "Travelling 120-degree shockwave; three-second hold and five-second Weakness II on arrival at level I.";
        case HELVARS_SWORDFALL -> "Blade ×1 within 3.5 blocks; outer wave ×0.4. One hit each.";
        case TECTONIC_STAMPEDE -> "Twenty-second ally blessing; no damage.";
        case HULLBREAKER_SURGE -> "1.2-second warning; one breach hit per enemy.";
        case LUX_EXTINCTION -> "Four dodgeable vent rounds; final core impact ×2.";
        case ABYSSAL_DELUGE,CANDY_CATASTROPHE -> "Four pulses; final area hit ×2.";
        case FORLORN_RECKONING -> "Three pulses; final area hit ×2.";
        case NUCLEAR_STRIKE -> "Two-second warning; one blast per enemy.";
        case TREMORZILLA_BREATH,MAGNETAR_ANNIHILATION -> "Follows your aim; one damage hit per enemy.";
        case GUMBALL_VOLLEY -> "Three projectiles; each can bounce once.";
        case DESOLATE_DAGGER -> "Pierces up to three enemies; one hit each.";
        case ASTRAL_APOCALYPSE -> "Nine local star impacts; final area hit ×2.";
        case WORLD_PYRE -> "Five local meteor impacts; final area hit ×2.5.";
        case HEAVENS_THUNDER -> "Six local lightning impacts; final area hit ×2.";
        case RIFT_COLLISION -> "Two crossing cuts; final area hit ×3.";
        case ETERNAL_WINTER -> "Eight pulses; final area hit ×3.";
        case CRIMSON_ECLIPSE,VOID_CORONATION,WORLDROOT_CATASTROPHE,FINAL_JUDGEMENT -> "Three pulses; final area hit ×2.";
        case SOUL_REQUIEM -> "Three expanding rings; final area hit ×2.";
        case KRAKENS_WRATH -> "One outer hit and one central hit ×3 per enemy.";
        case FUNERAL_BELL -> "Two normal tolls; final toll ×3.";
        case ORBITAL_RAY,I_AM_ATOMIC,EXPLOSION,DOOM,DOOM_BEAM,ARCANE_DEVASTATOR -> "One damage hit per enemy per cast.";
        default -> s.pulses()>1?(s.kind==Spell.Kind.FAN?"Projectiles: ":"Damage pulses: ")+s.pulses():"";
    };}
    static List<MutableComponent> details(Spell s,int level){
        var out=new ArrayList<MutableComponent>();
        out.add(SpellText.text("tooltip.rank","Rank %s • Mana: %s • Cooldown: %ss",WandItem.roman(level),s.manaAtLevel(level),format(s.cooldown*ArcanaConfig.COOLDOWNS.get()/20.0)).withStyle(net.minecraft.ChatFormatting.AQUA));
        out.addAll(overview(s,s.power(level),s.castTicks()/20.0));return out;
    }
    static List<MutableComponent> martial(Spell s,float power){
        var out=new ArrayList<MutableComponent>();int rank=Math.clamp(Math.round((power-1)*4),0,4);
        if(s.kind==Spell.Kind.BLADE_ARC||s.kind==Spell.Kind.BLADE_THRUST||s==Spell.RIFT_DRAW||s==Spell.CRIMSON_REVERSAL||s==Spell.SPELLBREAKER)out.add(SpellText.text("tooltip.melee","Plus %s%% of melee attack damage at release",format(50*power*ArcanaConfig.DAMAGE.get())));
        if(s==Spell.WARSCREAM)out.add(SpellText.text("tooltip.warcry","Resistance I • Taunt and defense: %ss • Three damage pulses",3+rank));
        if(s==Spell.BULWARK_CHANT)out.add(SpellText.text("tooltip.shield","Temporary health: %s",format(4*Math.clamp(power,1,2))));
        if(s==Spell.ARCANE_EDGE)out.add(SpellText.text("tooltip.edge","Melee damage: +%s • Attack speed: +%s%%",format(2+rank*.5),format(10+rank*2.5)));
        if(s==Spell.BATTLE_TEMPO)out.add(SpellText.text("tooltip.tempo","Attack and movement speed: +%s%%",format(10+rank*2.5)));
        if(s==Spell.BLOOD_REND)out.add(SpellText.text("tooltip.heal_cap","Healing cap per cast: %s health",format(3*power*ArcanaConfig.HEALING.get())));
        if(s.kind==Spell.Kind.MARTIAL_BUFF)out.add(SpellText.text("tooltip.buff_duration","Buff duration: %ss",format(s.duration()/20f*Math.clamp(power,1,2))));
        if(s==Spell.GLACIAL_COUNTER)out.add(SpellText.text("tooltip.counter","Perfect counter: %s damage • Guard 0.9s • Perfect window 0.3s",format(damage(s,power)*1.75)));
        if(s==Spell.LAST_STAND)out.add(SpellText.text("tooltip.banner","Temporary health once per ally: %s • Resistance I",format(4*Math.clamp(power,1,2))));
        if(s==Spell.PHANTOM_FORMATION)out.add(SpellText.text("tooltip.swords","Swords: %s • One per successful player melee hit",4+rank));
        if(s==Spell.THUNDERBRAND)out.add(SpellText.text("tooltip.brand","Every third successful player melee hit • Up to 3 targets"));
        if(s==Spell.FUNERAL_BELL||s==Spell.KRAKENS_WRATH)out.add(SpellText.text("tooltip.final_damage","Final hit: %s damage",format(damage(s,power)*3)));
        if(s==Spell.CRIMSON_REVERSAL)out.add(SpellText.text("tooltip.recast","Free native recast: 3s • Cooldown after return or expiry"));
        out.forEach(line->line.withStyle(net.minecraft.ChatFormatting.GRAY));return out;
    }
    private static String format(double n){return SpellText.number(n);}
}
