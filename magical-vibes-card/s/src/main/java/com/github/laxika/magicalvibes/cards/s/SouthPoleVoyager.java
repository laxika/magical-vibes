package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.NthAbilityResolutionThisTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TLA", collectorNumber = "35")
public class SouthPoleVoyager extends Card {

    public SouthPoleVoyager() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.ALLY),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                SequenceEffect.of(
                                new GainLifeEffect(1),
                                new ConditionalEffect(new NthAbilityResolutionThisTurn(2),
                                        new DrawCardEffect(1))
                        ));
    }
}
