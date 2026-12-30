package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "94")
public class FleshlessGladiator extends Card {

    public FleshlessGladiator() {
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(SequenceEffect.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped(),
                        new LoseLifeEffect(1)
                )),
                "Corrupted — {2}{B}: Return this card from your graveyard to the battlefield tapped. You lose 1 life. Activate only if an opponent has three or more poison counters."
        ).withActivationCondition(
                Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)),
                "Activate only if an opponent has three or more poison counters."
        ));
    }
}
