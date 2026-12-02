package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "210")
@CardRegistration(set = "MM3", collectorNumber = "168")
@CardRegistration(set = "DDJ", collectorNumber = "63")
public class GolgariRotwurm extends Card {

    public GolgariRotwurm() {
        // {B}, Sacrifice a creature: Target player loses 1 life.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{B}",
                List.of(SacrificePermanentCost.creature(), new LoseLifeEffect(1, Subjects.targetPlayer())),
                "{B}, Sacrifice a creature: Target player loses 1 life.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.ANY),
                        "Target must be a player"
                )
        ));
    }
}
