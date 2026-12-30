package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "USG", collectorNumber = "312")
@CardRegistration(set = "DMR", collectorNumber = "237")
public class Umbilicus extends Card {

    public Umbilicus() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                UnlessPaysEffect.unlessPaysLife(Subjects.activePlayer(), 2,
                        ReturnToHandEffect.oneChosenBy(Subjects.activePlayer(),
                                new PermanentTruePredicate(), "a permanent you control")));
    }
}
