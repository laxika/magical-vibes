package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChaosEnsuesEffect;
import com.github.laxika.magicalvibes.model.effect.PlaneswalkEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOC", collectorNumber = "60")
public class NornsSeedcore extends Card {

    public NornsSeedcore() {
        var planeCard = new CardTypePredicate(CardType.PLANE);
        addTrigger(Triggers.planeswalkToThis(), new ChaosEnsuesEffect());
        addTrigger(Triggers.chaosEnsues(), RevealCardsFromTopUntilEffect.ofPlanarDeck(planeCard, 1),
                PlaneswalkEffect.toWithoutDeparting(Subjects.revealedThisWay(planeCard)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(planeCard)));
    }
}
