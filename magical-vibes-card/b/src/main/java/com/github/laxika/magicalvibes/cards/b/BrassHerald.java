package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostCreaturesOfChosenSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "8ED", collectorNumber = "293")
@CardRegistration(set = "APC", collectorNumber = "133")
public class BrassHerald extends Card {

    public BrassHerald() {
        // As Brass Herald enters, choose a creature type.
        addStaticEffect(new ChooseSubtypeOnEnterEffect());

        // When Brass Herald enters, reveal the top four cards of your library. Put all creature cards
        // of the chosen type revealed this way into your hand and the rest on the bottom in any order.
        CardPredicate toHand = new CardHasSourceChosenSubtypePredicate();
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(toHand)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(toHand)));

        // Creatures of the chosen type get +1/+1 (all controllers, including Brass Herald itself).
        addStaticEffect(new BoostCreaturesOfChosenSubtypeEffect(1, 1, null, true));
    }
}
