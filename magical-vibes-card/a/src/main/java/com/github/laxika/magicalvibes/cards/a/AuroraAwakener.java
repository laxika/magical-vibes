package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;

@CardRegistration(set = "ECL", collectorNumber = "165")
@CardRegistration(set = "ECL", collectorNumber = "323")
public class AuroraAwakener extends Card {

    public AuroraAwakener() {
        CardIsPermanentPredicate permanentCard = new CardIsPermanentPredicate();
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new RevealCardsFromTopUntilEffect(
                        Subjects.you(), permanentCard, new ColorsAmongControlledPermanents()),
                ChooseCardEffect.upTo(Subjects.revealedThisWay(permanentCard), Integer.MAX_VALUE,
                        "permanent cards to put onto the battlefield"),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.revealedThisWay()));
    }
}
