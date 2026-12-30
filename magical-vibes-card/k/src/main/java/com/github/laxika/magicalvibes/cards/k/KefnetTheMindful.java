package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "AKH", collectorNumber = "59")
@CardRegistration(set = "AKR", collectorNumber = "66")
@CardRegistration(set = "MP2", collectorNumber = "15")
@CardRegistration(set = "DSC", collectorNumber = "118")
public class KefnetTheMindful extends Card {

    public KefnetTheMindful() {
        // Flying, indestructible — auto-loaded from Scryfall.

        // Kefnet the Mindful can't attack or block unless you have seven or more cards in hand.
        addStaticEffect(CantAttackOrBlockUnlessEffect.attackOrBlock(
                Conditions.cardsInHandAtLeast(7)));

        // {3}{U}: Draw a card, then you may return a land you control to its owner's hand.
        // The land is chosen at resolution, after the draw, and is optional (MayEffect).
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{U}",
                List.of(
                        new DrawCardEffect(1),
                        new MayEffect(
                                ReturnToHandEffect.oneChosenBy(Subjects.you(),
                                        new PermanentIsLandPredicate(), "a land you control"),
                                "You may return a land you control to its owner's hand."
                        )
                ),
                "{3}{U}: Draw a card, then you may return a land you control to its owner's hand."
        ));
    }
}
