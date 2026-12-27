package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.AllMatchingCreaturesAttack;
import com.github.laxika.magicalvibes.model.condition.AttackedOpponentHasMoreLifeThanAnotherOpponent;
import com.github.laxika.magicalvibes.model.condition.AttackedPlayerPoisoned;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsMonarch;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetIsOpponent;
import com.github.laxika.magicalvibes.model.condition.AttackedTargetMatches;
import com.github.laxika.magicalvibes.model.condition.AttackersHavePowerOrToughnessEqualToSourceChosenNumber;
import com.github.laxika.magicalvibes.model.condition.AttackingCreaturesGreaterThanSourceCounters;
import com.github.laxika.magicalvibes.model.condition.AttackingPlayerIsOpponent;
import com.github.laxika.magicalvibes.model.condition.AttacksAlone;
import com.github.laxika.magicalvibes.model.condition.AttacksEnchantedPlayer;
import com.github.laxika.magicalvibes.model.condition.AttacksPlayerAlone;
import com.github.laxika.magicalvibes.model.condition.CombatCondition;
import com.github.laxika.magicalvibes.model.condition.ControllerAndEnchantedPlayerAttackEachOther;
import com.github.laxika.magicalvibes.model.condition.CreatureAttackingAndCreatureBlocking;
import com.github.laxika.magicalvibes.model.condition.CreatureAttackingController;
import com.github.laxika.magicalvibes.model.condition.MinimumAttackersThisCombat;
import com.github.laxika.magicalvibes.model.condition.OpponentAttacksPlaneswalker;
import com.github.laxika.magicalvibes.model.condition.OpponentAttacksWithAtLeastCreatures;
import com.github.laxika.magicalvibes.model.condition.OpponentsAttackWithAtLeastCreatures;
import com.github.laxika.magicalvibes.model.condition.PlayerAttacksNotController;
import com.github.laxika.magicalvibes.model.condition.PlayerAttacksOneOrMoreOfYourOpponents;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link CombatCondition}, a condition about who attacks whom. */
@RequiredArgsConstructor
final class CombatConditionEvaluator {

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;

    boolean isMet(GameData gameData, CombatCondition condition, ConditionContext ctx) {
        return switch (condition) {
            case CreatureAttackingController ignored ->
                    ctx.controllerId() != null && creatureAttackingPlayer(gameData, ctx.controllerId());
            case CreatureAttackingAndCreatureBlocking ignored ->
                    creatureAttackingAndCreatureBlocking(gameData);
            case AttacksAlone ignored ->
                    countAttackingCreatures(gameData, ctx.controllerId()) == 1;
            case AttacksPlayerAlone ignored ->
                    attacksPlayerAlone(gameData, ctx);
            case AttackingCreaturesGreaterThanSourceCounters c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null
                        && countAttackingCreatures(gameData, ctx.controllerId()) > source.getCounterCount(c.counterType());
            }
            case AttackedTargetMatches c -> {
                Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetId());
                yield target != null && conditions.matchesPermanent(gameData, target, c.filter(), ctx);
            }
            case AttackedTargetIsOpponent ignored -> {
                UUID attackedId = ctx.targetId();
                if ((attackedId == null || !gameData.playerIds.contains(attackedId))
                        && ctx.triggeringPermanentId() != null) {
                    Permanent attacker = gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                    if (attacker != null && attacker.getAttackTarget() != null) {
                        attackedId = attacker.getAttackTarget();
                    }
                }
                yield attackedId != null && gameData.playerIds.contains(attackedId)
                        && ctx.controllerId() != null && !ctx.controllerId().equals(attackedId);
            }
            case AttackedOpponentHasMoreLifeThanAnotherOpponent ignored -> {
                UUID attackedId = attackedTarget(ctx);
                yield attackedId != null && ctx.controllerId() != null
                        && gameData.playerIds.contains(attackedId)
                        && !attackedId.equals(ctx.controllerId())
                        && gameData.orderedPlayerIds.stream()
                                .filter(playerId -> !playerId.equals(ctx.controllerId())
                                        && !playerId.equals(attackedId))
                                .anyMatch(playerId -> gameData.getLife(attackedId) > gameData.getLife(playerId));
            }
            case AttackedTargetIsMonarch ignored -> {
                UUID attackedId = attackedTarget(ctx);
                yield attackedId != null && gameData.playerIds.contains(attackedId)
                        && attackedId.equals(gameData.monarchPlayerId);
            }
            case AttackedPlayerPoisoned ignored ->
                    attackedPlayerPoisoned(gameData, ctx);
            case AttacksEnchantedPlayer ignored -> attacksEnchantedPlayer(gameData, ctx);
            case AttackingPlayerIsOpponent ignored ->
                    ctx.targetId() != null && gameData.playerIds.contains(ctx.targetId())
                            && ctx.controllerId() != null && !ctx.controllerId().equals(ctx.targetId());
            case ControllerAndEnchantedPlayerAttackEachOther ignored ->
                    controllerAndEnchantedPlayerAttackEachOther(gameData, ctx);
            case AllMatchingCreaturesAttack c ->
                    allMatchingCreaturesAttack(gameData, ctx, c.filter());
            case MinimumAttackersThisCombat c ->
                    CombatHistory.attackerCount(gameData.turnHistory()) >= c.minimumAttackers();
            case OpponentAttacksWithAtLeastCreatures c ->
                    countOpponentAttackersAtControllerOrPlaneswalkers(gameData, ctx, c.includePlaneswalkers())
                            >= c.minimum();
            case OpponentsAttackWithAtLeastCreatures c ->
                    countOpponentAttackingCreatures(gameData, ctx) >= c.minimum();
            case OpponentAttacksPlaneswalker ignored ->
                    opponentAttacksPlaneswalker(gameData, ctx);
            case PlayerAttacksOneOrMoreOfYourOpponents ignored ->
                    playerAttacksOneOrMoreOfYourOpponents(gameData, ctx);
            case AttackersHavePowerOrToughnessEqualToSourceChosenNumber ignored ->
                    attackersHaveSourceChosenNumber(gameData, ctx);
            case PlayerAttacksNotController ignored ->
                    playerAttacksNotController(gameData, ctx);
        };
    }

    private long countAttackingCreatures(GameData gameData, UUID controllerId) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        return battlefield.stream().filter(Permanent::isAttacking).count();
    }

    private boolean creatureAttackingAndCreatureBlocking(GameData gameData) {
        boolean creatureAttacking = gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent) && permanent.isAttacking());
        boolean creatureBlocking = gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent) && permanent.isBlocking());
        return creatureAttacking && creatureBlocking;
    }

    private boolean attacksPlayerAlone(GameData gameData, ConditionContext ctx) {
        Permanent attacker = ctx.triggeringPermanentId() == null
                ? ctx.sourcePermanent()
                : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
        if (attacker == null || !attacker.isAttacking()) return false;

        UUID attackedPlayerId = attacker.getAttackTarget();
        if (attackedPlayerId == null || !gameData.playerIds.contains(attackedPlayerId)) return false;

        long attackersAtPlayer = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (permanent.isAttacking() && attackedPlayerId.equals(permanent.getAttackTarget())) {
                    attackersAtPlayer++;
                }
            }
        }
        return attackersAtPlayer == 1;
    }

    /**
     * True if any creature is attacking {@code playerId} themselves (the attack target is the
     * player, not a planeswalker they control). Qasali Ambusher's "a creature is attacking you".
     */
    private boolean creatureAttackingPlayer(GameData gameData, UUID playerId) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(pid);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (perm.isAttacking() && playerId.equals(perm.getAttackTarget())) {
                    return true;
                }
            }
        }
        return false;
    }

    private long countOpponentAttackingCreatures(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null || controllerId.equals(attackingPlayerId)) {
            return 0;
        }

        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (attackers == null) return 0;

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .filter(attacker -> gameQueryService.isCreature(gameData, attacker))
                .count();
    }

    private long countOpponentAttackersAtControllerOrPlaneswalkers(GameData gameData,
                                                                    ConditionContext ctx,
                                                                    boolean includePlaneswalkers) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null || controllerId.equals(attackingPlayerId)) {
            return 0;
        }

        List<Permanent> controlledPermanents = gameData.playerBattlefields.get(controllerId);
        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (controlledPermanents == null || attackers == null) return 0;

        Set<UUID> controlledPlaneswalkerIds = includePlaneswalkers
                ? controlledPermanents.stream()
                        .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                        .map(Permanent::getId)
                        .collect(java.util.stream.Collectors.toSet())
                : Set.of();

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .filter(attacker -> controllerId.equals(attacker.getAttackTarget())
                        || controlledPlaneswalkerIds.contains(attacker.getAttackTarget()))
                .count();
    }

    private boolean attacksEnchantedPlayer(GameData gameData, ConditionContext ctx) {
        Permanent source = ctx.sourcePermanent() != null
                ? ctx.sourcePermanent() : conditions.sourcePermanent(gameData, ctx);
        UUID attackingPlayerId = ctx.targetId();
        if (source == null || source.getAttachedTo() == null
                || attackingPlayerId == null
                || !gameData.playerIds.contains(attackingPlayerId)
                || !gameData.playerIds.contains(source.getAttachedTo())) {
            return false;
        }

        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (attackers == null) return false;

        UUID enchantedPlayerId = source.getAttachedTo();
        return attackers.stream()
                .filter(Permanent::isAttacking)
                .filter(attacker -> conditions.isCreatureForCondition(gameData, attacker))
                .anyMatch(attacker -> enchantedPlayerId.equals(attacker.getAttackTarget()));
    }

    private boolean controllerAndEnchantedPlayerAttackEachOther(GameData gameData, ConditionContext ctx) {
        Permanent source = conditions.sourcePermanent(gameData, ctx);
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (source == null || source.getAttachedTo() == null || controllerId == null
                || attackingPlayerId == null || controllerId.equals(source.getAttachedTo())
                || (!controllerId.equals(attackingPlayerId) && !source.getAttachedTo().equals(attackingPlayerId))) {
            return false;
        }

        UUID defendingPlayerId = controllerId.equals(attackingPlayerId)
                ? source.getAttachedTo() : controllerId;
        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (attackers == null) return false;

        Set<UUID> defendingPlaneswalkers = gameData.playerBattlefields
                .getOrDefault(defendingPlayerId, List.of())
                .stream()
                .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                .map(Permanent::getId)
                .collect(java.util.stream.Collectors.toSet());

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .map(Permanent::getAttackTarget)
                .anyMatch(targetId -> defendingPlayerId.equals(targetId)
                        || defendingPlaneswalkers.contains(targetId));
    }

    private boolean opponentAttacksPlaneswalker(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null || controllerId.equals(attackingPlayerId)) {
            return false;
        }

        List<Permanent> controlledPermanents = gameData.playerBattlefields.get(controllerId);
        List<Permanent> attackers = gameData.playerBattlefields.get(attackingPlayerId);
        if (controlledPermanents == null || attackers == null) return false;

        Set<UUID> controlledPlaneswalkerIds = controlledPermanents.stream()
                .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                .map(Permanent::getId)
                .collect(java.util.stream.Collectors.toSet());

        return attackers.stream()
                .filter(Permanent::isAttacking)
                .anyMatch(attacker -> controlledPlaneswalkerIds.contains(attacker.getAttackTarget()));
    }

    private boolean playerAttacksOneOrMoreOfYourOpponents(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null) {
            return false;
        }

        return gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of()).stream()
                .filter(Permanent::isAttacking)
                .map(Permanent::getAttackTarget)
                .filter(gameData.playerIds::contains)
                .anyMatch(targetId -> !controllerId.equals(targetId));
    }

    /**
     * Whether a creature attacking the attack trigger's attacked target ({@link #attackedTarget}) has power or toughness
     * equal to the source's chosen number: "if any of those creatures have power or toughness equal to the chosen
     * number" (Squall, Gunblade Duelist), as the ability triggers and again as it resolves (CR 603.4).
     */
    private boolean attackersHaveSourceChosenNumber(GameData gameData, ConditionContext ctx) {
        UUID attackedTargetId = attackedTarget(ctx);
        Permanent source = ctx.sourcePermanent();
        if (attackedTargetId == null || source == null) {
            return false;
        }
        Integer chosenNumber = ConditionEvaluationService.sourceChoices(source, ctx).number();
        if (chosenNumber == null) {
            return false;
        }
        return gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .filter(Permanent::isAttacking)
                .filter(attacker -> attackedTargetId.equals(attacker.getAttackTarget()))
                .anyMatch(attacker -> gameQueryService.getEffectivePower(gameData, attacker) == chosenNumber
                        || gameQueryService.getEffectiveToughness(gameData, attacker) == chosenNumber);
    }

    /**
     * The player, planeswalker or battle an attack trigger's event was aimed at: the context's attacked target where the
     * collector or the resolving entry gives one ({@link ConditionContext#withAttackedTargetId}), else its target, which
     * the attack collectors set to the attack target as the ability triggers.
     */
    private static UUID attackedTarget(ConditionContext ctx) {
        return ctx.attackedTargetId() != null ? ctx.attackedTargetId() : ctx.targetId();
    }

    private boolean attackedPlayerPoisoned(GameData gameData, ConditionContext ctx) {
        UUID attackingPlayerId = ctx.targetId();
        if (attackingPlayerId == null) {
            return false;
        }

        return gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of()).stream()
                .filter(Permanent::isAttacking)
                .map(Permanent::getAttackTarget)
                .filter(gameData.playerIds::contains)
                .anyMatch(targetId -> gameData.playerPoisonCounters.getOrDefault(targetId, 0) > 0);
    }

    private boolean playerAttacksNotController(GameData gameData, ConditionContext ctx) {
        UUID controllerId = ctx.controllerId();
        UUID attackingPlayerId = ctx.targetId();
        if (controllerId == null || attackingPlayerId == null) {
            return false;
        }

        return gameData.playerBattlefields.getOrDefault(attackingPlayerId, List.of()).stream()
                .filter(Permanent::isAttacking)
                .noneMatch(attacker -> controllerId.equals(attacker.getAttackTarget()));
    }

    /**
     * True when every controlled permanent matching {@code filter} is attacking (vacuous if none match).
     */
    private boolean allMatchingCreaturesAttack(GameData gameData, ConditionContext ctx, PermanentPredicate filter) {
        if (ctx.controllerId() == null) return false;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return true;
        return battlefield.stream()
                .filter(p -> conditions.matchesPermanent(gameData, p, filter, ctx))
                .allMatch(Permanent::isAttacking);
    }
}
