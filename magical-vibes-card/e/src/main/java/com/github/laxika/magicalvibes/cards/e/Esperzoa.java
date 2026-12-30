package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CON", collectorNumber = "25")
@CardRegistration(set = "DDF", collectorNumber = "47")
@CardRegistration(set = "MMA", collectorNumber = "43")
@CardRegistration(set = "2XM", collectorNumber = "49")
public class Esperzoa extends Card {

    public Esperzoa() {
        // At the beginning of your upkeep, return an artifact you control to its owner's hand.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsArtifactPredicate(), "an artifact you control"));
    }
}
