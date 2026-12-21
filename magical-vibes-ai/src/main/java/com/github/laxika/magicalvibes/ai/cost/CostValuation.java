package com.github.laxika.magicalvibes.ai.cost;

import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;

import java.util.UUID;

/**
 * The judgements an AI's {@link AiCostPlanner} leaves to the AI it plans for: how much a card in hand is worth keeping,
 * and whether a cost the caster may decline is worth paying. Every AI difficulty supplies its own; {@link #byValue}
 * is the default.
 */
public interface CostValuation {

    /**
     * How much {@code card}, a card in {@code playerId}'s hand, is worth keeping there: a cost that discards or exiles
     * hand cards gives up the lowest first.
     */
    double handCardValue(GameData gameData, UUID playerId, Card card);

    /**
     * Whether {@code playerId} pays {@code part}, a cost of their cast of {@code spell} they may decline (it takes no
     * object at the least), {@code cost} its cost record when the planner found it ({@code null} otherwise).
     */
    boolean worthPaying(GameData gameData, UUID playerId, Card spell, CostCandidates part, Object cost);

    /**
     * The default valuation: a hand card is worth {@link SpellEvaluator#estimateSpellValue}; a cost is paid when what
     * it buys grows with or needs what it takes — tapping or returning any number of permanents (its spell counts
     * them), teamwork (its bonus needs the creatures) and optional evidence (CR 701.59a) — and is declined otherwise
     * (casualty, an optional sacrifice, a reduction the mana doesn't need).
     */
    static CostValuation byValue(SpellEvaluator spellEvaluator) {
        return new CostValuation() {
            @Override
            public double handCardValue(GameData gameData, UUID playerId, Card card) {
                return spellEvaluator.estimateSpellValue(gameData, card, playerId);
            }

            @Override
            public boolean worthPaying(GameData gameData, UUID playerId, Card spell, CostCandidates part,
                                       Object cost) {
                return AiCostPlanner.scalesWithCount(cost) || cost instanceof TeamworkCost
                        || cost instanceof CollectEvidenceCost
                        || cost == null && part.minimumTotalPower() > 0;
            }
        };
    }
}
