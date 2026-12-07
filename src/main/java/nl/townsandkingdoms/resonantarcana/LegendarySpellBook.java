package nl.townsandkingdoms.resonantarcana;

import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Rarity;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import java.util.List;

/** Normal, inscribable Iron's books. Perks are native Curios attributes, active only when equipped. */
final class LegendarySpellBook extends SpellBook {
    enum Style {
        RUNIC(14,450), PHOENIX(12,400), DEATHCHILL(12,425),
        DEAD(12,375), MYTHIC(14,400), BLOOD(12,400), STARS(12,400), FOREST(12,375), GOLDEN(12,400);
        final int slots;
        final double mana;
        Style(int slots,double mana){this.slots=slots;this.mana=mana;}
    }
    final Style style;
    LegendarySpellBook(Style style){
        super(style.slots,new Properties().stacksTo(1).rarity(Rarity.EPIC));this.style=style;
        AttributeContainer mana=new AttributeContainer(AttributeRegistry.MAX_MANA,style.mana,Operation.ADD_VALUE);
        switch(style){
            case RUNIC -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.EVOCATION_SPELL_POWER,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.ENDER_SPELL_POWER,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE));
            case PHOENIX -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.FIRE_SPELL_POWER,.25,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.FIRE_MAGIC_RESIST,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.MANA_REGEN,.15,Operation.ADD_MULTIPLIED_BASE));
            case DEATHCHILL -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.ICE_SPELL_POWER,.25,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.ELDRITCH_SPELL_POWER,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.CAST_TIME_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE));
            case DEAD -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.ELDRITCH_SPELL_POWER,.20,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.SUMMON_DAMAGE,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.MANA_REGEN,.10,Operation.ADD_MULTIPLIED_BASE));
            case MYTHIC -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.SPELL_POWER,.10,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.CAST_TIME_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE));
            case BLOOD -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.BLOOD_SPELL_POWER,.25,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.BLOOD_MAGIC_RESIST,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.CAST_TIME_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE));
            case STARS -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.ENDER_SPELL_POWER,.20,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.LIGHTNING_SPELL_POWER,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE));
            case FOREST -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.NATURE_SPELL_POWER,.25,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.NATURE_MAGIC_RESIST,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.MANA_REGEN,.15,Operation.ADD_MULTIPLIED_BASE));
            case GOLDEN -> withSpellbookAttributes(mana,
                new AttributeContainer(AttributeRegistry.HOLY_SPELL_POWER,.25,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.HOLY_MAGIC_RESIST,.15,Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION,.10,Operation.ADD_MULTIPLIED_BASE));
        }
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flags){
        lines.add(SpellText.text("tooltip.book_slots","Legendary · %s spell slots",getMaxSpellSlots()).withStyle(ChatFormatting.GOLD));
        lines.add(SpellText.text("tooltip.inscribe","Inscribe spells at Iron's inscription table. Equip in the spellbook slot for perks.").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack,context,lines,flags);
    }
}
