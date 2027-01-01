package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensForEachOpponentAttackingEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "32")
@CardRegistration(set = "SOC", collectorNumber = "80")
public class FurygaleFlocking extends Card {

    public FurygaleFlocking() {
        addStaticEffect(new ReduceOwnCastCostEffect(new CardsInGraveyard(
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY))),
                CountScope.CONTROLLER)));

        addSpellEffect(new CreateTokensForEachOpponentAttackingEffect(
                CreateTokenEffect.creature("Elemental", 3, 3, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL)
                        .withAmount(2).withKeywords(Keyword.FLYING).gainingUntilEndOfTurn(Keyword.HASTE)));
    }
}
