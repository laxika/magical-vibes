package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ReorderTopCardsOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;

@CardRegistration(set = "5ED", collectorNumber = "110")
@CardRegistration(set = "ICE", collectorNumber = "90")
@CardRegistration(set = "ME2", collectorNumber = "60")
@CardRegistration(set = "DSC", collectorNumber = "74")
@CardRegistration(set = "C18", collectorNumber = "97")
public class Portent extends Card {

    public Portent() {
        addSpellEffect(new ReorderTopCardsOfLibraryEffect(3, Subjects.targetPlayer()));
        addSpellEffect(new MayEffect(new ShuffleLibraryEffect(true), "You may have that player shuffle their library."));
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
