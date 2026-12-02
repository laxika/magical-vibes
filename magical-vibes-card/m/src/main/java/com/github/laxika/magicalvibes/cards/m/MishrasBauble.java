package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.TargetLibraryAction;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "138")
@CardRegistration(set = "MB1", collectorNumber = "221")
@CardRegistration(set = "IMA", collectorNumber = "221")
@CardRegistration(set = "SLD", collectorNumber = "2041")
@CardRegistration(set = "SLD", collectorNumber = "2046")
@CardRegistration(set = "2XM", collectorNumber = "274")
@CardRegistration(set = "BRR", collectorNumber = "34")
@CardRegistration(set = "MB2", collectorNumber = "97")
public class MishrasBauble extends Card {

    public MishrasBauble() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        new LookAtTopCardsOfTargetLibraryEffect(1, TargetLibraryAction.LOOK_ONLY),
                        RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1))
                ),
                "{T}, Sacrifice this artifact: Look at the top card of target player's library. "
                        + "Draw a card at the beginning of the next turn's upkeep.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.ANY),
                        "Target must be a player"
                )
        ));
    }
}
