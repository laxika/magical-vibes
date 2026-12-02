package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "OPC2", collectorNumber = "2")
@CardRegistration(set = "OPCA", collectorNumber = "2")
public class InterplanarTunnel extends Card {

    public InterplanarTunnel() {
        var planeCard = new CardTypePredicate(CardType.PLANE);
        addTrigger(Triggers.encounterThis(), RevealCardsFromTopUntilEffect.ofPlanarDeck(planeCard, 5),
                ChooseCardEffect.oneOf(Subjects.revealedThisWay(planeCard), "a plane card to put on top"),
                PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(
                        Subjects.except(Subjects.revealedThisWay(), Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
