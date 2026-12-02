package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerLosesAllUnspentManaEffect;

@CardRegistration(set = "SHM", collectorNumber = "156")
public class Worldpurge extends Card {

    public Worldpurge() {
        // Return all permanents to their owners' hands.
        addSpellEffect(ReturnToHandEffect.allPermanentsMatching(null));
        // Each player chooses up to seven cards in their hand, then shuffles the rest into their library.
        addSpellEffect(ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 7, "cards to keep")
                .eachChooses(Subjects.eachPlayer()));
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(Subjects.except(
                Subjects.cardsInHands(Subjects.eachPlayer(), null), Subjects.cardsThisWay(StepKind.CHOOSE))));
        // Each player loses all unspent mana.
        addSpellEffect(new TargetPlayerLosesAllUnspentManaEffect(Subjects.eachPlayer()));
    }
}
