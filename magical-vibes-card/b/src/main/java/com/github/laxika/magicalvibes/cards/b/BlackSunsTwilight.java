package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "84")
public class BlackSunsTwilight extends Card {

    public BlackSunsTwilight() {
        target(TargetFilters.creature(), 0, 1)
                .addSpellEffect(BoostEffect.target(
                        new Scaled(new XValue(), -1), new Scaled(new XValue(), -1)));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(5),
                PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                        new Fixed(1),
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardMaxManaValueXPredicate())),
                        "a creature card with mana value X or less",
                        PutCardsOntoBattlefieldEffect::enteringTapped)));
    }
}
