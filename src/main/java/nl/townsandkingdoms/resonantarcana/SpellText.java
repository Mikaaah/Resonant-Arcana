package nl.townsandkingdoms.resonantarcana;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Translation components retain an English fallback for commands and dedicated servers. */
final class SpellText {
    static MutableComponent text(String key,String fallback,Object... args){return Component.translatableWithFallback("resonant_arcana."+key,fallback,args);}
    static MutableComponent label(String group,String fallback){return text(group+"."+fallback.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+","_"),fallback);}
    static String number(double value){return value==(int)value?Integer.toString((int)value):String.format(Locale.ROOT,"%.2f",value).replaceAll("0+$","");}
    private SpellText(){}
}
