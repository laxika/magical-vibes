package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "325")
@CardRegistration(set = "ME2", collectorNumber = "211")
public class JestersMask extends Card {

    public JestersMask() {
        // This artifact enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // {1}, {T}, Sacrifice this artifact: Target opponent puts the cards from their hand on top of
        // their library. Search that player's library for that many cards. That player puts those
        // cards into their hand, then shuffles.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(new SacrificeSelfCost(),
                        PutCardsIntoLibraryEffect.onTop(Subjects.cardsInHands(Subjects.targetPlayer(), null)),
                        new SearchTargetLibraryEffect(new AmountThisWay(StepKind.PUT_INTO_LIBRARY), null,
                                LibrarySearchDestination.HAND, false)
                                .inLibraryOf(Subjects.targetPlayerDeclaredElsewhere())),
                "{1}, {T}, Sacrifice Jester's Mask: Target opponent puts the cards from their hand on top of "
                        + "their library. Search that player's library for that many cards. That player puts "
                        + "those cards into their hand, then shuffles.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent"
                )
        ));
    }
}
