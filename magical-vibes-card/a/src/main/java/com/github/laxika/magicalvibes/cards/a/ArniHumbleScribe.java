package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "211")
public class ArniHumbleScribe extends Card {

    public ArniHumbleScribe() {
        // Whenever another nontoken creature you control enters, untap Arni.
        addTrigger(Triggers.enters(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL),
                new UntapPermanentsEffect(Subjects.source()));

        // {T}: Draw a card, then discard a card.
        addActivatedAbility(new ActivatedAbility(true, null,
                List.of(new DrawCardEffect(), new DiscardEffect(1, Subjects.you())),
                "{T}: Draw a card, then discard a card."));
    }
}
