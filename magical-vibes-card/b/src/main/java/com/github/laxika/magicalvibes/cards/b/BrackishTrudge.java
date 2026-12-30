package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "65")
public class BrackishTrudge extends Card {

    public BrackishTrudge() {
        addStaticEffect(new EntersTappedEffect());

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}{B}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{1}{B}: Return this card from your graveyard to your hand. Activate only if you gained life this turn."
        ).withActivationCondition(
                Conditions.gainedLifeThisTurn(),
                "Activate only if you gained life this turn."
        ));
    }
}
