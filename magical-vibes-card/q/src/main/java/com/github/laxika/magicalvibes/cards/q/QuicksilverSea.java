package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPC2", collectorNumber = "32")
@CardRegistration(set = "OPCA", collectorNumber = "65")
public class QuicksilverSea extends Card {

    public QuicksilverSea() {
        // When you planeswalk to Quicksilver Sea and at the beginning of your upkeep, scry 4.
        addTrigger(Triggers.planeswalkToThis(), new ScryEffect(4));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new ScryEffect(4));

        addTrigger(Triggers.chaosEnsues(),
                new RevealTopCardOfLibraryEffect(Subjects.you()),
                CastCardEffect.play(Subjects.revealedThisWay()).withoutPayingItsManaCost());
    }
}
