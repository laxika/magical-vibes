package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WAR", collectorNumber = "76")
public class AidTheFallen extends Card {

    public AidTheFallen() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardTypePredicate(CardType.CREATURE),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target planeswalker card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardTypePredicate(CardType.PLANESWALKER),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly())),
                new ChooseOneEffect.ChooseOneOption(
                        "Return target creature card and target planeswalker card from your graveyard to your hand",
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardAnyOfPredicate(List.of(
                                        new CardTypePredicate(CardType.CREATURE),
                                        new CardTypePredicate(CardType.PLANESWALKER))),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2).atLeast(new Fixed(1))
                                        .choosing(new CardSubject.TargetGraveyardCards.Together.CoveringEach(Set.of(
                                                CardType.CREATURE, CardType.PLANESWALKER)))))
        )));
    }
}
