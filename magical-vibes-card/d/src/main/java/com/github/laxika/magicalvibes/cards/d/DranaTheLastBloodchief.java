package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "98")
@CardRegistration(set = "SLD", collectorNumber = "1684")
public class DranaTheLastBloodchief extends Card {

    public DranaTheLastBloodchief() {
        var nonlegendaryCreatureCard = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardNotPredicate(new CardSupertypePredicate(CardSupertype.LEGENDARY))));
        addTrigger(Triggers.attacks(),
                ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(nonlegendaryCreatureCard),
                                "a nonlegendary creature card for the attacking player to return to the battlefield")
                        .by(Subjects.defendingPlayer()),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .withCounters(CounterType.PLUS_ONE_PLUS_ONE, 1)
                        .enteringWith(new GrantSubtypeEffect(CardSubtype.VAMPIRE, Subjects.target())));
    }
}
