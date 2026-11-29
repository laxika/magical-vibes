package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "218")
public class QueenKaylaBinKroog extends Card {

    public QueenKaylaBinKroog() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(new DiscardHandEffect(),
                        new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)),
                        ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.DISCARD),
                                artifactOrCreatureWithManaValue(1), artifactOrCreatureWithManaValue(2),
                                artifactOrCreatureWithManaValue(3)),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))),
                "{4}, {T}: Discard all the cards in your hand, then draw that many cards. You may choose an artifact or creature card with mana value 1 you discarded this way, then do the same for artifact or creature cards with mana values 2 and 3. Return those cards to the battlefield. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }

    private static ChooseCardEffect.Each artifactOrCreatureWithManaValue(int manaValue) {
        return new ChooseCardEffect.Each(
                new CardAllOfPredicate(List.of(
                        new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.ARTIFACT),
                                new CardTypePredicate(CardType.CREATURE))),
                        new CardMinManaValuePredicate(manaValue),
                        new CardMaxManaValuePredicate(manaValue))),
                "an artifact or creature card with mana value " + manaValue);
    }
}
