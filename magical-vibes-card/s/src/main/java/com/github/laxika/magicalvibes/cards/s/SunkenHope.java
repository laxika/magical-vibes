package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "10E", collectorNumber = "112")
@CardRegistration(set = "PLS", collectorNumber = "37")
@CardRegistration(set = "PC2", collectorNumber = "26")
@CardRegistration(set = "PCA", collectorNumber = "26")
public class SunkenHope extends Card {

    public SunkenHope() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY), ReturnToHandEffect.oneChosenBy(Subjects.activePlayer(),
                new PermanentIsCreaturePredicate(), "a creature you control"));
    }
}
