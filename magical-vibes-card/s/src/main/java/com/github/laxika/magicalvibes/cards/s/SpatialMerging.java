package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PlaneswalkEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPC2", collectorNumber = "7")
@CardRegistration(set = "OPCA", collectorNumber = "7")
@CardRegistration(set = "MOC", collectorNumber = "158")
public class SpatialMerging extends Card {

    public SpatialMerging() {
        var planeCard = new CardTypePredicate(CardType.PLANE);
        addTrigger(Triggers.encounterThis(), RevealCardsFromTopUntilEffect.ofPlanarDeck(planeCard, 2),
                PlaneswalkEffect.to(Subjects.revealedThisWay(planeCard)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(planeCard)));
    }
}
