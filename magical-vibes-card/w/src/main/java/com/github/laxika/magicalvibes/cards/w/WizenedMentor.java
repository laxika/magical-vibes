package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DRC", collectorNumber = "8")
@CardRegistration(set = "DRC", collectorNumber = "24")
public class WizenedMentor extends Card {

    public WizenedMentor() {
        addTrigger(Triggers.opponentActivatesNonManaAbility().withSource(new PermanentTruePredicate()),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                CreateTokenEffect.creature("Zombie", 1, 1, CardColor.WHITE, CardSubtype.ZOMBIE));
    }
}
