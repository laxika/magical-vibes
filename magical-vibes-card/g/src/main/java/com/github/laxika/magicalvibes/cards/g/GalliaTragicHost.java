package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "228")
public class GalliaTragicHost extends Card {

    public GalliaTragicHost() {
        // {4}{B}, Exile another creature card from your graveyard: Return this card from your
        // graveyard to the battlefield tapped with a +1/+1 counter on her.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{4}{B}",
                List.of(
                        new ExileCardsFromGraveyardCost(1, CardType.CREATURE,
                                new CardNotPredicate(new CardIsSelfPredicate())),
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())
                                .enteringTapped()
                                .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1)),
                "{4}{B}, Exile another creature card from your graveyard: Return this card from your graveyard to the battlefield tapped with a +1/+1 counter on her."
        ));
    }
}
