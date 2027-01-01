package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "83")
public class WanderwineFarewell extends Card {

    public WanderwineFarewell() {
        target(TargetFilters.nonlandPermanent(), 1, 2)
                .addSpellEffect(ReturnToHandEffect.target())
                .addSpellEffect(new ConditionalEffect(
                        new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.MERFOLK)),
                        CreateTokenEffect.creature("Merfolk", 1, 1, List.of(CardColor.WHITE, CardColor.BLUE),
                                CardSubtype.MERFOLK)
                                .withAmount(new AmountThisWay(StepKind.RETURN))));
    }
}
