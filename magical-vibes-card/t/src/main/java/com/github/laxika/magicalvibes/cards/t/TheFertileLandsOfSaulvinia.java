package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.AddOneOfEachManaTypeProducedByLandEffect;
import com.github.laxika.magicalvibes.model.effect.ChaosEnsuesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOC", collectorNumber = "50")
public class TheFertileLandsOfSaulvinia extends Card {

    public TheFertileLandsOfSaulvinia() {
        var planeCard = new CardTypePredicate(CardType.PLANE);
        addTrigger(Triggers.playerTapsLandForMana(),
                new AddOneOfEachManaTypeProducedByLandEffect());
        addTrigger(Triggers.chaosEnsues(), RevealCardsFromTopUntilEffect.ofPlanarDeck(planeCard, 1),
                ChaosEnsuesEffect.on(Subjects.revealedThisWay(planeCard)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.revealedThisWay()));
    }
}
