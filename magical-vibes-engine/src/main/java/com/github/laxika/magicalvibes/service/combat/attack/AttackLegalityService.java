package com.github.laxika.magicalvibes.service.combat.attack;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.effect.IgnoreSourceAuraEffectsUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackIfAbleEffect;

import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackThisTurnEffect;
import com.github.laxika.magicalvibes.model.AttackDirection;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CombatAttackTarget;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.AttackOrBlockRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.AttackDirectionRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.AttackTargetDirectionRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughHasteUnlessEnteredThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.CanAttackPlayersWhoAttackedControllerLastTurnAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackCardOwnerEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CombatAttackRequirementEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUnlessPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackUnlessDefendingPlayerActedLastTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackUnlessPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GoadStatusEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.NoDefenderAttackPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantAttackIfCastSpellThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PreviouslyAttackedPlayerRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.RestrictAttacksToDirectionUntilNextTurnEffect.Direction;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.OnlyMatchingCreaturesCanAttackThisCombatEffect;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Declare-attackers legality (CR 508.1): whether a creature may be declared as an attacker at
 * all, which players and planeswalkers it may be declared against, and how many "attacks each
 * combat if able" requirements it carries. Owns defender, summoning sickness and the attack
 * locks, the "can't attack unless …" conditions, the board-wide and controller-scoped attack
 * restrictions, and the defender-scoped ones ("creatures without flying can't attack you").
 *
 * <p>This service answers legality questions only — declaring attackers, paying the attack tax,
 * tapping, and the resulting triggers belong to {@link CombatAttackService}, as do the
 * declaration-time restrictions that constrain the attacking group as a whole ("can't attack
 * alone", banding), which no single creature can be judged against.
 *
 * <p>Like {@link GameQueryService}, which it reads characteristics from, this service never
 * mutates game state. It is the attack-side mirror of
 * {@code com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService}.
 */
@Component
@RequiredArgsConstructor
public class AttackLegalityService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;

    /**
     * Whether a floating "only matching creatures can attack" restriction in force keeps {@code creature} from attacking
     * (CR 508.1c): "during that combat" of an added combat phase, the aggressive combat, or the chosen player's next turn
     * (Oracle en-Vec). The filter is judged with the restriction's source permanent and controller as its context.
     */
    private boolean isExcludedFromThisCombat(GameData gameData, Permanent creature) {
        for (FloatingContinuousEffect restriction
                : gameData.floatingEffectsOfTypes(OnlyMatchingCreaturesCanAttackThisCombatEffect.class)) {
            FilterContext context = FilterContext.of(gameData)
                    .withSourceControllerId(restriction.controllerId())
                    .withSourcePermanentId(restriction.sourcePermanentId());
            if (!predicateEvaluationService.matchesPermanentPredicate(creature,
                    ((OnlyMatchingCreaturesCanAttackThisCombatEffect) restriction.effect()).filter(), context)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if the given creature permanent can legally be declared as an attacker,
     * independent of which target it would attack and of what the rest of the attacking group looks
     * like. {@code controllerId} is the player declaring the attack, used to evaluate the creature's
     * "can't attack unless …" conditions from its controller's perspective.
     */
    public boolean canAttack(GameData gameData, Permanent creature, UUID controllerId) {
        if (!gameQueryService.isCreature(gameData, creature)) return false;
        if (isExcludedFromThisCombat(gameData, creature)) {
            return false;
        }
        if (creature.isTapped()) return false;
        if (isCantAttackByPlayerCreaturesRestriction(gameData, creature)) return false;
        if (gameData.hasFloatingEffectOnPermanent(creature.getId(), CantAttackThisTurnEffect.class)) return false;
        if (gameQueryService.isLockedFromAttacking(gameData, creature.getId())) return false;
        if (gameQueryService.isPeaceTalksActive(gameData)) return false;
        if (creature.isSummoningSick() && !gameQueryService.hasKeyword(gameData, creature, Keyword.HASTE)
                && !canAttackAsThoughHaste(gameData, creature)) return false;
        if (gameQueryService.hasKeyword(gameData, creature, Keyword.DEFENDER)
                && !canAttackDespiteDefender(gameData, creature)
                && !canAttackPlayersWhoAttackedControllerLastTurn(gameData, creature)) return false;
        if (gameQueryService.hasAuraWithEffect(gameData, creature,
                e -> e instanceof EnchantedCreatureCantAttackOrBlockEffect r && r.preventsAttacking())) return false;
        if (isCantAttackUnlessConditionUnmet(gameData, creature, controllerId)) return false;
        if (isCantAttackDueToGlobalRestriction(gameData, creature)) return false;
        return true;
    }

    /**
     * A {@link CanAttackAsThoughHasteUnlessEnteredThisTurnEffect} lets the summoning-sick creature attack: its own
     * (Chaos Lord: "can attack as though it had haste unless it entered this turn", printed on the creature, so it
     * survives a change of control but is off the turn the permanent entered), or an attached Aura's rule for it
     * (Instill Energy: "enchanted creature can attack as though it had haste").
     */
    private boolean canAttackAsThoughHaste(GameData gameData, Permanent creature) {
        List<CanAttackAsThoughHasteUnlessEnteredThisTurnEffect> permissions = new ArrayList<>(gameQueryService
                .attachedPermanentRestrictions(gameData, creature, CanAttackAsThoughHasteUnlessEnteredThisTurnEffect.class));
        if (!gameQueryService.hasLostAllAbilities(gameData, creature)) {
            staticEffects(gameData, creature).stream()
                    .filter(CanAttackAsThoughHasteUnlessEnteredThisTurnEffect.class::isInstance)
                    .map(CanAttackAsThoughHasteUnlessEnteredThisTurnEffect.class::cast)
                    .forEach(permissions::add);
        }
        if (permissions.isEmpty()) return false;
        if (permissions.stream().anyMatch(permission -> !permission.unlessEnteredThisTurn())) return true;
        return !EntryHistory.entered(gameData.turnHistory(), creature.getCard().getId());
    }

    /**
     * Returns {@code true} if the given creature can attack despite having defender.
     * Checks for {@link CanAttackAsThoughNoDefenderEffect} in static effects, including
     * those wrapped in a {@link ConditionalEffect} (e.g. metalcraft).
     */
    private boolean canAttackDespiteDefender(GameData gameData, Permanent creature) {
        if (hasUnconditionalNoDefenderPermission(gameData, creature)) {
            return true;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        if (controllerId == null) return false;
        return gameData.playerIds.stream()
                .filter(targetId -> !targetId.equals(controllerId))
                .anyMatch(targetId -> canAttackDespiteDefender(gameData, creature, targetId));
    }

    /**
     * Returns whether the creature's defender permission applies to this particular attack target.
     * The defender-specific permission on Weathered Sentinels is deliberately checked here rather
     * than as a general creature characteristic: a different player may still be an illegal target.
     */
    private boolean canAttackDespiteDefender(GameData gameData, Permanent creature, UUID targetId) {
        if (hasUnconditionalNoDefenderPermission(gameData, creature)) {
            return true;
        }
        if (!gameData.playerIds.contains(targetId)) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        if (controllerId == null) {
            return false;
        }
        Set<UUID> attackingPlayers = gameData.playersWhoAttackedPlayersLastTurn
                .getOrDefault(controllerId, Set.of());
        if (!attackingPlayers.contains(targetId)) {
            return false;
        }
        return staticEffects(gameData, creature).stream()
                .filter(NoDefenderAttackPermissionEffect.class::isInstance)
                .map(NoDefenderAttackPermissionEffect.class::cast)
                .anyMatch(NoDefenderAttackPermissionEffect::
                        grantsCarrierAttackAsThoughNoDefenderAgainstDefenderWhoAttackedControllerLastTurn);
    }

    private boolean hasUnconditionalNoDefenderPermission(GameData gameData, Permanent creature) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        if (controllerId == null) return false;

        for (CardEffect effect : staticEffects(gameData, creature)) {
            if (effect instanceof NoDefenderAttackPermissionEffect permission
                    && permission.grantsCarrierAttackAsThoughNoDefender()) {
                return true;
            }
            if (effect instanceof ConditionalEffect conditional
                    && conditional.wrapped() instanceof NoDefenderAttackPermissionEffect permission
                    && permission.grantsCarrierAttackAsThoughNoDefender()) {
                if (conditionEvaluationService.isMet(gameData, conditional.condition(),
                        ConditionContext.forPermanent(creature, controllerId))) {
                    return true;
                }
            }
        }
        // An Aura attached to this creature that grants the permission (e.g. Animate Wall).
        if (gameQueryService.hasAuraWithEffect(gameData, creature, CanAttackAsThoughNoDefenderEffect.class)) {
            return true;
        }
        if (gameQueryService.getGrantedEffects(gameData, creature).stream()
                .anyMatch(effect -> effect instanceof NoDefenderAttackPermissionEffect permission
                        && permission.grantsCarrierAttackAsThoughNoDefender())) {
            return true;
        }
        // Until-end-of-turn grants from a resolved activated ability (e.g. Wall of Wonder),
        // stored as floating effects affecting this creature.
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (floating.effect() instanceof NoDefenderAttackPermissionEffect
                        && creature.getId().equals(floating.affectedPermanentId())) {
                    return true;
                }
            }
        }
        // Until-end-of-turn grants to a player's matching creatures (Wakestone Gargoyle). Such a grant only
        // modifies the rules of the game, so it also reaches creatures that enter later (CR 611.2c).
        FilterContext controllerContext = FilterContext.of(gameData).withSourceControllerId(controllerId);
        for (CardEffect effect : gameData.floatingPlayerEffects(controllerId,
                NoDefenderAttackPermissionEffect.class)) {
            if (effect instanceof NoDefenderAttackPermissionEffect grant
                    && grant.noDefenderAttackMatcher() != null
                    && predicateEvaluationService.matchesPermanentPredicate(
                            creature, grant.noDefenderAttackMatcher(), controllerContext)) {
                return true;
            }
        }
        // Global grants: any permanent (any controller) whose STATIC effects let matching
        // creatures attack despite defender (e.g. Rolling Stones for Wall creatures).
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(playerId);
            if (bf == null) continue;
            for (Permanent grantor : bf) {
                if (grantor.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, grantor)) {
                    continue;
                }
                for (CardEffect effect : staticEffects(gameData, grantor)) {
                    if (effect instanceof NoDefenderAttackPermissionEffect grant
                            && grant.noDefenderAttackMatcher() != null
                            && predicateEvaluationService.matchesPermanentPredicate(
                                    creature,
                                    grant.noDefenderAttackMatcher(),
                                    FilterContext.of(gameData)
                                            .withSourceCardId(grantor.getOriginalCard().getId())
                                            .withSourceControllerId(
                                                    gameQueryService.findPermanentController(gameData, grantor.getId())))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean canAttackPlayersWhoAttackedControllerLastTurn(GameData gameData, Permanent creature) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        if (controllerId == null || gameQueryService.hasLostAllAbilities(gameData, creature)) {
            return false;
        }
        boolean hasPermission = staticEffects(gameData, creature).stream()
                .anyMatch(CanAttackPlayersWhoAttackedControllerLastTurnAsThoughNoDefenderEffect.class::isInstance);
        if (!hasPermission) {
            return false;
        }
        Set<UUID> players = gameData.playersWhoAttackedPlayersLastTurn.get(controllerId);
        if (players == null) {
            return false;
        }
        Set<UUID> validTargetIds = getValidAttackTargetIds(gameData, controllerId);
        return players.stream().anyMatch(validTargetIds::contains);
    }

    /**
     * Evaluates the creature's "can't attack unless" restrictions, the attack side of
     * {@link CantAttackOrBlockUnlessEffect} (CR 508.1c): the creature can't attack while any such
     * condition is unmet. Each restriction's condition (controller controls a permanent, defending
     * player poisoned, N Islands on the battlefield, …) is routed through {@link ConditionEvaluationService} with the attacker as source.
     * A condition naming the defending player is judged for each player, planeswalker or battle the creature could
     * attack (CR 508.5, 802.2a: "can't attack unless defending player controls an Island" lets it attack a player who
     * does), so the creature can attack when the conditions are all met for one of them.
     */
    private boolean isCantAttackUnlessConditionUnmet(GameData gameData, Permanent creature, UUID controllerId) {
        List<Condition> conditions = cantAttackUnlessConditions(gameData, creature);
        if (conditions.isEmpty()) {
            return false;
        }
        ConditionContext ctx = ConditionContext.forPermanent(creature, controllerId);
        if (allMet(gameData, conditions, ctx)) {
            return false;
        }
        return getValidAttackTargetIds(gameData, controllerId).stream()
                .noneMatch(targetId -> allMet(gameData, conditions, ctx.withAttackedTargetId(targetId)));
    }

    /** {@link #isCantAttackUnlessConditionUnmet(GameData, Permanent, UUID)} for an attack on {@code targetId}. */
    private boolean isCantAttackUnlessConditionUnmet(GameData gameData, Permanent creature, UUID controllerId,
                                                     UUID targetId) {
        List<Condition> conditions = cantAttackUnlessConditions(gameData, creature);
        return !conditions.isEmpty() && !allMet(gameData, conditions,
                ConditionContext.forPermanent(creature, controllerId).withAttackedTargetId(targetId));
    }

    private List<Condition> cantAttackUnlessConditions(GameData gameData, Permanent creature) {
        if (creature.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, creature)) {
            return List.of();
        }
        List<CardEffect> restrictionSources = new ArrayList<>(staticEffects(gameData, creature));
        restrictionSources.addAll(gameQueryService.getGrantedEffects(gameData, creature));
        List<Condition> conditions = new ArrayList<>();
        for (CardEffect effect : restrictionSources) {
            if (effect instanceof AttackOrBlockRestrictionEffect restriction
                    && restriction.cantAttackUnless() != null) {
                conditions.add(restriction.cantAttackUnless());
            }
        }
        return conditions;
    }

    private boolean allMet(GameData gameData, List<Condition> conditions, ConditionContext ctx) {
        return conditions.stream().allMatch(condition -> conditionEvaluationService.isMet(gameData, condition, ctx));
    }

    /**
     * Defender-scoped attack legality (CR 508.1a): the attacked player controls a permanent with a
     * {@link CreaturesCantAttackControllerUnlessPredicateEffect}, and the attacker does not match its
     * exemption predicate (e.g. Form of the Dragon's "Creatures without flying can't attack you").
     * When the attack is aimed at a planeswalker, only restrictions whose {@code protectsPlaneswalkers}
     * flag applies; attackable permanents additionally require {@code protectsPermanents}.
     * flag is set apply (Sandwurm Convergence — "can't attack you or planeswalkers you control").
     */
    public boolean canAttackDefender(GameData gameData, Permanent attacker, UUID targetId) {
        if (!canAttackInChosenDirection(gameData, attacker, targetId)) {
            return false;
        }
        UUID attackerControllerId = gameData.findControllerOf(attacker);
        if (attackerControllerId != null
                && isCantAttackUnlessConditionUnmet(gameData, attacker, attackerControllerId, targetId)) {
            return false;
        }
        if (gameQueryService.hasKeyword(gameData, attacker, Keyword.DEFENDER)
                && !canAttackDespiteDefender(gameData, attacker, targetId)
                && !canAttackDespiteDefenderForTarget(gameData, attacker, targetId)) {
            return false;
        }
        if (isRestrictedFromAttackingPreviouslyAttackedPlayer(gameData, attacker, targetId)) {
            return false;
        }
        Permanent targetPermanent = gameQueryService.findPermanentById(gameData, targetId);
        if (isRestrictedFromAttackingTarget(gameData, attacker, targetId, targetPermanent)) {
            return false;
        }
        if (targetPermanent != null && isAttackTargetRestricted(gameData, targetPermanent)) {
            return false;
        }
        if (isRestrictedByAttackTargetDirection(gameData, attacker, targetId, targetPermanent)) {
            return false;
        }
        boolean targetIsPlayer = gameData.playerIds.contains(targetId);
        if (targetIsPlayer
                && !gameData.playersWhoActedDuringTheirLastTurn.contains(targetId)
                && gameData.anyPermanentMatches(permanent -> !permanent.isFaceDown()
                && gameQueryService.asTextChanged(gameData, permanent,
                    LayerSystemService.currentCard(gameData, permanent).getStaticEffects()).stream()
                .anyMatch(CreaturesCantAttackUnlessDefendingPlayerActedLastTurnEffect.class::isInstance)
                && !gameQueryService.hasLostPrintedAbilities(gameData, permanent))) {
            return false;
        }
        // The protected player is the attacked player, or the controller of the attacked planeswalker.
        UUID protectedPlayerId = targetIsPlayer ? targetId
                : gameQueryService.findPermanentController(gameData, targetId);
        if (protectedPlayerId == null) return true;
        // Restrictions come from static abilities of the protected player's permanents (Form of the
        // Dragon, Sandwurm Convergence) and from player-scoped floating effects (Island Sanctuary's
        // "until your next turn" shield, which persists independently of its source permanent).
        for (GameQueryService.ActiveStaticEffect<CardEffect> active
                : gameQueryService.activeStaticEffects(gameData, protectedPlayerId, CardEffect.class)) {
            Permanent source = active.source();
            FilterContext context = FilterContext.of(gameData)
                    .withSourceCardId(source.getCard().getId())
                    .withSourcePermanentId(source.getId())
                    .withSourceControllerId(protectedPlayerId);
            CardEffect effect = active.effect();
            if (effect instanceof CreaturesCantAttackControllerUnlessPredicateEffect restriction
                    && (targetIsPlayer || restriction.protectsPlaneswalkers()
                    && gameQueryService.isPlaneswalker(gameData,
                    gameQueryService.findPermanentById(gameData, targetId))
                    || restriction.protectsPermanents())
                    && (restriction.restrictedAttackerId() == null
                    || restriction.restrictedAttackerId().equals(
                    gameData.findControllerOf(attacker)))
                    && !predicateEvaluationService.matchesPermanentPredicate(
                    attacker, restriction.exemptionPredicate(), context)) {
                return false;
            }
        }
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect fe : gameData.floatingEffects) {
                boolean scopedToAttacker = fe.scope() != null
                        && predicateEvaluationService.matchesPermanentPredicate(
                        gameData, attacker, fe.scope());
                // A ban on one player names them; one bound to a scope ("for as long as it has a vow counter on
                // it") applies only while the attacker matches it.
                if ((protectedPlayerId.equals(fe.affectedPlayerId())
                        && (fe.affectedPermanentId() == null
                        || fe.affectedPermanentId().equals(attacker.getId()))
                        && (fe.scope() == null || scopedToAttacker))
                        || (fe.affectedPlayerId() == null && scopedToAttacker
                        && protectedPlayerId.equals(fe.controllerId()))) {
                    CardEffect effect = fe.effect();
                    if (effect instanceof CreaturesCantAttackControllerUnlessPredicateEffect restriction
                            && (targetIsPlayer || restriction.protectsPlaneswalkers()
                            && gameQueryService.isPlaneswalker(gameData,
                            gameQueryService.findPermanentById(gameData, targetId))
                            || restriction.protectsPermanents())
                            && (restriction.restrictedAttackerId() == null
                            || restriction.restrictedAttackerId().equals(
                            gameData.findControllerOf(attacker)))
                            && !predicateEvaluationService.matchesPermanentPredicate(
                            gameData, attacker, restriction.exemptionPredicate())) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean canAttackDespiteDefenderForTarget(GameData gameData, Permanent attacker,
                                                       UUID targetId) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, attacker.getId());
        if (controllerId == null || !gameData.playerIds.contains(targetId)
                || gameQueryService.hasLostAllAbilities(gameData, attacker)) {
            return false;
        }
        boolean hasPermission = staticEffects(gameData, attacker).stream()
                .anyMatch(CanAttackPlayersWhoAttackedControllerLastTurnAsThoughNoDefenderEffect.class::isInstance);
        if (!hasPermission) {
            return false;
        }
        Set<UUID> attackers = gameData.playersWhoAttackedPlayersLastTurn.get(controllerId);
        return attackers != null && attackers.contains(targetId);
    }

    private boolean isRestrictedByAttackTargetDirection(GameData gameData, Permanent attacker,
                                                         UUID targetId, Permanent targetPermanent) {
        UUID attackerControllerId = gameData.findControllerOf(attacker);
        if (attackerControllerId == null) {
            return false;
        }
        boolean targetIsPlayer = gameData.playerIds.contains(targetId);
        boolean targetIsPlaneswalker = targetPermanent != null
                && gameQueryService.isPlaneswalker(gameData, targetPermanent);
        UUID targetControllerId = targetIsPlayer ? targetId
                : targetPermanent == null ? null
                : gameQueryService.findPermanentController(gameData, targetId);

        for (GameQueryService.ActiveStaticEffect<AttackTargetDirectionRestrictionEffect> active
                : gameQueryService.activeStaticEffects(gameData, AttackTargetDirectionRestrictionEffect.class)) {
            Permanent source = active.source();
            AttackDirection direction = chosenDirection(source);
            if (direction == null || source.isFaceDown()
                    || gameQueryService.hasLostPrintedAbilities(gameData, source)) {
                continue;
            }
            UUID nearestOpponent = nearestOpponentInDirection(gameData, attackerControllerId, direction);
            if (nearestOpponent == null || !nearestOpponent.equals(targetControllerId)
                    || (!targetIsPlayer && !targetIsPlaneswalker)) {
                return true;
            }
        }
        return false;
    }

    /** The direction chosen by a Left/Right effect, or the Left/Right as-enters mode choice. */
    private static AttackDirection chosenDirection(Permanent source) {
        if (source.getChosenAttackDirection() != null) {
            return source.getChosenAttackDirection();
        }
        for (String label : source.getAsEntersModes()) {
            if ("Left".equals(label)) return AttackDirection.LEFT;
            if ("Right".equals(label)) return AttackDirection.RIGHT;
        }
        return null;
    }

    private UUID nearestOpponentInDirection(GameData gameData, UUID playerId, AttackDirection direction) {
        List<UUID> playerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int playerIndex = playerIds.indexOf(playerId);
        if (playerIndex < 0 || playerIds.size() < 2) {
            return null;
        }
        int offset = direction == AttackDirection.LEFT ? -1 : 1;
        return playerIds.get(Math.floorMod(playerIndex + offset, playerIds.size()));
    }

    /**
     * Teyo, Geometric Tactician: a temporary global restriction allows attacks only against the
     * nearest opponent in the selected table direction, or that opponent's planeswalkers.
     */
    private boolean canAttackInChosenDirection(GameData gameData, Permanent attacker, UUID targetId) {
        List<AttackDirectionRestrictionEffect> restrictions = new ArrayList<>();
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (floating.effect() instanceof AttackDirectionRestrictionEffect restriction) {
                    restrictions.add(restriction);
                }
            }
        }
        if (restrictions.isEmpty()) {
            return true;
        }
        if (targetId == null) {
            return false;
        }

        UUID attackerControllerId = gameData.findControllerOf(attacker);
        if (attackerControllerId == null) {
            return false;
        }

        Permanent targetPermanent = gameQueryService.findPermanentById(gameData, targetId);
        boolean targetIsPlayer = gameData.playerIds.contains(targetId);
        UUID targetPlayerId;
        if (targetIsPlayer) {
            targetPlayerId = targetId;
        } else if (targetPermanent != null && targetPermanent.getCard().hasType(CardType.PLANESWALKER)) {
            targetPlayerId = gameQueryService.findPermanentController(gameData, targetId);
        } else {
            targetPlayerId = null;
        }

        for (AttackDirectionRestrictionEffect restriction : restrictions) {
            if (targetPlayerId == null || !isNearestOpponentInDirection(
                    gameData, attackerControllerId, targetPlayerId, restriction)) {
                return false;
            }
        }
        return true;
    }

    private boolean isNearestOpponentInDirection(GameData gameData, UUID attackerControllerId,
                                                   UUID targetPlayerId,
                                                   AttackDirectionRestrictionEffect restriction) {
        int controllerIndex = gameData.orderedPlayerIds.indexOf(attackerControllerId);
        if (controllerIndex < 0) {
            return false;
        }
        int step = restriction.direction() == Direction.LEFT ? -1 : 1;
        int playerCount = gameData.orderedPlayerIds.size();
        for (int offset = 1; offset < playerCount; offset++) {
            UUID candidate = gameData.orderedPlayerIds.get(
                    Math.floorMod(controllerIndex + step * offset, playerCount));
            if (gameData.playerIds.contains(candidate)) {
                return candidate.equals(targetPlayerId);
            }
        }
        return false;
    }

    private boolean isRestrictedFromAttackingPreviouslyAttackedPlayer(GameData gameData,
                                                                       Permanent attacker,
                                                                       UUID targetId) {
        if (!gameData.playerIds.contains(targetId)
                || gameQueryService.hasLostAllAbilities(gameData, attacker)) {
            return false;
        }
        boolean hasRestriction = gameQueryService.getActiveStaticEffects(gameData, attacker).stream()
                .anyMatch(PreviouslyAttackedPlayerRestrictionEffect.class::isInstance);
        if (!hasRestriction) {
            return false;
        }
        return AttackHistory.attackedPlayer(gameData.turnHistory(), attacker.getId(), targetId);
    }

    private boolean isAttackTargetRestricted(GameData gameData, Permanent target) {
        if (!target.isAttached() || target.getAttachedTo() == null) {
            return false;
        }
        Permanent attachedTo = gameQueryService.findPermanentById(gameData, target.getAttachedTo());
        if (attachedTo == null || !gameQueryService.isCreature(gameData, attachedTo)) {
            return false;
        }
        return staticEffects(gameData, target).stream()
                .filter(AttackTargetRestrictionEffect.class::isInstance)
                .map(AttackTargetRestrictionEffect.class::cast)
                .anyMatch(AttackTargetRestrictionEffect::preventsBeingAttacked);
    }

    /**
     * "Creatures target player controls can't attack this turn" (CR 611.2c): the restriction is on the player, and the
     * set's filter is judged against the player's current creatures, so it covers creatures that came under that player's control after it
     * resolved and no longer covers creatures that left.
     */
    private boolean isCantAttackByPlayerCreaturesRestriction(GameData gameData, Permanent creature) {
        UUID creatureController = gameData.findControllerOf(creature);
        if (creatureController == null) {
            return false;
        }
        return gameData.floatingPlayerEffects(creatureController, CantAttackThisTurnEffect.class).stream()
                .map(CantAttackThisTurnEffect.class::cast)
                .anyMatch(restriction -> restriction.subject() instanceof PermanentSubject.ControlledBy set
                        && predicateEvaluationService.matchesPermanentPredicate(gameData, creature, set.filter()));
    }

    private boolean isCantAttackDueToGlobalRestriction(GameData gameData, Permanent creature) {
        boolean[] restricted = {false};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
                return;
            }
            for (CardEffect effect : staticEffects(gameData, permanent)) {
                if (effect instanceof CreaturesCantAttackUnlessPredicateEffect restriction) {
                    FilterContext context = FilterContext.of(gameData)
                            .withSourceControllerId(playerId)
                            .withSourceCardId(permanent.getOriginalCard().getId());
                    if (!predicateEvaluationService.matchesPermanentPredicate(creature, restriction.exemptionPredicate(), context)) {
                        restricted[0] = true;
                    }
                } else if (effect instanceof AttackOrBlockRestrictionEffect restriction
                        && restriction.globallyCantAttackOrBlock() != null) {
                    FilterContext context = FilterContext.of(gameData)
                            .withSourceControllerId(playerId)
                            .withSourceCardId(permanent.getOriginalCard().getId());
                    if (predicateEvaluationService.matchesPermanentPredicate(creature, restriction.globallyCantAttackOrBlock(), context)) {
                        restricted[0] = true;
                    }
                }
            }
        });
        if (gameData.planechase != null) {
            UUID planarController = gameData.planechase.controllerId;
            for (var planar : gameData.planechase.faceUp) {
                FilterContext context = FilterContext.of(gameData)
                        .withSourceControllerId(planarController)
                        .withSourceCardId(planar.getCard().getId());
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof CreaturesCantAttackUnlessPredicateEffect restriction
                            && !predicateEvaluationService.matchesPermanentPredicate(
                            creature, restriction.exemptionPredicate(), context)) {
                        restricted[0] = true;
                    } else if (effect instanceof AttackOrBlockRestrictionEffect restriction
                            && restriction.globallyCantAttackOrBlock() != null
                            && predicateEvaluationService.matchesPermanentPredicate(
                            creature, restriction.globallyCantAttackOrBlock(), context)) {
                        restricted[0] = true;
                    }
                }
            }
        }
        return restricted[0];
    }

    /**
     * Returns true if the player is globally prevented from attacking (e.g. Angelic Arbiter:
     * "Each opponent who cast a spell this turn can't attack with creatures").
     */
    public boolean isPlayerPreventedFromAttacking(GameData gameData, UUID playerId) {
        int spellsCast = gameData.getSpellsCastThisTurnCount(playerId);
        if (spellsCast == 0) return false;

        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                if (perm.isFaceDown() || gameQueryService.hasLostAllAbilities(gameData, perm)) continue;
                for (CardEffect effect : staticEffects(gameData, perm)) {
                    if (effect instanceof OpponentsCantAttackIfCastSpellThisTurnEffect restriction
                            && SubjectResolutionService.namesPlayer(perm, pid, playerId, restriction.players())) {
                        return true;
                    }
                }
            }
        }
        if (gameData.planechase != null) {
            for (var planar : gameData.planechase.faceUp) {
                for (CardEffect effect : planar.getCard().getStaticEffects()) {
                    if (effect instanceof OpponentsCantAttackIfCastSpellThisTurnEffect restriction
                            && SubjectResolutionService.namesPlayer(
                                    null, gameData.planechase.controllerId, playerId, restriction.players())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code creature} can attack one of the players other than its controller ("attacks a player each combat
     * if able", CR 508.1d): any of them, not only the first other seat.
     */
    public boolean canAttackAPlayer(GameData gameData, Permanent creature, UUID creatureControllerId) {
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(creatureControllerId) && gameData.playerIds.contains(playerId))
                .anyMatch(playerId -> canAttackDefender(gameData, creature, playerId));
    }

    /**
     * Counts the "attacks each combat if able" requirements the given creature carries (CR 508.1d):
     * its {@link MustAttackEffect}s ({@link #mustAttackRequirements}) whose named attack target, if any, it can
     * attack, a granted "attacks a player each combat", the transient ones on it, and the other board-wide
     * and floating requirements matching it.
     * The count — not a boolean — is what lets a declaration be checked for satisfying as many
     * requirements as possible.
     */
    public int getMustAttackRequirementCount(GameData gameData, Permanent creature) {
        int[] count = {0};
        UUID creatureControllerId = gameData.findControllerOf(creature);

        List<CardEffect> grantedEffects = gameQueryService.computeStaticBonus(gameData, creature).grantedEffects();
        for (MustAttackEffect requirement : mustAttackRequirements(gameData, creature, grantedEffects)) {
            if (requirement.requiredAttackTargetId() == null
                    || canAttackRequiredTarget(gameData, creature, requirement.requiredAttackTargetId())) {
                count[0]++;
            }
        }
        if (grantedEffects.stream().anyMatch(MustAttackPlayerEffect.class::isInstance)
                && canAttackAPlayer(gameData, creature, creatureControllerId)) {
            count[0]++;
        }

        for (FloatingContinuousEffect requirement
                : gameData.floatingEffectsOnPermanent(creature.getId(), MustAttackIfAbleEffect.class)) {
            UUID defenderId = ((MustAttackIfAbleEffect) requirement.effect()).defenderId();
            if (defenderId == null || canAttackRequiredTarget(gameData, creature, defenderId)) {
                count[0]++;
            }
        }

        // Board-wide requirements with their own reach ("attack its controller", "attack the opponent with the most
        // life", goad). The source ids let the matcher be source-relative.
        gameData.forEachPermanent((playerId, permanent) -> {
            FilterContext matcherContext = FilterContext.of(gameData)
                    .withSourceCardId(permanent.getOriginalCard().getId())
                    .withSourceControllerId(playerId)
                    .withSourcePermanentId(permanent.getId());
            count[0] += (int) staticEffects(gameData, permanent).stream()
                    .filter(CombatAttackRequirementEffect.class::isInstance)
                    .map(CombatAttackRequirementEffect.class::cast)
                    .filter(e -> isCombatAttackRequirementApplicable(
                            gameData, creature, permanent, e, matcherContext))
                    .count();
        });

        Set<UUID> goadingPlayerIds = new HashSet<>();
        for (FloatingContinuousEffect floatingEffect : floatingAttackRequirements(gameData)) {
            if (floatingEffect.effect() instanceof CombatAttackRequirementEffect requirement
                    && floatingRequirementMatches(gameData, creature, floatingEffect, requirement)) {
                Permanent sourcePermanent = floatingEffect.sourcePermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, floatingEffect.sourcePermanentId());
                Set<UUID> requiredTargetIds = requirement.requiredAttackTargetIds(gameData, sourcePermanent);
                if (!requiredTargetIds.isEmpty() && !canAttackAnyRequiredTarget(gameData, creature, requiredTargetIds)) {
                    continue;
                }
                // CR 701.15d: a player goading a creature again creates no additional requirement.
                if (floatingEffect.effect() instanceof GoadStatusEffect goad && goad.makesGoaded()
                        && !goadingPlayerIds.add(goadingPlayerId(floatingEffect))) {
                    continue;
                }
                count[0]++;
            }
        }

        return count[0];
    }

    /**
     * The {@link MustAttackEffect} requirements that bind {@code creature}, one entry each (CR 508.1d): its own
     * printed ones (a {@link ConditionalEffect}-wrapped one while its condition holds, e.g. Marauding Maulhorn's
     * "unless you control …") and granted ones, those of Auras attached to it, the static sets of any permanent that
     * name it ("creatures you control", "Goblin creatures", a Curse's "creatures enchanted player controls"; a
     * face-down source or one that lost its printed abilities imposes nothing), and the floating ones on it or whose
     * set, judged from the floating effect's controller, names it. Whether a named attack target can be attacked is
     * left to the caller.
     */
    private List<MustAttackEffect> mustAttackRequirements(GameData gameData, Permanent creature,
                                                          List<CardEffect> grantedEffects) {
        return boundMustAttackRequirements(gameData, creature, grantedEffects).stream()
                .map(BoundMustAttack::requirement)
                .toList();
    }

    /**
     * A {@link MustAttackEffect} that binds a creature, with the player its "you" names: the controller of the static
     * ability or of the floating rule that imposes it, {@code null} for the creature's own or an Aura's requirement.
     */
    private record BoundMustAttack(MustAttackEffect requirement, UUID youId) {
    }

    /** {@link #mustAttackRequirements}, each with the player who imposes it. */
    private List<BoundMustAttack> boundMustAttackRequirements(GameData gameData, Permanent creature,
                                                               List<CardEffect> grantedEffects) {
        List<BoundMustAttack> requirements = new ArrayList<>();
        UUID selfControllerId = gameQueryService.findPermanentController(gameData, creature.getId());
        List<CardEffect> printedEffects = creature.isFaceDown()
                || gameQueryService.hasLostPrintedAbilities(gameData, creature)
                ? List.of() : staticEffects(gameData, creature);
        for (CardEffect effect : printedEffects) {
            if (effect instanceof MustAttackEffect mustAttack && mustAttack.subject() == null) {
                requirements.add(new BoundMustAttack(mustAttack, null));
            } else if (effect instanceof ConditionalEffect conditional
                    && conditional.wrapped() instanceof MustAttackEffect mustAttack
                    && mustAttack.subject() == null
                    && selfControllerId != null
                    && conditionEvaluationService.isMet(gameData, conditional.condition(),
                            ConditionContext.forPermanent(creature, selfControllerId))) {
                requirements.add(new BoundMustAttack(mustAttack, null));
            }
        }
        for (CardEffect effect : grantedEffects) {
            if (effect instanceof MustAttackEffect mustAttack && mustAttack.subject() == null) {
                requirements.add(new BoundMustAttack(mustAttack, null));
            }
        }

        UUID creatureControllerId = gameData.findControllerOf(creature);
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isAttached() && permanent.getAttachedTo().equals(creature.getId())) {
                for (CardEffect effect : staticEffects(gameData, permanent)) {
                    if (effect instanceof MustAttackEffect mustAttack && mustAttack.subject() == null) {
                        requirements.add(new BoundMustAttack(mustAttack, null));
                    }
                }
            }
            if (creatureControllerId == null || permanent.isFaceDown()) {
                return;
            }
            List<BoundMustAttack> imposed = new ArrayList<>();
            FilterContext filterContext = FilterContext.of(gameData)
                    .withSourceCardId(permanent.getOriginalCard().getId())
                    .withSourceControllerId(playerId)
                    .withSourcePermanentId(permanent.getId());
            for (CardEffect effect : gameQueryService.asTextChanged(gameData, permanent,
                    LayerSystemService.currentCard(gameData, permanent).getStaticEffects())) {
                if (effect instanceof MustAttackEffect mustAttack && mustAttack.subject() != null
                        && gameQueryService.staticSubjectNames(gameData, permanent, playerId, creatureControllerId,
                        creature, mustAttack.subject())
                        && filterMatches(creature, mustAttack, filterContext)) {
                    imposed.add(new BoundMustAttack(mustAttack, playerId));
                }
            }
            if (!imposed.isEmpty() && !gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
                requirements.addAll(imposed);
            }
        });

        for (FloatingContinuousEffect floatingEffect : floatingAttackRequirements(gameData)) {
            if (!(floatingEffect.effect() instanceof MustAttackEffect mustAttack)) {
                continue;
            }
            if (floatingEffect.affectedPermanentId() != null) {
                if (creature.getId().equals(floatingEffect.affectedPermanentId())) {
                    requirements.add(new BoundMustAttack(mustAttack, floatingEffect.controllerId()));
                }
                continue;
            }
            Permanent source = floatingEffect.sourcePermanentId() == null
                    ? null : gameQueryService.findPermanentById(gameData, floatingEffect.sourcePermanentId());
            if (mustAttack.subject() != null && creatureControllerId != null
                    && gameQueryService.staticSubjectNames(gameData, source, floatingEffect.controllerId(),
                    creatureControllerId, creature, mustAttack.subject())
                    && filterMatches(creature, mustAttack, FilterContext.of(gameData)
                    .withSourceControllerId(floatingEffect.controllerId())
                    .withSourcePermanentId(floatingEffect.sourcePermanentId()))) {
                requirements.add(new BoundMustAttack(mustAttack, floatingEffect.controllerId()));
            }
        }
        return requirements;
    }

    private boolean filterMatches(Permanent creature, MustAttackEffect requirement, FilterContext context) {
        return requirement.filter() == null
                || predicateEvaluationService.matchesPermanentPredicate(creature, requirement.filter(), context);
    }

    /**
     * Returns the number of attack requirements this creature can satisfy while attacking the
     * given target. Requirements without a specified target are satisfied by any legal target.
     */
    public int getMustAttackRequirementCount(GameData gameData, Permanent creature, UUID targetId) {
        int count = getMustAttackRequirementCount(gameData, creature);
        List<Set<UUID>> requiredTargetIds = getRequiredAttackTargetIds(gameData, creature);
        count -= requiredTargetIds.size();
        if (targetId != null) {
            count += (int) requiredTargetIds.stream().filter(targets -> targets.contains(targetId)).count();
        }
        return count;
    }

    /**
     * Returns the greatest number of attack requirements this creature can satisfy with one legal
     * attack target.
     */
    public int getMaximumMustAttackRequirementCount(GameData gameData, Permanent creature) {
        UUID controllerId = gameData.findControllerOf(creature);
        if (controllerId == null) {
            return 0;
        }
        int maximum = 0;
        for (UUID targetId : getValidAttackTargetIds(gameData, controllerId)) {
            maximum = Math.max(maximum, getMustAttackRequirementCount(gameData, creature, targetId));
        }
        return maximum;
    }

    /**
     * Returns, for each matching combat requirement that names specific attack targets, the legal ones among them
     * (attacking any one satisfies that requirement). A requirement is omitted when it is inactive or the creature
     * can attack none of its targets.
     */
    public List<Set<UUID>> getRequiredAttackTargetIds(GameData gameData, Permanent creature) {
        List<Set<UUID>> targetIds = new ArrayList<>();
        for (MustAttackEffect requirement : mustAttackRequirements(gameData, creature,
                gameQueryService.computeStaticBonus(gameData, creature).grantedEffects())) {
            UUID targetId = requirement.requiredAttackTargetId();
            if (targetId != null && canAttackRequiredTarget(gameData, creature, targetId)) {
                targetIds.add(Set.of(targetId));
            }
        }
        gameData.forEachPermanent((sourceControllerId, sourcePermanent) -> {
            FilterContext context = FilterContext.of(gameData)
                    .withSourceCardId(sourcePermanent.getOriginalCard().getId())
                    .withSourceControllerId(sourceControllerId)
                    .withSourcePermanentId(sourcePermanent.getId());
            for (CardEffect effect : staticEffects(gameData, sourcePermanent)) {
                if (!(effect instanceof CombatAttackRequirementEffect requirement)
                        || !isCombatAttackRequirementApplicable(
                        gameData, creature, sourcePermanent, requirement, context)) {
                    continue;
                }
                Set<UUID> legalTargets = legalRequiredTargets(gameData, creature,
                        requirement.requiredAttackTargetIds(gameData, sourcePermanent));
                if (!legalTargets.isEmpty()) {
                    targetIds.add(legalTargets);
                }
            }
        });
        for (FloatingContinuousEffect floatingEffect : floatingAttackRequirements(gameData)) {
            if (!(floatingEffect.effect() instanceof CombatAttackRequirementEffect requirement)
                    || (floatingEffect.affectedPermanentId() != null
                    && !creature.getId().equals(floatingEffect.affectedPermanentId()))
                    || !predicateEvaluationService.matchesPermanentPredicate(creature,
                    requirement.affectedPredicate(), FilterContext.of(gameData)
                            .withSourceControllerId(floatingEffect.controllerId())
                                .withSourcePermanentId(floatingEffect.sourcePermanentId()))) {
                continue;
            }
            Permanent sourcePermanent = floatingEffect.sourcePermanentId() == null
                    ? null : gameQueryService.findPermanentById(gameData, floatingEffect.sourcePermanentId());
            Set<UUID> legalTargets = legalRequiredTargets(gameData, creature,
                    requirement.requiredAttackTargetIds(gameData, sourcePermanent));
            if (!legalTargets.isEmpty()) {
                targetIds.add(legalTargets);
            }
        }
        // "Attacks [that player] this turn if able" (Alluring Siren, Dulcet Sirens): obeyed only by attacking that
        // player, so two of them naming different players are weighed against each other (CR 508.1d).
        for (FloatingContinuousEffect requirement
                : gameData.floatingEffectsOnPermanent(creature.getId(), MustAttackIfAbleEffect.class)) {
            UUID defenderId = ((MustAttackIfAbleEffect) requirement.effect()).defenderId();
            if (defenderId != null && canAttackRequiredTarget(gameData, creature, defenderId)) {
                targetIds.add(Set.of(defenderId));
            }
        }
        return targetIds;
    }

    private boolean isCombatAttackRequirementApplicable(GameData gameData, Permanent creature,
                                                         Permanent sourcePermanent,
                                                         CombatAttackRequirementEffect requirement,
                                                         FilterContext context) {
        if (sourcePermanent.isFaceDown()
                || gameQueryService.hasLostPrintedAbilities(gameData, sourcePermanent)
                || !requirement.isActive(gameData, sourcePermanent)
                || isExemptedByControlledPermanent(gameData, sourcePermanent, requirement, context)
                || !predicateEvaluationService.matchesPermanentPredicate(
                creature, requirement.affectedPredicate(), context)) {
            return false;
        }
        Set<UUID> requiredTargetIds = requirement.requiredAttackTargetIds(gameData, sourcePermanent);
        return requiredTargetIds.isEmpty() || canAttackAnyRequiredTarget(gameData, creature, requiredTargetIds);
    }

    private boolean canAttackAnyRequiredTarget(GameData gameData, Permanent creature, Set<UUID> targetIds) {
        return !legalRequiredTargets(gameData, creature, targetIds).isEmpty();
    }

    private Set<UUID> legalRequiredTargets(GameData gameData, Permanent creature, Set<UUID> targetIds) {
        Set<UUID> legal = new HashSet<>();
        for (UUID targetId : targetIds) {
            if (canAttackRequiredTarget(gameData, creature, targetId)) {
                legal.add(targetId);
            }
        }
        return legal;
    }

    private boolean isExemptedByControlledPermanent(GameData gameData, Permanent sourcePermanent,
                                                    CombatAttackRequirementEffect requirement,
                                                    FilterContext context) {
        PermanentPredicate exemption = requirement.exemptingControlledPermanent();
        if (exemption == null) {
            return false;
        }
        UUID controllerId = gameData.findControllerOf(sourcePermanent);
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        return battlefield != null && battlefield.stream().anyMatch(permanent ->
                predicateEvaluationService.matchesPermanentPredicate(permanent, exemption, context));
    }

        private boolean canAttackRequiredTarget(GameData gameData, Permanent creature, UUID targetId) {
        UUID creatureControllerId = gameData.findControllerOf(creature);
        return creatureControllerId != null
                && getValidAttackTargetIds(gameData, creatureControllerId).contains(targetId)
                && canAttackDefender(gameData, creature, targetId);
    }

    /**
     * Returns whether a matching goaded creature selected a target that is not an alternate legal
     * player. A planeswalker remains a legal fallback target when no alternate player can be
     * attacked.
     */
    public boolean mustAttackOtherPlayerIfAble(GameData gameData, Permanent creature, UUID targetId) {
        UUID creatureControllerId = gameData.findControllerOf(creature);
        if (creatureControllerId == null || targetId == null) {
            return false;
        }

        Set<UUID> validTargetIds = getValidAttackTargetIds(gameData, creatureControllerId);
        for (UUID sourceControllerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent sourcePermanent : battlefield) {
                FilterContext context = FilterContext.of(gameData)
                        .withSourceCardId(sourcePermanent.getOriginalCard().getId())
                        .withSourceControllerId(sourceControllerId);
                for (CardEffect effect : staticEffects(gameData, sourcePermanent)) {
                    if (!(effect instanceof CombatAttackRequirementEffect requirement)
                            || !requirement.requiresAttackAtOtherPlayerIfAble()
                            || !isCombatAttackRequirementApplicable(
                            gameData, creature, sourcePermanent, requirement, context)) {
                        continue;
                    }

                    boolean canAttackOtherPlayer = validTargetIds.stream()
                            .filter(gameData.playerIds::contains)
                            .filter(id -> !sourceControllerId.equals(id))
                            .anyMatch(id -> canAttackDefender(gameData, creature, id));
                    if (canAttackOtherPlayer
                            && (!gameData.playerIds.contains(targetId)
                            || targetId.equals(sourceControllerId))) {
                        return true;
                    }
                }
            }
        }
        for (FloatingContinuousEffect floatingEffect : floatingAttackRequirements(gameData)) {
            if (!(floatingEffect.effect() instanceof CombatAttackRequirementEffect requirement)
                    || !requirement.requiresAttackAtOtherPlayerIfAble()
                    || !floatingRequirementMatches(gameData, creature, floatingEffect, requirement)) {
                continue;
            }

            boolean canAttackOtherPlayer = validTargetIds.stream()
                    .filter(gameData.playerIds::contains)
                    .filter(id -> !id.equals(goadingPlayerId(floatingEffect)))
                    .anyMatch(id -> canAttackDefender(gameData, creature, id));
            if (canAttackOtherPlayer
                    && (!gameData.playerIds.contains(targetId)
                    || targetId.equals(goadingPlayerId(floatingEffect)))) {
                return true;
            }
        }

        final boolean[] mustAttackOtherPlayer = {false};
        gameData.forEachPermanent((sourceControllerId, sourcePermanent) -> {
            if (mustAttackOtherPlayer[0]) {
                return;
            }
            FilterContext context = FilterContext.of(gameData)
                    .withSourceCardId(sourcePermanent.getOriginalCard().getId())
                    .withSourceControllerId(sourceControllerId)
                    .withSourcePermanentId(sourcePermanent.getId());
            for (CardEffect effect : staticEffects(gameData, sourcePermanent)) {
                if (!(effect instanceof CombatAttackRequirementEffect requirement)
                        || !requirement.requiresAttackAtOtherPlayerIfAble()
                        || !isCombatAttackRequirementApplicable(
                        gameData, creature, sourcePermanent, requirement, context)) {
                    continue;
                }

                boolean canAttackOtherPlayer = validTargetIds.stream()
                        .filter(gameData.playerIds::contains)
                        .filter(id -> !id.equals(sourceControllerId))
                        .anyMatch(id -> canAttackDefender(gameData, creature, id));
                if (canAttackOtherPlayer
                        && (!gameData.playerIds.contains(targetId) || targetId.equals(sourceControllerId))) {
                    mustAttackOtherPlayer[0] = true;
                    return;
                }
            }
        });
        if (mustAttackOtherPlayer[0]) {
            return true;
        }
        // "... and attack a player other than you if able" without the goaded designation (Kardur, Doomscourge).
        for (BoundMustAttack bound : boundMustAttackRequirements(gameData, creature,
                gameQueryService.computeStaticBonus(gameData, creature).grantedEffects())) {
            UUID youId = bound.youId();
            if (!bound.requirement().playerOtherThanYouIfAble() || youId == null) {
                continue;
            }
            boolean canAttackOtherPlayer = validTargetIds.stream()
                    .filter(gameData.playerIds::contains)
                    .filter(id -> !id.equals(youId))
                    .anyMatch(id -> canAttackDefender(gameData, creature, id));
            if (canAttackOtherPlayer && (!gameData.playerIds.contains(targetId) || targetId.equals(youId))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The player whose attack requirement a floating effect imposes: the effect's controller (CR 701.15b: the
     * controller of the spell or ability that goaded the creature), also when its duration is measured from another
     * player ("for as long as they control it", Vislor Turlough).
     */
    private UUID goadingPlayerId(FloatingContinuousEffect floatingEffect) {
        return floatingEffect.controllerId();
    }

    private List<FloatingContinuousEffect> floatingAttackRequirements(GameData gameData) {
        synchronized (gameData.floatingEffects) {
            return List.copyOf(gameData.floatingEffects);
        }
    }

    private boolean floatingRequirementMatches(GameData gameData, Permanent creature,
                                               FloatingContinuousEffect floatingEffect,
                                               CombatAttackRequirementEffect requirement) {
        if (floatingEffect.affectedPermanentId() != null) {
            return creature.getId().equals(floatingEffect.affectedPermanentId());
        }
        return predicateEvaluationService.matchesPermanentPredicate(creature,
                requirement.affectedPredicate(), FilterContext.of(gameData)
                        .withSourceControllerId(floatingEffect.controllerId())
                                .withSourcePermanentId(floatingEffect.sourcePermanentId()));
    }

    /**
     * Builds the list of available attack targets (CR 508.1c): the defending player, their
     * planeswalkers, and battles the active player is allowed to attack (not the protector).
     */
    public List<CombatAttackTarget> buildAvailableTargets(GameData gameData, UUID activePlayerId) {
        UUID defenderId = gameQueryService.getOpponentId(gameData, activePlayerId);
        List<CombatAttackTarget> targets = new ArrayList<>();
        targets.add(new CombatAttackTarget(
                defenderId, gameData.playerIdToName.get(defenderId), true));
        List<Permanent> defBf = gameData.playerBattlefields.get(defenderId);
        if (defBf != null) {
            for (Permanent p : defBf) {
                if (p.getCard().hasType(CardType.PLANESWALKER)) {
                    if (!isAttackTargetRestricted(gameData, p)) {
                        targets.add(new CombatAttackTarget(
                                p.getId(), FaceDownVisibility.ref(gameData, p).renderPublic(), false));
                    }
                } else if (p.getCard().hasType(CardType.BATTLE)
                        && !activePlayerId.equals(p.getProtectorPlayerId())) {
                    targets.add(new CombatAttackTarget(
                            p.getId(), FaceDownVisibility.ref(gameData, p).renderPublic(), false));
                }
            }
        }
        // Sieges sit on the controller's battlefield; the controller (and non-protectors) may attack them.
        List<Permanent> ownBf = gameData.playerBattlefields.get(activePlayerId);
        if (ownBf != null) {
            for (Permanent p : ownBf) {
                if (p.getCard().hasType(CardType.BATTLE)
                        && !activePlayerId.equals(p.getProtectorPlayerId())) {
                    targets.add(new CombatAttackTarget(
                            p.getId(), FaceDownVisibility.ref(gameData, p).renderPublic(), false));
                }
            }
        }
        return targets;
    }

    /**
     * The ids {@link #buildAvailableTargets} offers: the defending player plus the attackable
     * planeswalkers and battles, for validating a declared attack target. Kept as its own scan
     * rather than mapping the target list, because a {@link CombatAttackTarget} also carries a
     * display name and rejects a null one — legality must not depend on a permanent being nameable.
     */
    public Set<UUID> getValidAttackTargetIds(GameData gameData, UUID activePlayerId) {
        return validAttackTargetIds(gameData, activePlayerId, false);
    }

    /**
     * Attack targets a reselection effect (Misleading Signpost) may choose. Reselecting ignores all
     * requirements, restrictions and costs associated with attacking, so a planeswalker that "can't be
     * attacked" while attached to a creature (The Aetherspark) is still a legal choice.
     */
    public Set<UUID> getValidReselectionTargetIds(GameData gameData, UUID attackerControllerId) {
        return validAttackTargetIds(gameData, attackerControllerId, true);
    }

    private Set<UUID> validAttackTargetIds(GameData gameData, UUID activePlayerId, boolean ignoreRestrictions) {
        return gameQueryService.withQueryScope(gameData,
                () -> collectValidAttackTargetIds(gameData, activePlayerId, ignoreRestrictions));
    }

    private Set<UUID> collectValidAttackTargetIds(GameData gameData, UUID activePlayerId, boolean ignoreRestrictions) {
        Set<UUID> validIds = new HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(activePlayerId)) {
                validIds.add(playerId);
            }
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (!playerId.equals(activePlayerId) && gameQueryService.isPlaneswalker(gameData, permanent)
                        && (ignoreRestrictions || !isAttackTargetRestricted(gameData, permanent))) {
                    validIds.add(permanent.getId());
                } else if (permanent.getProtectorPlayerId() != null
                        && !activePlayerId.equals(permanent.getProtectorPlayerId())
                        && gameQueryService.isBattle(gameData, permanent)) {
                    validIds.add(permanent.getId());
                }
            }
        }
        return validIds;
    }
    /**
     * Whether a {@link CantAttackCardOwnerEffect} keeps {@code attacker} from attacking {@code targetId} (CR 508.1c):
     * the creature's own active static abilities and those granted to it ({@code source()}: "can't attack its owner",
     * "can't attack its controller"), and the active static abilities of the Auras and Equipment attached to it
     * ({@code attachedCreature()}: "enchanted creature can't attack you"). The restricted players are judged for the
     * ability's source; a planeswalker target is restricted through its controller when the ability says so, a battle
     * never.
     */
    private boolean isRestrictedFromAttackingTarget(GameData gameData, Permanent attacker, UUID targetId,
                                                    Permanent targetPermanent) {
        boolean targetIsPlayer = gameData.playerIds.contains(targetId);
        UUID judgedPlayerId;
        if (targetIsPlayer) {
            judgedPlayerId = targetId;
        } else if (targetPermanent != null && gameQueryService.isPlaneswalker(gameData, targetPermanent)) {
            judgedPlayerId = gameQueryService.findPermanentController(gameData, targetPermanent.getId());
        } else {
            return false;
        }
        UUID attackerControllerId = gameQueryService.findPermanentController(gameData, attacker.getId());
        List<CardEffect> ownAbilities = new ArrayList<>();
        if (!gameData.removesOwnStaticAbility(attacker.getId(), CantAttackCardOwnerEffect.class)) {
            ownAbilities.addAll(gameQueryService.getActiveStaticEffects(gameData, attacker));
        }
        ownAbilities.addAll(gameQueryService.getGrantedEffects(gameData, attacker));
        for (CardEffect effect : ownAbilities) {
            if (effect instanceof CantAttackCardOwnerEffect restriction && !restriction.restrictsAttachedCreature()
                    && restrictsAttackOn(gameData, attacker, attackerControllerId, restriction, targetIsPlayer,
                    judgedPlayerId)) {
                return true;
            }
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Permanent source : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (!source.isAttached() || !attacker.getId().equals(source.getAttachedTo())
                        || gameData.ignoresEffectOf(source.getId(), IgnoreSourceAuraEffectsUntilEndOfTurnEffect.class,
                        attackerControllerId)) {
                    continue;
                }
                for (CardEffect effect : gameQueryService.getActiveStaticEffects(gameData, source, playerId)) {
                    if (effect instanceof CantAttackCardOwnerEffect restriction
                            && restriction.restrictsAttachedCreature()
                            && restrictsAttackOn(gameData, source, playerId, restriction, targetIsPlayer,
                            judgedPlayerId)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean restrictsAttackOn(GameData gameData, Permanent source, UUID sourceControllerId,
                                             CantAttackCardOwnerEffect restriction, boolean targetIsPlayer,
                                             UUID judgedPlayerId) {
        return (targetIsPlayer || restriction.includePlaneswalkers())
                && SubjectResolutionService.namesPlayer(gameData, source, sourceControllerId, judgedPlayerId,
                restriction.players());
    }

    /** The static effects of {@code permanent}'s card as its text now reads (CR 612.1). */
    private List<CardEffect> staticEffects(GameData gameData, Permanent permanent) {
        return gameQueryService.asTextChanged(gameData, permanent, permanent.getCard().getStaticEffects());
    }
}
