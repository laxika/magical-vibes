package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "THB", collectorNumber = "119")
@CardRegistration(set = "THB", collectorNumber = "263")
@CardRegistration(set = "MUL", collectorNumber = "18")
@CardRegistration(set = "MUL", collectorNumber = "83")
@CardRegistration(set = "MUL", collectorNumber = "148")
public class TymaretChosenFromDeath extends Card {

    public TymaretChosenFromDeath() {
        addStaticEffect(new SetPowerToughnessToAmountEffect(
                new Fixed(2), new Devotion(ManaColor.BLACK)));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B}",
                List.of(ExileCardsEffect.cards(
                                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2)),
                        new GainLifeEffect(AmountThisWay.exiledCards(new CardTypePredicate(CardType.CREATURE)))),
                "{1}{B}: Exile up to two target cards from graveyards. You gain 1 life for each creature card exiled this way.",
                List.of(),
                0,
                2
        ));
    }
}
