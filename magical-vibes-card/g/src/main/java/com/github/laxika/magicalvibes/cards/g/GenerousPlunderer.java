package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenThenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BIG", collectorNumber = "11")
public class GenerousPlunderer extends Card {

    public GenerousPlunderer() {
        CreateTokenEffect opponentsTreasure = CreateTokenEffect.ofTreasureToken(1).withTapped(true)
                .forController(Subjects.targetPlayer());
        target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent")).bindEffect(opponentsTreasure);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(
                new CreateTokenThenEffect(CreateTokenEffect.ofTreasureToken(1), opponentsTreasure),
                "Create a Treasure token?"));
        addTrigger(Triggers.attacks(), DealDamageEffect.to(Subjects.defendingPlayer(),
                new PermanentCount(new PermanentIsArtifactPredicate(), CountScope.DEFENDING_PLAYER)));
    }
}
