package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "115")
public class PatronOfTheAkki extends Card {

    public PatronOfTheAkki() {
        addCastingOption(AlternateHandCast.offering("{4}{R}{R}", List.of(
                SacrificePermanentCost.of(1, new PermanentHasSubtypePredicate(CardSubtype.GOBLIN), "a Goblin")
        )));
        addTrigger(Triggers.attacks(), BoostEffect.creaturesYouControl(2, 0));
    }
}
