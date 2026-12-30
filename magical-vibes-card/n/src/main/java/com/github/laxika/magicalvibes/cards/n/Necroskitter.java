package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "EVE", collectorNumber = "38")
@CardRegistration(set = "TD2", collectorNumber = "55")
@CardRegistration(set = "MM2", collectorNumber = "88")
@CardRegistration(set = "ECC", collectorNumber = "48")
public class Necroskitter extends Card {

    public Necroskitter() {
        // Wither is auto-loaded from Scryfall. Whenever a creature an opponent controls with a
        // -1/-1 counter on it dies, you may return that card to the battlefield under your control.
        // The trigger's filter is judged against the dying permanent's counters.
        addTrigger(Triggers.creatureDies(
                        new PermanentHasCountersPredicate(CounterType.MINUS_ONE_MINUS_ONE),
                        ObjectRelation.OPPONENT_CONTROLS),
                new MayEffect(new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()),
                        "Return that card to the battlefield under your control?"));
    }
}
