package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardOwnedByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "71")
@CardRegistration(set = "WHO", collectorNumber = "374")
@CardRegistration(set = "WHO", collectorNumber = "676")
@CardRegistration(set = "WHO", collectorNumber = "965")
public class TimeReaper extends Card {

    public TimeReaper() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                PutCardsIntoLibraryEffect.onBottom(
                        Subjects.targetExiledCard(new CardOwnedByTriggeringPlayerPredicate())),
                new ConditionalEffect(new HappenedThisWay(StepKind.PUT_INTO_LIBRARY), new GainLifeEffect(3)));
    }
}
