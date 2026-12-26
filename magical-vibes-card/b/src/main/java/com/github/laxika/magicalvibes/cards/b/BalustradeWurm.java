package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DSK", collectorNumber = "168")
public class BalustradeWurm extends Card {

    public BalustradeWurm() {
        addStaticEffect(new CantBeCounteredEffect());

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{G}{G}",
                List.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).withCounters(CounterType.FINALITY, 1)
                ),
                "{2}{G}{G}: Return this card from your graveyard to the battlefield with a finality counter on it. "
                        + "Activate only if there are four or more card types among cards in your graveyard and only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withActivationCondition(
                Conditions.delirium(),
                "Activate only if there are four or more card types among cards in your graveyard."
        ));
    }
}
