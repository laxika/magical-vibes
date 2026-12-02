package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseCardsFromTargetHandEffect;
import com.github.laxika.magicalvibes.model.effect.HandChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "AVR", collectorNumber = "90")
@CardRegistration(set = "DDM", collectorNumber = "58")
public class CorpseTraders extends Card {

    public CorpseTraders() {
        // {2}{B}, Sacrifice a creature: Target opponent reveals their hand. You choose a card from it.
        // That player discards that card. Activate only as a sorcery.
        addActivatedAbility(new ActivatedAbility(
                false, "{2}{B}",
                List.of(
                        SacrificePermanentCost.creature(),
                        new ChooseCardsFromTargetHandEffect(1, List.of(), HandChoiceDestination.DISCARD)
                ),
                "{2}{B}, Sacrifice a creature: Target opponent reveals their hand. You choose a card from it. "
                        + "That player discards that card. Activate only as a sorcery.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "Target must be an opponent"
                ),
                null, null,
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
