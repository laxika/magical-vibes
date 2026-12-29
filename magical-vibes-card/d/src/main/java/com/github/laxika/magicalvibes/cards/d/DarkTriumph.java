package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "55")
public class DarkTriumph extends Card {

    public DarkTriumph() {
        // If you control a Swamp, you may sacrifice a creature rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast(
                List.of(SacrificePermanentCost.creature()),
                new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.SWAMP)),
                false));

        // Creatures you control get +2/+0 until end of turn.
        addSpellEffect(BoostEffect.creaturesYouControl(2, 0));
    }
}
