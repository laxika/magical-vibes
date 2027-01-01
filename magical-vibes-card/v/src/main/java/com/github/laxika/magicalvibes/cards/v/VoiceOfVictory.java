package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastOrActivateDuringYourTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreatedPermanentsAtEndStepEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TDM", collectorNumber = "33")
public class VoiceOfVictory extends Card {

    public VoiceOfVictory() {
        addTrigger(Triggers.attacks(),
                CreateTokenEffect.creature("Warrior", 1, 1, CardColor.RED, CardSubtype.WARRIOR).withAmount(2)
                        .tappedAndAttacking(),
                new SacrificeCreatedPermanentsAtEndStepEffect());
        addStaticEffect(new OpponentsCantCastOrActivateDuringYourTurnEffect(false));
    }
}
