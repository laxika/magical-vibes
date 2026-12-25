package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CardsInExile;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasAdventurePredicate;

import java.util.Set;

@CardRegistration(set = "WOE", collectorNumber = "175")
public class HowlingGalefang extends Card {

    public HowlingGalefang() {
        addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(new CardsInExile(new CardHasAdventurePredicate(), CountScope.CONTROLLER), 1),
                new StaticBoostEffect(0, 0, Set.of(Keyword.HASTE), Subjects.source())
        ));
    }
}
