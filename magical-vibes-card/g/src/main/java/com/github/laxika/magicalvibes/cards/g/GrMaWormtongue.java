package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.condition.SacrificedCardMatches;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "734")
public class GrMaWormtongue extends Card {

    public GrMaWormtongue() {
        addStaticEffect(new PlayersCantGainLifeEffect(Subjects.eachOpponent()));

        CardEffect amassOrcs = new ConditionalEffect(
                new SacrificedCardMatches(new CardSupertypePredicate(CardSupertype.LEGENDARY), "legendary"),
                new AmassGoblinsEffect(2, CardSubtype.ORC));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        SacrificePermanentCost.anotherCreature(),
                        new LoseLifeEffect(1, Subjects.targetPlayer()),
                        amassOrcs
                ),
                "{T}, Sacrifice another creature: Target player loses 1 life. If the sacrificed creature was "
                        + "legendary, amass Orcs 2.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.ANY),
                        "Target must be a player"
                )
        ));
    }
}
