package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HOU", collectorNumber = "94")
@CardRegistration(set = "AKR", collectorNumber = "155")
public class GildedCerodon extends Card {

    public GildedCerodon() {
        // Whenever this creature attacks, if you control a Desert or there is a Desert card in your
        // graveyard, target creature can't block this turn. The intervening "if" is the ability's option: when
        // neither Desert condition holds, the engine never queues the trigger (so no target is chosen).
        target(TargetFilters.creature()).addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new AnyOf(List.of(
                                        new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.DESERT)),
                                        Conditions.cardsInGraveyardAtLeast(1,
                                                new CardSubtypePredicate(CardSubtype.DESERT))
                                ))),
                ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
