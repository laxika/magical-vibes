package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "VMA", collectorNumber = "138")
@CardRegistration(set = "NCC", collectorNumber = "258")
@CardRegistration(set = "SCD", collectorNumber = "102")
public class ReignOfThePit extends Card {

    public ReignOfThePit() {
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()));
        // The total of the last-known powers, negative ones included (its ruling); a negative total sets the
        // token's power and toughness as it is (CR 107.1b).
        DynamicAmount totalPower = AmountThisWay.sacrificedPower().keepingNegative();
        addSpellEffect(CreateTokenEffect.creature("Demon", totalPower, CardColor.BLACK, CardSubtype.DEMON)
                .withKeywords(Keyword.FLYING));
    }
}
