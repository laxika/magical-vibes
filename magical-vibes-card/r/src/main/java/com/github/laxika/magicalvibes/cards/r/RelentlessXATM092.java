package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "268")
public class RelentlessXATM092 extends Card {

    public RelentlessXATM092() {
        addStaticEffect(BlockerCountRestrictionEffect.atLeast(3));

        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{8}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                        .enteringTapped()
                        .withCounters(CounterType.FINALITY, 1)),
                "{8}: Return this card from your graveyard to the battlefield tapped with a finality counter on it."
        ));
    }
}
