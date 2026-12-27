package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "ODY", collectorNumber = "68")
public class Bamboozle extends Card {

    public Bamboozle() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        ))
                .addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.targetPlayerDeclaredElsewhere(), new Fixed(4)))
                .addSpellEffect(ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.REVEAL),
                                2, "two of those cards")
                        .pickingInSearchWindow("Choose 2 of these cards to put into that player's graveyard. "
                                + "The rest will be put on top of the library in any order."))
                .addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))
                .addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.REVEAL))
                        .arrangedBy(Subjects.you()));
    }
}
