package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRF", collectorNumber = "93")
@CardRegistration(set = "PIO", collectorNumber = "124")
public class BloodfireEnforcers extends Card {

    public BloodfireEnforcers() {
        // This creature has first strike and trample as long as an instant card and a sorcery card are in your graveyard.
        addStaticEffect(new ConditionalEffect(
                new AllConditions(List.of(
                        Conditions.cardsInGraveyardAtLeast(1, new CardTypePredicate(CardType.INSTANT)),
                        Conditions.cardsInGraveyardAtLeast(1, new CardTypePredicate(CardType.SORCERY)))),
                new StaticBoostEffect(0, 0, Set.of(Keyword.FIRST_STRIKE, Keyword.TRAMPLE), Subjects.source())));
    }
}
