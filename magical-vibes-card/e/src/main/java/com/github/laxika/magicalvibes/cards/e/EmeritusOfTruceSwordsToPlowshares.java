package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

/**
 * Emeritus of Truce // Swords to Plowshares (SOS 13).
 * <p>
 * Front face: When this creature enters, target player creates an Inkling token. Then if an
 * opponent controls more creatures than you, this creature becomes prepared.
 */
@CardRegistration(set = "SOS", collectorNumber = "13")
public class EmeritusOfTruceSwordsToPlowshares extends Card {

    public EmeritusOfTruceSwordsToPlowshares() {
        setBackFaceCard(new SwordsToPlowshares());

        var createTokenForTargetPlayer = new CreateTokenEffect(1, "Inkling", 1, 1,
                        CardColor.WHITE, Set.of(CardColor.WHITE, CardColor.BLACK),
                        List.of(CardSubtype.INKLING), Set.of(Keyword.FLYING), Set.of()).forController(Subjects.targetPlayer());
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).bindEffect(createTokenForTargetPlayer);

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                createTokenForTargetPlayer,
                new ConditionalEffect(
                Conditions.anOpponentHasMore(PermanentCount.creaturesYouControl()), BecomePreparedEffect.triggerOnly()));
    }

    @Override
    public String getBackFaceClassName() {
        return "SwordsToPlowshares";
    }
}
