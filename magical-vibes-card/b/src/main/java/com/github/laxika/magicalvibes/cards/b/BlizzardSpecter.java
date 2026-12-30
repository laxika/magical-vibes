package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "126")
@CardRegistration(set = "IMA", collectorNumber = "194")
public class BlizzardSpecter extends Card {

    public BlizzardSpecter() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("That player returns a permanent they control to its owner's hand.",
                        ReturnToHandEffect.oneChosenBy(Subjects.triggeringPlayer(),
                                new PermanentTruePredicate(), "a permanent you control")),
                new ChooseOneEffect.ChooseOneOption("That player discards a card.",
                        new DiscardEffect(1, Subjects.triggeringPlayer()))
        ))));
    }
}
