package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ConjureCardToGraveyardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YEOE", collectorNumber = "13")
public class VoidcalledDevotee extends Card {

    public VoidcalledDevotee() {
        addCastingOption(new AlternateHandCast("{1}{B}"));
        addTrigger(Triggers.attacks(), new ConjureCardToGraveyardEffect("YEOE", "9"));
    }
}
