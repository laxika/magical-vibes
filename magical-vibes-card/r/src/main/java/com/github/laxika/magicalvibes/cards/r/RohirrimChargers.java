package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ExertAsItAttacksEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LTC", collectorNumber = "496")
@CardRegistration(set = "LTC", collectorNumber = "540")
public class RohirrimChargers extends Card {

    public RohirrimChargers() {
        addStaticEffect(new ExertAsItAttacksEffect());

        var equipmentCard = new CardSubtypePredicate(CardSubtype.EQUIPMENT);
        addTrigger(Triggers.youExertCreature(), SequenceEffect.of(
                new RevealCardsFromTopUntilEffect(equipmentCard),
                new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(equipmentCard))
                        .attachedTo(Subjects.triggering()),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.restRevealedThisWay(equipmentCard))));
    }
}
