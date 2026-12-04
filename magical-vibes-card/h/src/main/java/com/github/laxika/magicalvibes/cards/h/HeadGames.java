package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "10E", collectorNumber = "148")
@CardRegistration(set = "ONS", collectorNumber = "155")
public class HeadGames extends Card {

    public HeadGames() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent"))
                .addSpellEffect(PutCardsIntoLibraryEffect.onTop(
                        Subjects.cardsInHands(Subjects.targetPlayer(), null)))
                .addSpellEffect(new SearchTargetLibraryEffect(new AmountThisWay(StepKind.PUT_INTO_LIBRARY), null,
                        LibrarySearchDestination.HAND, false)
                        .inLibraryOf(Subjects.targetPlayerDeclaredElsewhere()));
    }
}
