package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M13", collectorNumber = "188")
@CardRegistration(set = "M15", collectorNumber = "196")
public class RoaringPrimadox extends Card {

    public RoaringPrimadox() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsCreaturePredicate(), "a creature you control"));
    }
}
