package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawUpToNCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ALL", collectorNumber = "22a")
@CardRegistration(set = "ALL", collectorNumber = "22b")
@CardRegistration(set = "ME1", collectorNumber = "31")
@CardRegistration(set = "A25", collectorNumber = "41")
@CardRegistration(set = "SOC", collectorNumber = "187")
@CardRegistration(set = "MSC", collectorNumber = "147")
@CardRegistration(set = "SLD", collectorNumber = "1545")
@CardRegistration(set = "SLD", collectorNumber = "2489")
@CardRegistration(set = "C13", collectorNumber = "28")
@CardRegistration(set = "DSC", collectorNumber = "110")
@CardRegistration(set = "LTC", collectorNumber = "184")
@CardRegistration(set = "M3C", collectorNumber = "176")
@CardRegistration(set = "OTC", collectorNumber = "89")
@CardRegistration(set = "WOC", collectorNumber = "84")
@CardRegistration(set = "C16", collectorNumber = "83")
@CardRegistration(set = "VOC", collectorNumber = "102")
@CardRegistration(set = "DRC", collectorNumber = "70")
@CardRegistration(set = "CMA", collectorNumber = "30")
public class ArcaneDenial extends Card {

    public ArcaneDenial() {
        // Counter target spell. Its controller may draw up to two cards at the beginning of the next
        // turn's upkeep.
        // You draw a card at the beginning of the next turn's upkeep.
        //
        // The countered spell's controller registration is listed before the counter so the targeted
        // spell is still on the stack when its controller is read (as in Dream Fracture). Both
        // instructions are independent of whether the spell was actually countered, so this ordering
        // is rules-equivalent and also handles uncounterable spells.
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(
                        new DrawUpToNCardsEffect(2, Subjects.triggeringPlayer()))
                .ofThatPlayer(Subjects.controllerOf(Subjects.targetSpell())));
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
