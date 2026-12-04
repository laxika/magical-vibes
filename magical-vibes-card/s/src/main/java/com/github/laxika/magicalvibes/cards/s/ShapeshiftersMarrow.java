package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FUT", collectorNumber = "58")
public class ShapeshiftersMarrow extends Card {

    public ShapeshiftersMarrow() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        // A card's copiable values are the same in the library and the graveyard, so the copy is made from the
        // revealed card before it moves; a noncreature card stays on top of the library.
        addTrigger(Triggers.upkeep(ActivePlayer.OPPONENT), SequenceEffect.of(
                new RevealTopCardOfLibraryEffect(Subjects.triggeringPlayer()),
                BecomeCopyOfSubjectEffect.of(Subjects.cardsThisWay(StepKind.REVEAL, creatureCard)),
                new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.cardsThisWay(StepKind.REVEAL, creatureCard))));
    }
}
