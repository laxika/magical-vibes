package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOC", collectorNumber = "8")
@CardRegistration(set = "MOC", collectorNumber = "94")
public class RashmiAndRagavan extends Card {

    public RashmiAndRagavan() {
        // "Less than the number of artifacts you control", counted as the ability resolves, the Treasure included.
        var lessThanArtifactCount = new Sum(
                new PermanentCount(new PermanentIsArtifactPredicate(), CountScope.CONTROLLER), new Fixed(-1));
        target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"))
                .addTrigger(Triggers.youCastSpell().duringYourTurn().nthThisTurn(1),
                        ExileTopCardOfOwnLibraryEffect.of(Subjects.targetPlayer()),
                        CreateTokenEffect.ofTreasureToken(1),
                        AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast(),
                        CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.EXILE))
                                .eachWithManaValueAtMost(lessThanArtifactCount));
    }
}
