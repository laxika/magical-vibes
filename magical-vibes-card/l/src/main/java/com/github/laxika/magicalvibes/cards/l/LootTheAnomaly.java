package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageAsThoughPowerPositiveEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "232")
public class LootTheAnomaly extends Card {

    public LootTheAnomaly() {
        // If Loot's power is negative, he assigns combat damage as though his power were positive.
        addStaticEffect(new AssignCombatDamageAsThoughPowerPositiveEffect());

        // Threshold — Sacrifice another creature or planeswalker: Loot gets -2/-0 until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new SacrificePermanentCost(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsPlaneswalkerPredicate())),
                                "Sacrifice another creature or planeswalker",
                                true),
                        BoostEffect.self(-2, 0)),
                "Threshold — Sacrifice another creature or planeswalker: Loot gets -2/-0 until end of turn. "
                        + "Activate only if there are seven or more cards in your graveyard."
        ).withActivationCondition(
                new GraveyardCardThreshold(7, null),
                "Activate only if there are seven or more cards in your graveyard."));
    }
}
