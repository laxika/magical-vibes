package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "POR", collectorNumber = "50")
public class CruelFate extends Card {

    public CruelFate() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(LookAtTopCardsOfTargetLibraryEffect.lookingAt(5, Subjects.targetPlayerDeclaredElsewhere()))
                .addSpellEffect(ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Choose 1 of these cards to put into that player's graveyard. "
                                + "The rest will be put on top of the library in any order."))
                .addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))
                .addSpellEffect(PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.LOOK))
                        .arrangedBy(Subjects.you()));
    }
}
