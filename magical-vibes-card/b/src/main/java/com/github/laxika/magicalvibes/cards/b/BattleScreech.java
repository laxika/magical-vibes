package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "JUD", collectorNumber = "3")
@CardRegistration(set = "VMA", collectorNumber = "15")
@CardRegistration(set = "MH1", collectorNumber = "4")
@CardRegistration(set = "DMR", collectorNumber = "2")
@CardRegistration(set = "CMM", collectorNumber = "17")
@CardRegistration(set = "MOC", collectorNumber = "174")
@CardRegistration(set = "ONC", collectorNumber = "59")
public class BattleScreech extends Card {

    public BattleScreech() {
        addSpellEffect(CreateTokenEffect.creature("Bird", 1, 1, CardColor.WHITE, CardSubtype.BIRD).withAmount(2)
                .withKeywords(Keyword.FLYING));
        addCastingOption(new FlashbackCast(List.of(
                new TapMultiplePermanentsCost(3, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentColorInPredicate(Set.of(CardColor.WHITE))
                ))).withDescription("white creatures")
        )));
    }
}
