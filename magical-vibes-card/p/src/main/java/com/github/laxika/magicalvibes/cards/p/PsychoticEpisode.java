package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MadnessCast;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "TSP", collectorNumber = "126")
@CardRegistration(set = "TSR", collectorNumber = "132")
public class PsychoticEpisode extends Card {

    public PsychoticEpisode() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        ))
                .addSpellEffect(RevealCardsFromHandEffect.hand(Subjects.targetPlayer()))
                .addSpellEffect(new RevealTopCardOfLibraryEffect(Subjects.targetPlayer()))
                .addSpellEffect(ChooseCardEffect.announced(Subjects.allOf(
                                Subjects.cardsInHands(Subjects.targetPlayerDeclaredElsewhere(), null),
                                Subjects.cardsThisWay(StepKind.REVEAL)), "one of them")
                        .pickingInWholeList("Choose a card to put on the bottom of its owner's library.",
                                "Choose a card to put on the bottom of its owner's library."))
                .addSpellEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(StepKind.CHOOSE)));

        addCastingOption(new MadnessCast("{1}{B}"));
    }
}
