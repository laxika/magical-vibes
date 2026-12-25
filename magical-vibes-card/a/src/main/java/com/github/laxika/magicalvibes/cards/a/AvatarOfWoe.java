package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "PCY", collectorNumber = "56")
@CardRegistration(set = "TSB", collectorNumber = "37")
@CardRegistration(set = "PD3", collectorNumber = "6")
@CardRegistration(set = "MP2", collectorNumber = "38")
@CardRegistration(set = "CMD", collectorNumber = "73")
@CardRegistration(set = "CM2", collectorNumber = "57")
@CardRegistration(set = "ARC", collectorNumber = "9")
public class AvatarOfWoe extends Card {

    public AvatarOfWoe() {
        addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(new CardsInGraveyard(new CardTypePredicate(CardType.CREATURE), CountScope.ANY_PLAYER), 10), new ReduceOwnCastCostEffect(new Fixed(6))));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new DestroyTargetPermanentEffect(true)),
                "{T}: Destroy target creature. It can't be regenerated.",
                TargetFilters.creature()
        ));
    }
}
