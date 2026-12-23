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
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.LandwalkIgnoredForBlockingEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectConditionResolver;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
     * permanent the defending player controls or a condition judged for the defending player (CR 508.5), and the
     * until-end-of-turn landwalk grants. Landwalk switched off by Staff of the Ages is ignored.
     */
    public static boolean isCantBeBlockedDueToDefenderCondition(GameQueryService gameQueryService,
                                                          PredicateEvaluationService predicateEvaluationService,
                                                          GameData gameData,
                                                          Permanent attacker,
                                                          List<Permanent> defenderBattlefield) {
        boolean landwalkIgnored = isLandwalkIgnoredForBlocking(gameData)
                || isLandwalkIgnoredForBlocking(gameData, attacker.getId());
        UUID defenderId = defenderId(gameData, defenderBattlefield);
        List<CardEffect> declaredStaticEffects = new java.util.ArrayList<>(gameQueryService.asTextChanged(
                gameData, attacker, attacker.getCard().getStaticEffects()));
        declaredStaticEffects.addAll(gameData.staticAbilitiesGrantedByEffects(attacker.getId()));
        declaredStaticEffects.addAll(gameQueryService.computeStaticBonus(gameData, attacker).grantedEffects());
        for (CardEffect effect : declaredStaticEffects) {
            if (effect instanceof BlockabilityRestrictionEffect restriction
                    && unblockableByDefender(gameQueryService, predicateEvaluationService, gameData, attacker,
                    restriction, landwalkIgnored, defenderBattlefield, defenderId)) {
                return true;
            }
        }
        final boolean[] result = {false};
        gameData.forEachPermanent((playerId, source) -> {
            if (result[0] || !source.isAttached() || !attacker.getId().equals(source.getAttachedTo())
                    || gameData.ignoresEffectOf(source.getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class, gameQueryService.findPermanentController(gameData, attacker.getId()))) {
                return;
            }
            for (CardEffect effect : gameQueryService.asTextChanged(
                    gameData, source, source.getCard().getStaticEffects())) {
                if (effect instanceof BlockabilityRestrictionEffect restriction
                        && unblockableByDefender(gameQueryService, predicateEvaluationService, gameData, source,
                        restriction, landwalkIgnored, defenderBattlefield, defenderId)) {
                    result[0] = true;
                    return;
                }
            }
        });
        if (result[0]) {
            return true;
        }
        if (landwalkIgnored) {
            return false;
        }
        for (PermanentPredicate predicate : gameData.unblockableIfDefenderControls(attacker.getId())) {
            if (defenderControls(predicateEvaluationService, gameData, defenderBattlefield, attacker, predicate)) {
                return true;
            }
        }
        return false;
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
    public static boolean isLandwalkIgnoredForBlocking(GameData gameData) {
        boolean[] found = {false};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (!found[0] && permanent.getCard().getStaticEffects().stream()
                    .anyMatch(effect -> effect instanceof LandwalkIgnoredForBlockingEffect landwalkEffect
                            && landwalkEffect.ignoresAllLandwalk())) {
                found[0] = true;
            }
        });
        return found[0];
    }

    public static boolean isLandwalkIgnoredForBlocking(GameData gameData, UUID permanentId) {
        synchronized (gameData.floatingEffects) {
            return gameData.floatingEffects.stream()
                    .anyMatch(floatingEffect -> permanentId.equals(floatingEffect.affectedPermanentId())
                            && floatingEffect.effect() instanceof LandwalkIgnoredForBlockingEffect landwalkEffect
                            && landwalkEffect.ignoresAllLandwalk());
        }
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
        boolean hasEffect = gameQueryService.getActiveStaticEffects(gameData, attacker).stream()
                .anyMatch(CantBeBlockedIfAttackingAloneEffect.class::isInstance);
        if (!hasEffect) return false;
        UUID controllerId = gameData.findControllerOf(attacker);
        if (controllerId == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;
        return battlefield.stream().filter(Permanent::isAttacking).count() == 1;
    }

    /**
     * Validates every static restriction on the number of attackers in the current combat.
     */
    public static void validateMaximumAttackers(GameData gameData, List<Integer> attackerIndices,
                                                Map<Integer, UUID> attackTargets,
                                                GameQueryService gameQueryService) {
        for (AttackerLimit limit : attackerLimits(gameData, gameQueryService)) {
            validateMaximumAttackers(limit.limit(), limit.controllerId(), limit.sourceId(),
                    attackerIndices, attackTargets);
        }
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
     * "planeswalkers you control have '...'") and the face-up planes'.
     */
    public static List<AttackerLimit> attackerLimits(GameData gameData, GameQueryService gameQueryService) {
        List<AttackerLimit> limits = new ArrayList<>();
        for (GameQueryService.ActiveStaticEffect<CombatCreatureLimitEffect> active
                : gameQueryService.activeStaticEffects(gameData, CombatCreatureLimitEffect.class)) {
            limits.add(new AttackerLimit(active.effect(), active.controllerId(), active.source().getId()));
        }
        for (GameQueryService.ActiveStaticEffect<CombatCreatureLimitEffect> granted
                : gameQueryService.grantedStaticEffects(gameData, CombatCreatureLimitEffect.class)) {
            limits.add(new AttackerLimit(granted.effect(), granted.controllerId(), granted.source().getId()));
        }
        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    CombatCreatureLimitEffect limit = limitOrNull(effect);
                    if (limit != null) {
                        limits.add(new AttackerLimit(limit, gameData.planechase.controllerId, planar.getId()));
                    }
                }
            }
        }
        return limits;
    }

    /** Validates attack-count restrictions carried by face-up cards in the attacking player's command zone. */
    public static void validateCommandZoneAttackCount(GameData gameData, UUID attackingPlayerId,
                                                      int attackerCount) {
        for (Card card : gameData.playerCommandZones.getOrDefault(attackingPlayerId, List.of())) {
            if (gameData.faceDownCommandZoneCards.contains(card.getId())) {
                continue;
            }
            for (CardEffect effect : card.getStaticEffects(Zone.COMMAND)) {
                if (effect instanceof CombatAttackCountRestrictionEffect restriction
                        && !restriction.allowsAttackCount(attackerCount)) {
                    throw new IllegalStateException(restriction.restrictionViolationMessage());
                }
            }
        }
    }

    /**
     * Whether a face-up card in the attacking player's command zone restricts how many creatures may attack (a
     * restriction {@link #validateCommandZoneAttackCount} enforces, which need not only cap the count: "can't attack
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

    public static void validateMaximumAttackers(GameData gameData, List<Integer> attackerIndices,
                                                Map<Integer, UUID> attackTargets) {
        validateMaximumAttackers(gameData, attackerIndices, attackTargets, null);
    }

    private static CombatCreatureLimitEffect limitOrNull(CardEffect effect) {
        return effect instanceof CombatCreatureLimitEffect limit ? limit : null;
    }

    private static void validateMaximumAttackers(CombatCreatureLimitEffect limit,
                                                 UUID sourceControllerId, UUID sourceId,
                                                 List<Integer> attackerIndices,
                                                 Map<Integer, UUID> attackTargets) {
        if (limit == null) {
            return;
        }
        long affectedAttackers = attackerIndices.stream()
                .filter(index -> limit.appliesToAttackTarget(sourceControllerId, sourceId,
                        attackTargets.get(index)))
                .count();
        if (affectedAttackers > limit.maxAttackers()) {
            throw new IllegalStateException("No more than " + limit.maxAttackers()
                    + " creature" + (limit.maxAttackers() == 1 ? "" : "s")
                    + " can attack each combat");
        }
    }

    /**
     * Returns the smallest static cap on the number of distinct blockers in the current combat.
     */
    public static int getMaximumBlockers(GameData gameData, UUID blockerControllerId,
                                         StaticEffectConditionResolver conditionResolver) {
        int[] maximum = {Integer.MAX_VALUE};
        gameData.forEachPermanent((sourceControllerId, permanent) -> {
            for (CardEffect effect : permanent.getCard().getStaticEffects()) {
                CardEffect activeEffect = conditionResolver == null ? effect
                        : conditionResolver.resolve(gameData, permanent, sourceControllerId, effect);
                if (activeEffect instanceof CombatCreatureLimitEffect limit) {
                    maximum[0] = Math.min(maximum[0], limit.maxBlockers());
                }
            }
            for (CardEffect effect : gameData.staticAbilitiesGrantedByEffects(permanent.getId())) {
                if (effect instanceof CombatCreatureLimitEffect limit) {
                    maximum[0] = Math.min(maximum[0], limit.maxBlockers());
                }
            }
        });
        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof CombatCreatureLimitEffect limit) {
                        maximum[0] = Math.min(maximum[0], limit.maxBlockers());
                    }
                }
            }
        }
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

    public static int getMaximumBlockers(GameData gameData) {
        return getMaximumBlockers(gameData, null, null);
    }

}
