package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "132")
public class FateholdCharm extends Card {

    public FateholdCharm() {
        // Choose one —
        addSpellEffect(new ChooseOneEffect(List.of(
                // • Draw a card. Empower Jace 2.
                new ChooseOneEffect.ChooseOneOption("Draw a card. Empower Jace 2",
                        List.of(new DrawCardEffect(1), new EmpowerJaceEffect(2))),
                // • Return target spell or creature to its owner's hand.
                new ChooseOneEffect.ChooseOneOption("Return target spell or creature to its owner's hand",
                        ReturnToHandEffect.targetSpellOrPermanent(new PermanentIsCreaturePredicate())),
                // • Creatures you control get +1/+2 until end of turn.
                new ChooseOneEffect.ChooseOneOption("Creatures you control get +1/+2 until end of turn",
                        BoostEffect.creaturesYouControl(1, 2))
        )));
    }
}
