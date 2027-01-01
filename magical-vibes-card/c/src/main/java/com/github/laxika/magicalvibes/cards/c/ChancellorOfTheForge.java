package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterOpeningHandUpkeepTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "NPH", collectorNumber = "81")
public class ChancellorOfTheForge extends Card {

    public ChancellorOfTheForge() {
        // You may reveal this card from your opening hand. If you do, at the beginning of
        // the first upkeep, create a 1/1 red Phyrexian Goblin creature token with haste.
        addStaticEffect(new MayEffect(
                new RegisterOpeningHandUpkeepTriggerEffect(
                        CreateTokenEffect.creature("Phyrexian Goblin", 1, 1, CardColor.RED,
                                CardSubtype.PHYREXIAN, CardSubtype.GOBLIN)
                                .withKeywords(Keyword.HASTE)),
                "Reveal this card from your opening hand?"
        ));

        // When this creature enters, create X 1/1 red Phyrexian Goblin creature tokens with haste,
        // where X is the number of creatures you control.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Phyrexian Goblin", 1, 1, CardColor.RED,
                        CardSubtype.PHYREXIAN, CardSubtype.GOBLIN)
                        .withAmount(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER))
                        .withKeywords(Keyword.HASTE));
    }
}
