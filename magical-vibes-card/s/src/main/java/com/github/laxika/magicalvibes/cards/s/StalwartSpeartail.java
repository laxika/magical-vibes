package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YLCI", collectorNumber = "29")
public class StalwartSpeartail extends Card {

    public StalwartSpeartail() {
        // Enrage — Whenever this creature is dealt damage, other Dinosaurs you control and Dinosaur
        // cards in your hand and library perpetually get +1/+1.
        addTrigger(Triggers.dealtDamage(), SequenceEffect.of(
                new PerpetuallyBoostTargetCreatureEffect(Subjects.narrowed(Subjects.otherPermanentsYouControl(),
                        new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR)), 1, 1),
                PerpetuallyBoostCardEffect.toCards(
                        Subjects.cardsInYourHand(new CardSubtypePredicate(CardSubtype.DINOSAUR)), 1, 1),
                PerpetuallyBoostCardEffect.toCards(
                        Subjects.cardsInYourLibrary(new CardSubtypePredicate(CardSubtype.DINOSAUR)), 1, 1)));

        // Whenever this creature attacks, Stalwart Speartail deals 1 damage to each creature and each
        // planeswalker.
        addTrigger(Triggers.attacks(), DealDamageEffect.toEachCreatureAndPlaneswalker(1));
    }
}
