package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.Set;

@CardRegistration(set = "TMP", collectorNumber = "247")
public class Reap extends Card {

    public Reap() {
        // Return up to X target cards from your graveyard to your hand, where X is the number of
        // black permanents target opponent controls as you cast this spell. X is locked in during
        // casting, right after the opponent target is chosen.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        )).addSpellEffect(DeclareTargetEffect.of(TargetPredicates.player()))
                .addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD,
                        new PermanentCount(new PermanentColorInPredicate(Set.of(CardColor.BLACK)),
                                CountScope.TARGET_PLAYER))));
    }
}
