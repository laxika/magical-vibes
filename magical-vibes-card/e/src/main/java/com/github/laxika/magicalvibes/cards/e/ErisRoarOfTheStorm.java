package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTC", collectorNumber = "5")
@CardRegistration(set = "OTC", collectorNumber = "41")
public class ErisRoarOfTheStorm extends Card {

    public ErisRoarOfTheStorm() {
        CardAnyOfPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));

        addStaticEffect(new ReduceOwnCastCostEffect(
                new Scaled(new DistinctManaValuesAmongCardsInGraveyard(
                        CountScope.CONTROLLER, false, instantOrSorcery), 2)));
        addTrigger(Triggers.youCastSpell().nthThisTurn(2),
                CreateTokenEffect.creature("Dragon Elemental", 4, 4, CardColor.RED,
                        CardSubtype.DRAGON, CardSubtype.ELEMENTAL)
                        .withKeywords(Keyword.FLYING, Keyword.PROWESS));
    }
}
