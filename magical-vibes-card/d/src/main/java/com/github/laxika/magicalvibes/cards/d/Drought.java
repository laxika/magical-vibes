package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AdditionalSacrificePerManaSymbolEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ICE", collectorNumber = "21")
public class Drought extends Card {

    public Drought() {
        // At the beginning of your upkeep, sacrifice this enchantment unless you pay {W}{W}.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                UnlessPaysEffect.unlessYouPay("{W}{W}", new SacrificeSelfEffect()));

        // Spells / activated abilities cost an additional "Sacrifice a Swamp" for each black
        // mana symbol in their mana / activation costs.
        addStaticEffect(new AdditionalSacrificePerManaSymbolEffect(
                ManaColor.BLACK,
                new PermanentHasSubtypePredicate(CardSubtype.SWAMP),
                "a Swamp",
                "Swamps",
                true,
                true));
    }
}
