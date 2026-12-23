package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PIP", collectorNumber = "192")
@CardRegistration(set = "PIP", collectorNumber = "467")
@CardRegistration(set = "PIP", collectorNumber = "720")
@CardRegistration(set = "PIP", collectorNumber = "995")
public class StolenStrategy extends Card {

    public StolenStrategy() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new ExileTopCardsToSourceEffect(1, false, false, Subjects.eachOpponent()));
        addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(
                true,
                null,
                false, false, 0, null, false, true, false, true).withManaAsThoughAnyColor().mayOnlyCast());
    }
}
