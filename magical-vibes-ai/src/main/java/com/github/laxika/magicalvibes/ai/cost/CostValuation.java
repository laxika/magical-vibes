package com.github.laxika.magicalvibes.ai.cost;

import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;

import java.util.List;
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
     * them), teamwork (its bonus needs the creatures), a behold, which gives nothing up (CR 701.4a), optional
     * evidence (CR 701.59a) and casualty when a creature it may sacrifice is worth clearly less than the copy it buys
     * ({@link #copyWorthACreature}) — and is declined otherwise (an optional sacrifice, a reduction the mana doesn't
     * need).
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
                        || cost instanceof BeholdCost
                        || cost instanceof CollectEvidenceCost
                        || cost == null && part.minimumTotalPower() > 0
                        || cost instanceof CasualtyCost
                        && copyWorthACreature(spellEvaluator, gameData, playerId, spell, part);
            }
        };
    }

    /**
     * Whether casualty's copy of {@code spell} (CR 702.153a) is worth a creature {@code part} offers: one whose own
     * spell value, a token's counted at half, is at most three quarters of the spell's.
     */
    private static boolean copyWorthACreature(SpellEvaluator spellEvaluator, GameData gameData, UUID playerId,
                                              Card spell, CostCandidates part) {
        double copy = spellEvaluator.estimateSpellValue(gameData, spell, playerId);
        return gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> part.permanents().contains(permanent.getId()))
                .mapToDouble(permanent -> spellEvaluator.estimateSpellValue(gameData, permanent.getCard(), playerId)
                        * (permanent.getCard().isToken() ? 0.5 : 1))
                .anyMatch(value -> value <= copy * 0.75);
    }
}
