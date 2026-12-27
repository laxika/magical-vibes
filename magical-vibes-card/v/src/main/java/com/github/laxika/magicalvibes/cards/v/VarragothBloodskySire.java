package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.condition.DidntAttack;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "115")
@CardRegistration(set = "KHM", collectorNumber = "309")
@CardRegistration(set = "SLD", collectorNumber = "1809")
@CardRegistration(set = "FCA", collectorNumber = "37")
public class VarragothBloodskySire extends Card {

    public VarragothBloodskySire() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B}",
                List.of(new SearchLibraryEffect(null, LibrarySearchDestination.TOP_OF_LIBRARY)
                        .searchedBy(Subjects.targetPlayer())),
                "Boast — {1}{B}: Target player searches their library for a card, then shuffles and puts that card on top. Activate only if this creature attacked this turn and only once each turn.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.ANY),
                        "Target must be a player"
                ),
                null,
                1,
                null
        ).withActivationCondition(
                new NotCondition(new DidntAttack()),
                "Activate only if this creature attacked this turn."
        ).withBoast());
    }
}
