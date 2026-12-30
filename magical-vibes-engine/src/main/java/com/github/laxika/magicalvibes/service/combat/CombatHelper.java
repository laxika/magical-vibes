package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BlockabilityRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedIfAttackingAloneEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CombatAttackCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CombatCreatureLimitEffect;
import com.github.laxika.magicalvibes.model.effect.LandwalkIgnoredForBlockingEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveAllLandwalkAbilitiesEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Utility methods shared across combat sub-services, including the {@code combat.attack} and
 * {@code combat.block} sub-packages — hence public, but not intended for use outside
 * {@code service.combat}.
 */
public final class CombatHelper {

    private CombatHelper() {}

    /**
     * Whether a defender-condition evasion ability makes {@code attacker} unblockable by the player whose battlefield is
     * {@code defenderBattlefield}: its own and granted static abilities and those of the permanents attached to it, a
     * permanent the defending player controls or a condition judged for the defending player (CR 508.5). Landwalk
     * switched off by Staff of the Ages is ignored.
     */
    public static boolean isCantBeBlockedDueToDefenderCondition(GameQueryService gameQueryService,
                                                          PredicateEvaluationService predicateEvaluationService,
                                                          GameData gameData,
                                                          Permanent attacker,
                                                          List<Permanent> defenderBattlefield) {
        boolean landwalkIgnored = isLandwalkIgnoredForBlocking(gameQueryService, gameData);
        UUID defenderId = defenderId(gameData, defenderBattlefield);
        StaticAbilitiesInForce staticAbilities = gameQueryService.staticAbilitiesInForce();
        List<BlockabilityRestrictionEffect> restrictions = new ArrayList<>(
                staticAbilities.of(gameData, attacker, BlockabilityRestrictionEffect.class));
        gameData.floatingEffectsOnPermanent(attacker.getId(), BlockabilityRestrictionEffect.class)
                .forEach(rule -> restrictions.add((BlockabilityRestrictionEffect) rule.effect()));
        return restrictions.stream().anyMatch(restriction -> unblockableByDefender(gameQueryService,
                predicateEvaluationService, gameData, attacker, restriction, landwalkIgnored, defenderBattlefield,
                defenderId))
                || staticAbilities.attachedTo(gameData, attacker, BlockabilityRestrictionEffect.class).stream()
                .anyMatch(attached -> unblockableByDefender(gameQueryService, predicateEvaluationService, gameData,
                        attached.permanent(), attached.effect(), landwalkIgnored, defenderBattlefield, defenderId));
    }

    private static boolean unblockableByDefender(GameQueryService gameQueryService,
                                                 PredicateEvaluationService predicateEvaluationService,
                                                 GameData gameData,
                                                 Permanent source,
                                                 BlockabilityRestrictionEffect restriction,
                                                 boolean landwalkIgnored,
                                                 List<Permanent> defenderBattlefield,
                                                 UUID defenderId) {
        if (restriction.unblockableWhileDefendingPlayer() != null
                && gameQueryService.defendingPlayerConditionHolds(
                gameData, source, restriction.unblockableWhileDefendingPlayer(), defenderId)) {
            return true;
        }
        return hasDefenderCondition(restriction, landwalkIgnored)
                && defenderControls(predicateEvaluationService, gameData, defenderBattlefield,
                source, restriction.unblockableIfDefenderControls());
    }

    /**
     * Whether a permanent on the board switches landwalk off for blocking purposes (Staff of the
     * Ages). Landwalk abilities (CR 702.14a) are then ignored; all other evasion still applies.
     */
    public static boolean isLandwalkIgnoredForBlocking(GameQueryService gameQueryService, GameData gameData) {
        return gameQueryService.staticAbilitiesInForce().all(gameData, LandwalkIgnoredForBlockingEffect.class).stream()
                .anyMatch(active -> active.effect().ignoresAllLandwalk());
    }

    /**
     * Whether an effect made {@code attacker} lose all landwalk abilities (Hammerheim): its card's own are gone while
     * the effect lasts, whatever it gained since; the granted ones are gone if they are older (CR 613.7), which the
     * layered pass judges.
     */
    public static boolean hasLostPrintedLandwalk(GameData gameData, Permanent attacker) {
        return gameData.hasFloatingEffectOnPermanent(attacker.getId(), RemoveAllLandwalkAbilitiesEffect.class);
    }

    private static boolean defenderControls(PredicateEvaluationService predicateEvaluationService,
                                            GameData gameData,
                                            List<Permanent> defenderBattlefield,
                                            Permanent source,
                                            PermanentPredicate predicate) {
        return defenderBattlefield != null && defenderBattlefield.stream()
                .anyMatch(p -> predicateEvaluationService.matchesPermanentPredicate(p, predicate,
                        FilterContext.of(gameData)
                                .withSourceCardId(source.getCard().getId())
                                .withSourcePermanentSnapshot(source)));
    }

    private static boolean hasDefenderCondition(BlockabilityRestrictionEffect restriction, boolean landwalkIgnored) {
        return restriction.unblockableIfDefenderControls() != null
                && !(landwalkIgnored && restriction.unblockableIfDefenderControlsIsLandwalk());
    }

    /** The player whose battlefield {@code defenderBattlefield} is, else the controller of a permanent on it. */
    private static UUID defenderId(GameData gameData, List<Permanent> defenderBattlefield) {
        if (defenderBattlefield == null) {
            return null;
        }
        for (Map.Entry<UUID, List<Permanent>> entry : gameData.playerBattlefields.entrySet()) {
            if (entry.getValue() == defenderBattlefield) {
                return entry.getKey();
            }
        }
        for (Permanent permanent : defenderBattlefield) {
            UUID controllerId = gameData.findControllerOf(permanent);
            if (controllerId != null) {
                return controllerId;
            }
        }
        return null;
    }

    public static boolean isCantBeBlockedDueToAttackingAlone(GameQueryService gameQueryService,
                                                             GameData gameData, Permanent attacker) {
        boolean hasEffect = gameQueryService.staticAbilitiesInForce().has(gameData, attacker,
                CantBeBlockedIfAttackingAloneEffect.class);
        if (!hasEffect) return false;
        UUID controllerId = gameData.findControllerOf(attacker);
        if (controllerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;
        return battlefield.stream().filter(Permanent::isAttacking).count() == 1;
    }

    /**
     * Why creatures at {@code attackerIndices} can't attack {@code attackTargets} together: more of them attack than a
     * static limit allows. Empty when every limit allows them.
     */
    public static Optional<GameText> checkMaximumAttackers(GameData gameData, List<Integer> attackerIndices,
                                                           Map<Integer, UUID> attackTargets,
                                                           GameQueryService gameQueryService) {
        for (AttackerLimit limit : attackerLimits(gameData, gameQueryService)) {
            int maximum = limit.limit().maxAttackers();
            if (attackerIndices.stream().filter(index -> limit.appliesTo(attackTargets.get(index))).count() > maximum) {
                return Optional.of(GameText.plain("No more than " + maximum + " creature" + (maximum == 1 ? "" : "s")
                        + " can attack each combat"));
            }
        }
        return Optional.empty();
    }

    /**
     * A static limit on how many creatures may attack (Silent Arbiter, Crawlspace), with the controller and permanent
     * whose attack targets it counts.
     */
    public record AttackerLimit(CombatCreatureLimitEffect limit, UUID controllerId, UUID sourceId) {

        /** Whether a creature attacking {@code attackTargetId} counts toward this limit. */
        public boolean appliesTo(UUID attackTargetId) {
            return limit.appliesToAttackTarget(controllerId, sourceId, attackTargetId);
        }
    }

    /**
     * Every limit on how many creatures may attack this combat: the battlefield's (printed or granted, as Tomik's
     * "planeswalkers you control have '...'") the emblems' and the face-up planes'.
     */
    public static List<AttackerLimit> attackerLimits(GameData gameData, GameQueryService gameQueryService) {
        return gameQueryService.staticAbilitiesInForce().all(gameData, CombatCreatureLimitEffect.class).stream()
                .map(active -> new AttackerLimit(active.effect(), active.controllerId(), active.sourceId()))
                .toList();
    }

    /** Why {@code attackerCount} creatures can't attack: attack-count restrictions of face-up cards in the attacking player's command zone. */
    public static Optional<GameText> checkCommandZoneAttackCount(GameData gameData, UUID attackingPlayerId,
                                                                 int attackerCount) {
        for (Card card : gameData.playerCommandZones.getOrDefault(attackingPlayerId, List.of())) {
            if (gameData.faceDownCommandZoneCards.contains(card.getId())) {
                continue;
            }
            for (CardEffect effect : card.getStaticEffects(Zone.COMMAND)) {
                if (effect instanceof CombatAttackCountRestrictionEffect restriction
                        && !restriction.allowsAttackCount(attackerCount)) {
                    return Optional.of(GameText.plain(restriction.restrictionViolationMessage()));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Whether a face-up card in the attacking player's command zone restricts how many creatures may attack (a
     * restriction {@link #checkCommandZoneAttackCount} enforces, which need not only cap the count: "can't attack
     * with an odd number of creatures" may need one more attacker).
     */
    public static boolean hasCommandZoneAttackCountRestriction(GameData gameData, UUID attackingPlayerId) {
        for (Card card : gameData.playerCommandZones.getOrDefault(attackingPlayerId, List.of())) {
            if (gameData.faceDownCommandZoneCards.contains(card.getId())) {
                continue;
            }
            for (CardEffect effect : card.getStaticEffects(Zone.COMMAND)) {
                if (effect instanceof CombatAttackCountRestrictionEffect) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the smallest static cap on the number of distinct blockers in the current combat.
     */
    public static int getMaximumBlockers(GameQueryService gameQueryService, GameData gameData,
                                         UUID blockerControllerId) {
        int[] maximum = {Integer.MAX_VALUE};
        gameQueryService.staticAbilitiesInForce().all(gameData, CombatCreatureLimitEffect.class)
                .forEach(active -> maximum[0] = Math.min(maximum[0], active.effect().maxBlockers()));
        synchronized (gameData.floatingEffects) {
            for (var floating : gameData.floatingEffects) {
                if (blockerControllerId != null && floating.affectedPlayerId() != null
                        && !floating.affectedPlayerId().equals(blockerControllerId)) {
                    continue;
                }
                if (floating.effect() instanceof CombatCreatureLimitEffect limit) {
                    maximum[0] = Math.min(maximum[0], limit.maxBlockers());
                }
            }
        }
        return maximum[0];
    }

}
