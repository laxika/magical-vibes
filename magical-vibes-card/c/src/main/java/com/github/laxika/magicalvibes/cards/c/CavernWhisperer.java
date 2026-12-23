package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "IKO", collectorNumber = "79")
public class CavernWhisperer extends Card {

    public CavernWhisperer() {
        addCastingOption(AlternateHandCast.mutate("{3}{B}"));
        addTrigger(Triggers.mutates(),
                new DiscardEffect(1, Subjects.eachOpponent()));
    }
}
