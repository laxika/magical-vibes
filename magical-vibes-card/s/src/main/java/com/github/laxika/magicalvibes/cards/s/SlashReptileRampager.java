package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TMT", collectorNumber = "108")
@CardRegistration(set = "TMT", collectorNumber = "208")
public class SlashReptileRampager extends Card {

    public SlashReptileRampager() {
        addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL),
                DealDamageEffect.to(Subjects.eachOpponent(), 2));
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Mutant", 2, 2, CardColor.RED, CardSubtype.MUTANT));
    }
}
