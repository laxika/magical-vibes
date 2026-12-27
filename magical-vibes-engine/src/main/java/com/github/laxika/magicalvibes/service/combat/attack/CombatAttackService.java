package com.github.laxika.magicalvibes.service.combat.attack;

import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DeclarationReplacementEffect;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CombatAttackTarget;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.rules.AttackEvent;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ConjureCardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyRemoveKeywordEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.model.effect.ExertAsItAttacksEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SkipNextUntapEffect;
import com.github.laxika.magicalvibes.model.effect.CanOnlyAttackAloneEffect;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockAloneEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesWithCounterAttackTogetherEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsMustAttackControllerEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.TrainEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.combat.CombatCompanionRestrictions;
import com.github.laxika.magicalvibes.service.combat.CombatHelper;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.combat.CombatTriggerService;
import com.github.laxika.magicalvibes.service.combat.MaxGainFlow;
import com.github.laxika.magicalvibes.service.effect.CombatCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectConditionResolver;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.*;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Handles declare-attackers step: computing legal attackers, enforcing attack requirements
 * (CR 508.1d), attack tax payment, tapping, and collecting ON_ATTACK triggers.
 *
 * <p>Whether any single creature may attack, and which targets it may be declared against, is
 * {@link AttackLegalityService}'s to answer; what stays here is everything that needs the
 * declaration as a whole — the group restrictions ("can't attack alone", banding), the costs, and
 * the state changes and triggers a legal declaration produces.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CombatAttackService {

    /** Decayed's triggered ability: "When this creature attacks, sacrifice it at end of combat" (CR 702.147a). */
    private static final TriggeredAbility DECAYED_ABILITY = new TriggeredAbility(Triggers.attacks(),
            RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endOfCombat(),
                    SacrificeSelfEffect.ofTriggeringPermanent()));

    /** Battle cry: "Whenever this creature attacks, each other attacking creature gets +1/+0" (CR 702.91a). */
    private static final TriggeredAbility BATTLE_CRY_ABILITY = new TriggeredAbility(Triggers.attacks(),
            BoostEffect.creaturesYouControl(1, 0, new PermanentAllOfPredicate(List.of(
                    new PermanentIsAttackingPredicate(),
                    new PermanentNotPredicate(new PermanentIsSourceCardPredicate())))));

    /**
     * Dethrone: "Whenever this creature attacks the player with the most life or tied for most life, put a +1/+1
     * counter on this creature" (CR 702.105a); its collector judges the attacked player.
     */
    private static final TriggeredAbility DETHRONE_ABILITY = new TriggeredAbility(Triggers.attacks(),
            PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));

    /**
     * Training: "Whenever this creature and at least one other creature with power greater than this creature's power
     * attack, put a +1/+1 counter on this creature" (CR 702.149a); its collector judges the other attacker.
     */
    private static final TriggeredAbility TRAINING_ABILITY = new TriggeredAbility(Triggers.attacks(), new TrainEffect());

    /**
     * Enlist's triggered ability: "When you do, this creature gets +X/+0 until end of turn, where X is the tapped
     * creature's power" (CR 702.154a).
     */
    private static final TriggeredAbility ENLIST_ABILITY = new TriggeredAbility(Triggers.enlists(),
            BoostEffect.self(new ChosenPermanentPower(), new Fixed(0)));

    /**
     * An exalted a static ability grants: "Whenever a creature you control attacks alone, that creature gets +1/+1
     * until end of turn" (CR 702.83a); its collector judges that the creature attacks alone.
     */
    private static final TriggeredAbility GRANTED_EXALTED_ABILITY = new TriggeredAbility(
            Triggers.creatureYouControlAttacks(), BoostEffect.target(1, 1));

    private final GameQueryService gameQueryService;
    private final AttackLegalityService attackLegalityService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final GameLogService gameLogService;
    private final CastingCostService castingCostService;
    private final CombatTriggerService combatTriggerService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PlayerInputService playerInputService;
    private final CombatCostPaymentService combatCostPaymentService;
    private final GraveyardTargetingService graveyardTargetingService;
    private final com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;
    private final StaticEffectConditionResolver staticEffectConditionResolver;
    private final CardCatalog cardCatalog;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final CombatCompanionRestrictions combatCompanionRestrictions;

    @Autowired @Lazy
    private com.github.laxika.magicalvibes.service.trigger.pipeline.AttackTriggers attackTriggers;
    @Autowired @Lazy
    private LifeSupport lifeSupport;

    @Autowired @Lazy
    private ManaSpendRules manaSpendRules;

    @Autowired @Lazy
    private DepartureService departureService;

    private record AttackerDeclarationPrompt(List<Integer> attackableIndices,
                                             List<Integer> mustAttackIndices,
                                             List<CombatAttackTarget> availableTargets,
                                             int taxPerCreature,
                                             boolean mustAttackWithAtLeastOne) {
    }

    /**
     * One "whenever you attack" ability of {@code permanent} that a declaration may trigger, with the attackers of
     * the band it triggers for (EACH_BAND), or {@code null} for all the declared attackers.
     */
    /**
     * Returns the battlefield indices of creatures the given player can legally declare as
     * attackers against at least one available attack target.
     */
    public List<Integer> getAttackableCreatureIndices(GameData gameData, UUID playerId) {
        return gameQueryService.withQueryScope(gameData,
                () -> getAttackableCreatureIndicesUnscoped(gameData, playerId));
    }

    private List<Integer> getAttackableCreatureIndicesUnscoped(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return List.of();
        if (attackLegalityService.isPlayerPreventedFromAttacking(gameData, playerId)) return List.of();
        Set<UUID> validAttackTargetIds = attackLegalityService.getValidAttackTargetIds(gameData, playerId);
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            Permanent p = battlefield.get(i);
            if (attackLegalityService.canAttack(gameData, p, playerId)
                    && combatCostPaymentService.canPayAttackCost(gameData, p)
                    && canAttackAnyTarget(gameData, p, validAttackTargetIds)) {
                indices.add(i);
            }
        }
        // CR 508.1c: if only one creature can attack and it has "can't attack alone", remove it
        if (indices.size() == 1) {
            Permanent sole = battlefield.get(indices.getFirst());
            if (hasCantAttackOrBlockAlone(gameData, sole)) {
                return List.of();
            }
        }
        return indices;
    }

    private boolean canAttackAnyTarget(GameData gameData, Permanent attacker, Set<UUID> validAttackTargetIds) {
        return validAttackTargetIds.stream()
                .anyMatch(targetId -> attackLegalityService.canAttackDefender(gameData, attacker, targetId));
    }

    /**
     * Whether this creature may be declared only as the sole attacker, either from its own
     * static ability, while it has it (a face-down creature, or one that lost its abilities, has
     * not), or from an attached Aura's restriction on it (Errantry).
     */
    private boolean canOnlyAttackAlone(GameData gameData, Permanent creature) {
        boolean selfRestricted = gameQueryService.hasActiveStaticEffectIncludingGranted(gameData, creature,
                CanOnlyAttackAloneEffect.class);
        return selfRestricted || gameQueryService.hasAttachedPermanentRestriction(gameData, creature,
                CanOnlyAttackAloneEffect.class::isInstance);
    }

    /**
     * Returns the attackable creatures with an "attacks if able" requirement that attack in a declaration obeying the
     * most requirements possible without disobeying a restriction or paying a cost to attack (CR 508.1d). When the
     * restrictions let only some of them attack, these are one such choice.
     */
    public List<Integer> getMustAttackIndices(GameData gameData, UUID playerId, List<Integer> attackableIndices) {
        return new ArrayList<>(getRequiredAttackTargets(gameData, playerId, attackableIndices).keySet());
    }

    /**
     * Returns what each creature of {@link #getMustAttackIndices} attacks in that declaration obeying the most attack
     * requirements possible (CR 508.1d), keyed by battlefield index in index order. A requirement can name what the
     * creature attacks ("attack Gideon Jura if able"), so attacking the defending player instead may obey none of
     * them.
     */
    public Map<Integer, UUID> getRequiredAttackTargets(GameData gameData, UUID playerId,
                                                       List<Integer> attackableIndices) {
        return gameQueryService.withQueryScope(gameData, () -> {
            AttackRequirements requirements = new AttackRequirements(gameData, playerId, attackableIndices);
            return requirements.namedCreatures(requirements.leastAttack());
        });
    }

    private boolean hasUnmetAttackRestriction(GameData gameData, List<Permanent> battlefield,
                                               List<Integer> attackerIndices, int attackerIndex) {
        Permanent attacker = battlefield.get(attackerIndex);
        if (attackerIndices.size() == 1 && hasCantAttackOrBlockAlone(gameData, attacker)) {
            return true;
        }
        if (attackerIndices.size() > 1 && canOnlyAttackAlone(gameData, attacker)) {
            return true;
        }
        return combatCompanionRestrictions.firstUnmet(gameData, attacker, true,
                attackerIndices.stream().map(battlefield::get).toList()) != null;
    }

    /**
     * Whether declaring {@code attackers} (battlefield index to what each attacks) would pass this step's attack
     * restrictions and requirements (CR 508.1c, 508.1d), judged as {@link #declareAttackers} judges them but without
     * declaring anything; of the costs to attack only the non-mana ones are judged. For a caller weighing several
     * declarations before it makes one. Judging only reads the game, so all of it runs in one query scope.
     */
    public boolean obeysRestrictionsAndRequirements(GameData gameData, Map<Integer, UUID> attackers) {
        return gameQueryService.withQueryScope(gameData, () -> {
            AttackRequirements requirements = new AttackRequirements(gameData, gameData.activePlayerId,
                    getAttackableCreatureIndicesUnscoped(gameData, gameData.activePlayerId));
            return requirements.allows(attackers) && requirements.betterThan(attackers, true).isEmpty();
        });
    }

    /**
     * {@code attackers} when {@link #obeysRestrictionsAndRequirements} accepts them, else a declaration it accepts that
     * is close to them, keeping as many and adding as few as it can. An attacker with a cost to attack isn't added. For
     * a caller that builds its declaration before it makes it (the AI).
     */
    public Map<Integer, UUID> requirementObeyingDeclaration(GameData gameData, Map<Integer, UUID> attackers) {
        return gameQueryService.withQueryScope(gameData, () -> {
            AttackRequirements requirements = new AttackRequirements(gameData, gameData.activePlayerId,
                    getAttackableCreatureIndicesUnscoped(gameData, gameData.activePlayerId));
            return requirements.accepted(attackers, requirements.allows(attackers));
        });
    }

    /**
     * Adds creatures to the set of creatures that could have attacked this turn, accumulated across
     * every declaration of attackers this turn so that a creature able to attack in an earlier
     * combat stays recorded after it becomes unable to attack later.
     */
    private void recordCreaturesAbleToAttackThisTurn(GameData gameData, UUID playerId, Set<UUID> creatureIds) {
        Set<UUID> merged = new HashSet<>(gameData.turnRecords.creaturesAbleToAttackAtDeclareAttackers
                .getOrDefault(playerId, Set.of()));
        merged.addAll(creatureIds);
        gameData.turnRecords.creaturesAbleToAttackAtDeclareAttackers.put(playerId, merged);
    }

    /**
     * Initiates the declare-attackers step. Sends available attackers to the active player.
     * If no creatures can attack, the step is skipped.
     */
    public void handleDeclareAttackersStep(GameData gameData) {
        AttackerDeclarationPrompt prompt = gameQueryService.withQueryScope(gameData, () -> {
            UUID activeId = gameData.activePlayerId;
            List<Integer> attackable = getAttackableCreatureIndicesUnscoped(gameData, activeId);

            if (attackable.isEmpty()) {
                return new AttackerDeclarationPrompt(List.of(), List.of(), List.of(), 0, false);
            }

            AttackRequirements requirements = new AttackRequirements(gameData, activeId, attackable);
            Map<Integer, UUID> leastAttack = requirements.leastAttack();
            List<Integer> mustAttack = new ArrayList<>(requirements.namedCreatures(leastAttack).keySet());
            List<CombatAttackTarget> availableTargets =
                    attackLegalityService.buildAvailableTargets(gameData, activeId);
            int taxPerCreature = castingCostService.getAttackPaymentPerCreature(gameData, activeId);
            boolean mustAttackWithAtLeastOne = requirements.asksForAnAttacker(leastAttack);
            return new AttackerDeclarationPrompt(
                    attackable, mustAttack, availableTargets, taxPerCreature, mustAttackWithAtLeastOne);
        });

        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(gameData.activePlayerId, List.of());
        Set<UUID> ableToAttack = prompt.attackableIndices().stream()
                .filter(index -> index >= 0 && index < battlefield.size())
                .map(index -> battlefield.get(index).getId())
                .collect(Collectors.toSet());
        recordCreaturesAbleToAttackThisTurn(gameData, gameData.activePlayerId, ableToAttack);

        if (prompt.attackableIndices().isEmpty()) {
            UUID activeId = gameData.activePlayerId;
            String playerName = gameData.playerIdToName.get(activeId);
            log.info("Game {} - {} has no creatures that can attack, skipping combat", gameData.id, playerName);
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.AttackerDeclaration(
                gameData.activePlayerId, prompt.attackableIndices(), prompt.mustAttackIndices(),
                prompt.availableTargets(), prompt.taxPerCreature(), prompt.mustAttackWithAtLeastOne(),
                attackerDeclarationChooser(gameData, gameData.activePlayerId)));
    }

    /**
     * Whether the proposed attack costs mana, so that its player gets to activate mana abilities (CR 508.1i). Asked before
     * the attack is validated, so an index or a target that isn't legal costs nothing.
     */
    private boolean attackCostsMana(GameData gameData, UUID playerId, List<Permanent> battlefield,
                                    List<Integer> attackerIndices, Map<Integer, UUID> attackTargets) {
        Set<UUID> validTargetIds = attackLegalityService.getValidAttackTargetIds(gameData, playerId);
        return attackerIndices.stream().filter(index -> index >= 0 && index < battlefield.size()).anyMatch(index -> {
            Permanent attacker = battlefield.get(index);
            UUID chosenTargetId = attackTargets == null ? null : attackTargets.get(index);
            UUID targetId = chosenTargetId == null ? gameQueryService.getOpponentId(gameData, playerId) : chosenTargetId;
            return gameQueryService.getCreatureAttackTax(gameData, attacker) > 0
                    || validTargetIds.contains(targetId)
                    && (castingCostService.getAttackPaymentPerCreature(gameData, playerId, targetId, attacker) > 0
                    || !castingCostService.getPhyrexianAttackPaymentsPerCreature(gameData, playerId, targetId).isEmpty());
        });
    }

    /**
     * Validates and processes a player's attacker declaration.
     */
    public CombatResult declareAttackers(GameData gameData, Player player, List<Integer> attackerIndices, Map<Integer, UUID> attackTargets) {
        return declareAttackers(gameData, player, attackerIndices, attackTargets, null);
    }

    /**
     * CR 508.1j and CR 616.1: once an attack declaration's costs are validated and before any is paid, asks the death
     * replacement questions of the Lich's Duel Mastery that paying {@code lifePayment} life would sacrifice instead
     * (paying life is losing it, CR 119.4). When one is asked, nothing is declared and {@code replay} is stored; the
     * declaration is made again once every answer is in ({@link #completeAttackAfterLifeCostAnswers}), and the life
     * payment's sacrifice consumes the answers.
     *
     * @return {@code true} when the declaration stopped to ask
     */
    private boolean askAttackLifeCostFirst(GameData gameData, UUID playerId, int lifePayment,
                                           GameData.AttackDeclarationReplay replay) {
        DepartureIntent sacrifice = lifePayment > 0
                ? lifeSupport.lifeLossSacrifice(gameData, playerId, lifePayment) : null;
        if (sacrifice == null || !departureService.askBeforePayment(gameData, DepartureBatch.of(List.of(sacrifice)))) {
            return false;
        }
        gameData.pendingDeathReplacementChoiceReplay = replay;
        return true;
    }

    /**
     * Declares again the attack {@link #askAttackLifeCostFirst} stopped, once every death replacement it asked about
     * is chosen: its declaration prompt is active again and answered with the same attackers.
     */
    public void completeAttackAfterLifeCostAnswers(GameData gameData, GameData.AttackDeclarationReplay replay) {
        interactionHandlerRegistry.begin(gameData, replay.declaration());
        if (!interactionHandlerRegistry.dispatchAnswer(gameData, replay.player(),
                new InteractionAnswer.AttackersDeclared(replay.attackerIndices(), replay.attackTargets(),
                        replay.bands()))) {
            throw new IllegalStateException("The attacker declaration could not be made again");
        }
    }

    /**
     * Validates and processes a player's attacker declaration, including any attacking bands
     * (CR 702.22): each entry of {@code bands} is the set of attacker indices grouped into one band.
     */
    public CombatResult declareAttackers(GameData gameData, Player player, List<Integer> attackerIndices,
                                         Map<Integer, UUID> attackTargets, List<List<Integer>> bands) {
        if (gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class) == null) {
            throw new IllegalStateException("Not awaiting attacker declaration");
        }
        PendingInteraction.AttackerDeclaration pending =
                gameData.interaction.activeInteraction(PendingInteraction.AttackerDeclaration.class);
        if (!player.getId().equals(pending.decidingPlayerId())) {
            throw new IllegalStateException(pending.choosingForOpponent()
                    ? "Only the player choosing attackers can declare attackers"
                    : "Only the active player can declare attackers");
        }

        UUID playerId = gameData.activePlayerId;
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        gameData.combatRecords.declarationCostsMana = attackCostsMana(gameData, playerId, battlefield, attackerIndices, attackTargets);
        List<Integer> attackable = getAttackableCreatureIndices(gameData, playerId);

        // CR 508.1c: a lone creature with "can't attack alone" is removed from the attackable set, so its
        // restriction is reported here rather than as an invalid index
        if (attackerIndices.size() == 1 && attackerIndices.getFirst() >= 0
                && attackerIndices.getFirst() < battlefield.size()) {
            validateCantAttackAlone(gameData, battlefield, attackerIndices);
        }

        // Validate indices
        Set<Integer> uniqueIndices = new HashSet<>(attackerIndices);
        if (uniqueIndices.size() != attackerIndices.size()) {
            throw new IllegalStateException("Duplicate attacker indices");
        }
        for (int idx : attackerIndices) {
            if (!attackable.contains(idx)) {
                throw new IllegalStateException("Invalid attacker index: " + idx);
            }
        }

        // CR 508.1c: validate "can't attack alone" — if any declared attacker has this restriction,
        // there must be at least 2 total attackers
        validateCantAttackAlone(gameData, battlefield, attackerIndices);

        // Errantry: "can only attack alone" — an enchanted attacker with this restriction
        // may only be declared if it is the sole attacker
        validateCanOnlyAttackAlone(gameData, battlefield, attackerIndices);

        // "can't attack unless at least N other [creatures matching a filter] also attack" (Okk, Orcish Conscripts)
        validateCompanionsAlsoAttack(gameData, battlefield, attackerIndices);

        // CR 508.1d: the declaration obeys as many attack requirements as it could
        GameActionException.throwIfPresent(checkAttackRequirements(gameData, playerId, attackable, attackerIndices,
                attackTargets));

        // Empty declaration is always valid — no tax or target validation needed
        recordCreaturesAbleToAttackThisTurn(gameData, playerId, attackable.stream()
                .map(battlefield::get)
                .map(Permanent::getId)
                .collect(Collectors.toSet()));

        if (attackerIndices.isEmpty()) {
            gameData.interaction.clearAwaitingInput();
            log.info("Game {} - {} declares no attackers", gameData.id, player.getUsername());
            gameLogService.append(gameData, GameLog.text(player.getUsername() + " declares no attackers."));
            return CombatResult.AUTO_PASS_ONLY;
        }

        List<Permanent> selectedAttackers = attackerIndices.stream().map(battlefield::get).toList();
        combatCostPaymentService.validateAttackCosts(gameData, playerId, selectedAttackers);

        UUID defenderId = gameQueryService.getOpponentId(gameData, playerId);
        Set<UUID> validTargetIds = attackLegalityService.getValidAttackTargetIds(gameData, playerId);
        Map<Integer, UUID> resolvedTargets = new HashMap<>();
        for (int idx : attackerIndices) {
            UUID targetId = attackTargets != null ? attackTargets.get(idx) : null;
            if (targetId == null) {
                targetId = defenderId;
            }
            if (!validTargetIds.contains(targetId)) {
                throw new IllegalStateException("Invalid attack target for attacker at index " + idx);
            }
            if (pending.choosingForOpponent() && !targetId.equals(defenderId)) {
                throw new IllegalStateException("Only the active player can choose what an attacker attacks");
            }
            // A requirement to attack a player, a specific one (Alluring Siren) or one other than the player who
            // goaded the creature, is weighed with the others by the requirement count (CR 508.1d,
            // checkAttackRequirements).
            Permanent attacker = battlefield.get(idx);
            // Defender-scoped restriction (e.g. Form of the Dragon — "Creatures without flying can't attack you"):
            // the attacked player controls a permanent that forbids attackers not matching its exemption predicate.
            if (!attackLegalityService.canAttackDefender(gameData, attacker, targetId)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, attacker),
                        " can't attack that player"));
            }
            resolvedTargets.put(idx, targetId);
        }

        GameActionException.throwIfPresent(
                CombatHelper.checkCommandZoneAttackCount(gameData, playerId, attackerIndices.size()));
        GameActionException.throwIfPresent(CombatHelper.checkMaximumAttackers(gameData, attackerIndices, resolvedTargets,
                gameQueryService));

        // Validate attack tax (e.g. Windborn Muse / Ghostly Prison — uniform per-attacker tax from the
        // defender's side; plus per-attacker taxes scoped to a single creature: aura taxes like Brainwash
        // {3}, and self AttackCostEffect taxes like Phyrexian Marauder {1} per +1/+1 counter)
        int selfTaxTotal = 0;
        Map<UUID, Integer> defenderTaxByTaxingPlayer = new LinkedHashMap<>();
        int totalTax = 0;
        int attackLifeTaxTotal = 0;
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            int defenderTax = castingCostService.getAttackPaymentPerCreature(
                    gameData, playerId, resolvedTargets.get(idx), attacker);
            if (defenderTax > 0) {
                // The attacked player's (or the attacked battle's protector's) objects impose it (CR 508.1h).
                defenderTaxByTaxingPlayer.merge(
                        gameQueryService.defendingPlayerOfAttackTarget(gameData, resolvedTargets.get(idx)),
                        defenderTax, Integer::sum);
            }
            totalTax += defenderTax;
            selfTaxTotal += gameQueryService.getCreatureAttackTax(gameData, attacker);
            attackLifeTaxTotal += castingCostService.getAttackLifePaymentPerCreature(
                    gameData, playerId, resolvedTargets.get(idx), attacker);
        }
        totalTax += selfTaxTotal;
        // Phyrexian attack taxes (e.g. Norn's Annex) are the attacked player's: each attacker pays the symbols of
        // the player it attacks (or whose planeswalker it attacks), never of a battle's protector.
        Map<UUID, List<ManaColor>> phyrexianPaymentsByDefender = new LinkedHashMap<>();
        for (int idx : attackerIndices) {
            UUID targetId = resolvedTargets.get(idx);
            List<ManaColor> payments = castingCostService.getPhyrexianAttackPaymentsPerCreature(
                    gameData, playerId, targetId);
            if (!payments.isEmpty()) {
                UUID attackedPlayerId = gameData.playerIds.contains(targetId) ? targetId
                        : gameQueryService.findPermanentController(gameData, targetId);
                phyrexianPaymentsByDefender.computeIfAbsent(attackedPlayerId, ignored -> new ArrayList<>())
                        .addAll(payments);
            }
        }
        List<ManaColor> phyrexianPayments = phyrexianPaymentsByDefender.values().stream()
                .flatMap(List::stream).toList();
        if (totalTax > 0 && !canPayCombatMana(gameData, playerId, gameData.playerManaPools.get(playerId), totalTax)) {
            throw new IllegalStateException("Not enough mana to pay attack tax (" + totalTax + " required)");
        }

        // Validate the Phyrexian portion before paying any attack costs. Costs must be
        // validated atomically: if the declaration cannot pay the required life, none of
        // its generic mana or life may already have been spent (CR 508.1j / 119.4).
        int phyrexianLifeCost = 0;
        if (!phyrexianPayments.isEmpty()) {
            ManaPool simulatedPool = new ManaPool(gameData.playerManaPools.get(playerId));
            phyrexianLifeCost = 2 * payCombatMana(gameData, playerId, simulatedPool, totalTax,
                    phyrexianPaymentsByDefender).values().stream().mapToInt(Integer::intValue).sum();
            // A player who can't lose life can't pay life (CR 119.8).
            if (phyrexianLifeCost > 0 && !gameQueryService.canPlayerLoseLife(gameData, playerId)) {
                throw new IllegalStateException("Can't lose life to pay Phyrexian attack tax");
            }
            int currentLife = gameData.playerLifeTotals.getOrDefault(playerId, 0);
            if (currentLife < phyrexianLifeCost) {
                throw new IllegalStateException("Not enough life to pay Phyrexian attack tax ("
                        + phyrexianLifeCost + " required)");
            }
        }
        if (attackLifeTaxTotal > 0) {
            if (!gameQueryService.canPlayerLoseLife(gameData, playerId)) {
                throw new IllegalStateException("Can't lose life to pay attack life cost");
            }
            int currentLife = gameData.playerLifeTotals.getOrDefault(playerId, 0);
            if (currentLife < attackLifeTaxTotal) {
                throw new IllegalStateException("Not enough life to pay attack life cost ("
                        + attackLifeTaxTotal + " required)");
            }
        }

        // Validate attacking bands (CR 702.22c/d): ordinary bands need >=1 creature with banding
        // and <=1 without, while a "bands with other" band needs matching named creatures and at
        // least one creature with that ability. All members must attack the same target.
        List<Set<Integer>> validatedBands = validateBands(gameData, battlefield, uniqueIndices, resolvedTargets, bands);

        // --- All validation passed — commit state changes ---
        gameData.interaction.clearAwaitingInput();
        if (askAttackLifeCostFirst(gameData, playerId, phyrexianLifeCost + attackLifeTaxTotal,
                new GameData.AttackDeclarationReplay(player, pending, List.copyOf(attackerIndices),
                        attackTargets == null ? null : new HashMap<>(attackTargets),
                        bands == null ? null : bands.stream().map(List::copyOf).toList()))) {
            return CombatResult.DONE;
        }
        List<Permanent> declaredAttackers = attackerIndices.stream()
                .map(battlefield::get)
                .toList();

        // Pay attack tax (uniform per-attacker + per-creature aura taxes) and Phyrexian attack tax (e.g. Norn's
        // Annex — {W/P} per attacker)
        Map<UUID, Integer> lifeSymbolsByDefender = totalTax > 0 || !phyrexianPayments.isEmpty()
                ? payCombatMana(gameData, playerId, gameData.playerManaPools.get(playerId), totalTax,
                phyrexianPaymentsByDefender)
                : Map.of();
        defenderTaxByTaxingPlayer.forEach((taxingPlayerId, manaPaid) ->
                ActionEvents.taxPaid(gameData, playerId, taxingPlayerId, manaPaid));

        if (!phyrexianPayments.isEmpty()) {
            int lifeCost = 0;
            for (Map.Entry<UUID, List<ManaColor>> defenderPayments : phyrexianPaymentsByDefender.entrySet()) {
                int lifeSymbols = lifeSymbolsByDefender.getOrDefault(defenderPayments.getKey(), 0);
                lifeCost += 2 * lifeSymbols;
                // Each {W/P} symbol paid with life is unpaid mana and costs 2 life, so the mana actually paid is
                // the symbol count minus the symbols paid with life (Tax Taker counts only that mana).
                int manaPaid = defenderPayments.getValue().size() - lifeSymbols;
                if (manaPaid > 0) {
                    ActionEvents.taxPaid(gameData, playerId, defenderPayments.getKey(), manaPaid);
                }
            }
            if (lifeCost > 0) {
                lifeSupport.applyLifePayment(gameData, playerId, lifeCost, "Phyrexian attack tax");
            }
        }
        if (attackLifeTaxTotal > 0) {
            lifeSupport.applyLifePayment(gameData, playerId, attackLifeTaxTotal, "attack life tax");
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " pays " + attackLifeTaxTotal
                            + " life to declare attackers."));
        }

        // A life payment that sacrificed a Lich's Duel Mastery moved the attackers on the battlefield, so they are
        // found again by permanent.
        Map<Integer, Integer> movedIndices = movedAttackerIndices(battlefield, attackerIndices, declaredAttackers);
        List<Integer> committedIndices = attackerIndices.stream()
                .map(idx -> movedIndices.getOrDefault(idx, idx)).toList();
        Map<Integer, UUID> committedTargets = new HashMap<>();
        resolvedTargets.forEach((idx, target) -> committedTargets.put(movedIndices.getOrDefault(idx, idx), target));
        List<Set<Integer>> committedBands = movedIndices.isEmpty() ? validatedBands : validatedBands.stream()
                .map(band -> band.stream().map(idx -> movedIndices.getOrDefault(idx, idx))
                        .collect(Collectors.<Integer>toSet()))
                .toList();

        combatCostPaymentService.payAttackTapCosts(gameData, playerId, declaredAttackers);

        // Mark creatures as attacking and tap them unless vigilance or a combat permission skips it.
        gameData.beginPermanentTapTriggerBatch();
        for (int idx : committedIndices) {
            Permanent attacker = battlefield.get(idx);
            attacker.setAttackTarget(committedTargets.get(idx));
            attacker.setAttacking(true);
            attacker.setAttackedOrBlockedSinceLastUpkeep(true);
            if (gameQueryService.attackingCausesTapping(gameData, attacker)) {
                attacker.tap();
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(attacker, null, true));
            }
        }
        gameData.endPermanentTapTriggerBatch();
        gameData.clearDeclarationMana();

        // Assign band membership (CR 702.22): every member of a band shares one band id, which
        // persists for the rest of combat even if banding is later removed (CR 702.22e).
        for (Set<Integer> band : committedBands) {
            UUID bandId = UUID.randomUUID();
            for (int idx : band) {
                battlefield.get(idx).setBandId(bandId);
            }
        }

        if (beginEnlistmentChoice(gameData, playerId, battlefield, committedIndices,
                committedTargets, declaredAttackers)) {
            return CombatResult.AUTO_PASS_ONLY;
        }
        return finishAttackerDeclaration(gameData, playerId, player.getUsername(), battlefield,
                committedIndices, committedTargets, declaredAttackers, Map.of(), Map.of());
    }

    /**
     * The new battlefield index of each declared attacker that moved since {@code attackerIndices} were read (a
     * permanent before it left the battlefield), keyed by its declared index.
     */
    private static Map<Integer, Integer> movedAttackerIndices(List<Permanent> battlefield,
                                                              List<Integer> attackerIndices,
                                                              List<Permanent> declaredAttackers) {
        Map<Integer, Integer> moved = new HashMap<>();
        for (int i = 0; i < attackerIndices.size(); i++) {
            int current = battlefield.indexOf(declaredAttackers.get(i));
            if (current != attackerIndices.get(i)) {
                moved.put(attackerIndices.get(i), current);
            }
        }
        return moved;
    }

    /** Completes attack declaration after all Enlist choices have been answered. */
    public CombatResult finishAttackerDeclaration(GameData gameData, UUID playerId, String playerName,
                                                  List<Permanent> battlefield, List<Integer> attackerIndices,
                                                  Map<Integer, UUID> resolvedTargets,
                                                  List<Permanent> declaredAttackers,
                                                  Map<UUID, Integer> enlistmentBoosts,
                                                  Map<UUID, UUID> enlistedSupporters) {
        int stackSizeBeforeAttackTriggers = gameData.stack.size();
        addEnlistmentTriggers(gameData, playerId, enlistmentBoosts, enlistedSupporters);

        String logEntry = playerName + " declares " + attackerIndices.size() +
                " attacker" + (attackerIndices.size() > 1 ? "s" : "") + ".";
        gameLogService.append(gameData, GameLog.text(logEntry));

        // Collect all attack-step triggers, then reorder per APNAP (CR 603.3b)
        // Check for "when this creature attacks" triggers
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            // Decayed's "when this creature attacks, sacrifice it at end of combat" is its own triggered ability
            // (CR 702.147a), so it goes on the stack as a separate object from any printed attack ability.
            boolean decayedTrigger = gameQueryService.hasKeyword(gameData, attacker, Keyword.DECAYED);
            queueExertAsItAttacks(gameData, playerId, attacker);
            if (decayedTrigger) {
                putKeywordAttackAbility(gameData, playerId, attacker, DECAYED_ABILITY, "'s decayed trigger", entry -> {
                    entry.setXValue(attackerIndices.size());
                    entry.setSourcePermanentSnapshot(new Permanent(attacker));
                });
            }
        }

        // Melee (CR 702.121a): each attacking creature with melee gets +1/+1 until end of turn for each distinct
        // opponent attacked by this combat.
        Set<UUID> opponentsAttackedThisCombat = new HashSet<>();
        for (int idx : attackerIndices) {
            UUID attackTarget = resolvedTargets.get(idx);
            if (attackTarget != null && gameData.playerIds.contains(attackTarget)) {
                opponentsAttackedThisCombat.add(attackTarget);
            }
        }
        int meleeBoost = opponentsAttackedThisCombat.size();
        TriggeredAbility meleeAbility = new TriggeredAbility(Triggers.attacks(),
                BoostEffect.self(meleeBoost, meleeBoost));
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            if (!gameQueryService.hasKeyword(gameData, attacker, Keyword.MELEE)) {
                continue;
            }
            for (int instance = 0; instance < gameQueryService.meleeInstances(gameData, attacker); instance++) {
                if (putKeywordAttackAbility(gameData, playerId, attacker, meleeAbility, "'s melee", entry -> { })) {
                    gameLogService.append(gameData,
                            GameLog.builder().card(attacker.getCard()).text("'s melee triggers.").build());
                }
            }
        }

        // Battle cry (CR 702.91a): each instance triggers separately.
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            int battleCryInstances = gameQueryService.triggerKeywordInstances(gameData, attacker, Keyword.BATTLE_CRY);
            for (int instance = 0; instance < battleCryInstances; instance++) {
                if (putKeywordAttackAbility(gameData, playerId, attacker, BATTLE_CRY_ABILITY, "'s battle cry",
                        entry -> { })) {
                    gameLogService.append(gameData,
                            GameLog.builder().card(attacker.getCard()).text("'s battle cry triggers.").build());
                }
            }
        }

        // Dethrone (CR 702.105a): attacking the player with the most life or tied for most life puts a +1/+1 counter on
        // the attacking creature; each instance triggers separately (CR 702.105b).
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            if (!gameQueryService.hasKeyword(gameData, attacker, Keyword.DETHRONE)
                    || !predicateEvaluationService.matchesPermanentPredicate(
                    gameData, attacker, new PermanentAttacksPlayerWithMostLifePredicate())) {
                continue;
            }
            int dethroneInstances = gameQueryService.triggerKeywordInstances(gameData, attacker, Keyword.DETHRONE);
            for (int instance = 0; instance < dethroneInstances; instance++) {
                if (putKeywordAttackAbility(gameData, playerId, attacker, DETHRONE_ABILITY, "'s dethrone",
                        entry -> { })) {
                    gameLogService.append(gameData,
                            GameLog.builder().card(attacker.getCard()).text("'s dethrone triggers.").build());
                }
            }
        }

        // Training (CR 702.149a): attacking with another creature of greater power puts a +1/+1 counter on it;
        // each instance triggers separately (CR 702.149b).
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            if (!gameQueryService.hasKeyword(gameData, attacker, Keyword.TRAINING)) {
                continue;
            }
            int selfPower = gameQueryService.getEffectivePower(gameData, attacker);
            boolean hasGreaterPowerAlly = false;
            for (int otherIdx : attackerIndices) {
                if (otherIdx != idx && gameQueryService.getEffectivePower(gameData, battlefield.get(otherIdx)) > selfPower) {
                    hasGreaterPowerAlly = true;
                    break;
                }
            }
            if (!hasGreaterPowerAlly) {
                continue;
            }
            int trainingInstances = gameQueryService.triggerKeywordInstances(gameData, attacker, Keyword.TRAINING);
            for (int instance = 0; instance < trainingInstances; instance++) {
                if (putKeywordAttackAbility(gameData, playerId, attacker, TRAINING_ABILITY, "'s training",
                        entry -> { })) {
                    gameLogService.append(gameData,
                            GameLog.builder().card(attacker.getCard()).text("'s training triggers.").build());
                }
            }
        }

        // Double team: "when this creature attacks, if it's not a token, conjure a duplicate of it into your hand. Then
        // both cards perpetually lose double team." Each instance of the keyword triggers separately.
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            if (!gameQueryService.hasKeyword(gameData, attacker, Keyword.DOUBLE_TEAM)
                    || attacker.getCard().isToken()) {
                continue;
            }
            int doubleTeamInstances = gameQueryService.triggerKeywordInstances(
                    gameData, attacker, Keyword.DOUBLE_TEAM);
            List<CardEffect> doubleTeamEffects = new ArrayList<>();
            doubleTeamEffects.add(new PerpetuallyRemoveKeywordEffect(Keyword.DOUBLE_TEAM));
            conjureDoubleTeamDuplicate(attacker.getCard()).ifPresent(doubleTeamEffects::add);
            TriggeredAbility doubleTeamAbility = new TriggeredAbility(Triggers.attacks(),
                    doubleTeamEffects.toArray(CardEffect[]::new));
            for (int instance = 0; instance < doubleTeamInstances; instance++) {
                if (putKeywordAttackAbility(gameData, playerId, attacker, doubleTeamAbility, "'s double team",
                        entry -> {
                            entry.setTargetId(attacker.getId());
                            entry.setNonTargeting(true);
                        })) {
                    gameLogService.append(gameData,
                            GameLog.builder().card(attacker.getCard()).text("'s double team triggers.").build());
                }
            }
        }

        // Every attack ability of a permanent or a card in another zone triggers on the declaration (CR 508.3a), matched
        // by the trigger pipeline as one occurrence.
        Map<UUID, UUID> attackTargets = new LinkedHashMap<>();
        List<UUID> attackerIds = new ArrayList<>();
        List<Permanent> declaredSnapshots = new ArrayList<>();
        Map<UUID, AttackEvent.AttackedPermanent> attackedPermanents = new HashMap<>();
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            attackerIds.add(attacker.getId());
            UUID attackTarget = resolvedTargets.get(idx);
            attackTargets.put(attacker.getId(), attackTarget);
            declaredSnapshots.add(snapshotDeclaredAttacker(gameData, attacker));
            if (attackTarget != null && !gameData.playerIds.contains(attackTarget)) {
                attackedPermanents.computeIfAbsent(attackTarget, id -> attackedPermanent(gameData, id));
            }
        }
        Map<UUID, UUID> enlisted = new LinkedHashMap<>();
        enlistmentBoosts.keySet().forEach(attackerId -> {
            if (enlistedSupporters.get(attackerId) != null) {
                enlisted.put(attackerId, enlistedSupporters.get(attackerId));
            }
        });
        // "Whenever [a player] attacks" triggers if one or more creatures are declared as attackers (CR 508.3d).
        if (!attackerIds.isEmpty()) {
            AttackEvent attackEvent = new AttackEvent(playerId, attackerIds, attackTargets, declaredSnapshots,
                    enlisted, attackedPermanents);
            gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(attackEvent));
        }

        // Granted exalted abilities are keyword-driven: each separate instance of granted Exalted on a
        // permanent (one per granting source) contributes its own +1/+1 trigger to a lone attacker.
        if (attackerIndices.size() == 1) {
            Permanent attacker = battlefield.get(attackerIndices.getFirst());
            for (Permanent perm : battlefield) {
                if (!gameQueryService.hasKeyword(gameData, perm, Keyword.EXALTED)) {
                    continue;
                }

                // A printed exalted ability is implemented as an ON_ALLY_CREATURE_ATTACKS trigger on the
                // card, so only the instances beyond the printed one are granted ones: all of them on a permanent
                // that is face down (CR 708.2) or lost its printed one before it gained exalted (CR 613.7).
                int printedInstances = gameQueryService.hasPrintedKeywordAbility(gameData, perm, Keyword.EXALTED) ? 1 : 0;
                int instances = gameQueryService.triggerKeywordInstances(gameData, perm, Keyword.EXALTED)
                        - printedInstances;
                // Each granted instance is the ability "whenever a creature you control attacks alone, that creature
                // gets +1/+1 until end of turn" (CR 702.83a), put as a printed one is: the attacking creature caused it.
                for (int i = 0; i < instances; i++) {
                    attackTriggers.putCreatureYouControlAttacks(gameData, playerId, perm, attacker,
                            GRANTED_EXALTED_ABILITY, ConditionContext.forPermanent(perm, playerId)
                                    .withTriggeringPermanentId(attacker.getId()));
                }
            }
        }

        // APNAP: active player's triggers on bottom, non-active player's on top (resolves first)
        combatTriggerService.reorderTriggersAPNAP(gameData, stackSizeBeforeAttackTriggers, playerId);

        log.info("Game {} - {} declares {} attackers", gameData.id, playerName, attackerIndices.size());
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            int p = gameQueryService.getEffectivePower(gameData, attacker);
            int t = gameQueryService.getEffectiveToughness(gameData, attacker);
            List<String> kws = new ArrayList<>();
            for (Keyword kw : List.of(Keyword.TRAMPLE, Keyword.FIRST_STRIKE, Keyword.DOUBLE_STRIKE,
                    Keyword.DEATHTOUCH, Keyword.LIFELINK, Keyword.FLYING, Keyword.VIGILANCE, Keyword.MENACE,
                    Keyword.INDESTRUCTIBLE, Keyword.INFECT)) {
                if (gameQueryService.hasKeyword(gameData, attacker, kw)) kws.add(kw.name().toLowerCase());
            }
            log.info("Game {} -   Attacker [{}]: {} {}/{}{}", gameData.id, idx,
                    attacker.getCard().getName(), p, t, kws.isEmpty() ? "" : " (" + String.join(", ", kws) + ")");
        }

        // Pay "can't attack unless you sacrifice N [permanents]" (Leviathan) and "unless you return [a permanent]"
        // (Floodtide Serpent) additional attack costs.
        // Done last so all index-based combat bookkeeping is complete; the cost services use the
        // attacker snapshot because paying one cost can remove permanents from the battlefield.
        combatCostPaymentService.payAttackSacrificeCosts(gameData, playerId, declaredAttackers);
        combatCostPaymentService.payAttackReturnCosts(gameData, playerId, declaredAttackers);

        if (!gameData.interaction.isAwaitingInput() && !gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
        }

        return CombatResult.AUTO_PASS_ONLY;
    }

    /**
     * "You may exert this creature as it attacks" is an optional cost to attack (CR 701.43d, 508.1g), asked as the
     * creature attacks and carried out at once; its "when you do" is a triggered ability linked to it.
     */
    private void queueExertAsItAttacks(GameData gameData, UUID playerId, Permanent attacker) {
        if (gameQueryService.getActiveStaticEffects(gameData, attacker).stream()
                .anyMatch(effect -> effect instanceof ExertAsItAttacksEffect exert && (exert.condition() == null
                        || conditionEvaluationService.isMet(gameData, exert.condition(),
                        ConditionContext.forPermanent(attacker, playerId))))) {
            GameText.ObjectRef attackerRef = FaceDownVisibility.ref(gameData, attacker);
            GameText question = GameText.builder().text("Exert ").ref(attackerRef).text(" as it attacks?").build();
            gameData.queueMayAbilityForPlayer(attackerRef, playerId,
                    new MayEffect(SkipNextUntapEffect.exert(), question.renderPublic()), question,
                    null, attacker.getId(), playerId, new Permanent(attacker));
        }
    }

    private boolean beginEnlistmentChoice(GameData gameData, UUID playerId, List<Permanent> battlefield,
                                          List<Integer> attackerIndices, Map<Integer, UUID> resolvedTargets,
                                          List<Permanent> declaredAttackers) {
        List<UUID> enlistmentAttackers = attackerIndices.stream()
                .map(battlefield::get)
                .filter(attacker -> gameQueryService.hasKeyword(gameData, attacker, Keyword.ENLIST))
                .filter(attacker -> !eligibleEnlistmentSupporters(gameData, playerId, battlefield, Set.of())
                        .isEmpty())
                .map(Permanent::getId)
                .toList();
        if (enlistmentAttackers.isEmpty()) {
            return false;
        }

        MultiPermanentChoiceContext.Enlistment context = new MultiPermanentChoiceContext.Enlistment(
                playerId, attackerIndices, resolvedTargets, declaredAttackers, enlistmentAttackers,
                Set.of(), Map.of(), Map.of());
        beginNextEnlistmentChoice(gameData, battlefield, context);
        return true;
    }

    private void beginNextEnlistmentChoice(GameData gameData, List<Permanent> battlefield,
                                           MultiPermanentChoiceContext.Enlistment context) {
        List<UUID> remaining = context.remainingAttackerIds();
        while (!remaining.isEmpty()) {
            UUID attackerId = remaining.getFirst();
            Permanent attacker = gameQueryService.findPermanentById(gameData, attackerId);
            List<UUID> validSupporters = attacker == null
                    ? List.of()
                    : eligibleEnlistmentSupporters(gameData, context.playerId(), battlefield,
                    context.usedSupporterIds());
            if (!validSupporters.isEmpty()) {
                playerInputService.beginMultiPermanentChoice(gameData, context.playerId(), validSupporters, 1,
                        context, GameText.builder().text("Choose a creature to enlist ")
                                .ref(FaceDownVisibility.ref(gameData, attacker)).text(" or choose none.").build());
                return;
            }
            remaining = remaining.subList(1, remaining.size());
            context = new MultiPermanentChoiceContext.Enlistment(
                    context.playerId(), context.attackerIndices(), context.resolvedTargets(),
                    context.declaredAttackers(), remaining, context.usedSupporterIds(), context.boostPowers(),
                    context.enlistedSupporters());
        }
    }

    private List<UUID> eligibleEnlistmentSupporters(GameData gameData, UUID playerId,
                                                     List<Permanent> battlefield, Set<UUID> usedSupporterIds) {
        return battlefield.stream()
                .filter(permanent -> !usedSupporterIds.contains(permanent.getId()))
                .filter(permanent -> !permanent.isTapped() && !permanent.isAttacking())
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .filter(permanent -> !permanent.isSummoningSick()
                        || gameQueryService.hasKeyword(gameData, permanent, Keyword.HASTE))
                .map(Permanent::getId)
                .toList();
    }

    /** Applies one Enlist support choice and either opens the next choice or resumes combat setup. */
    public CombatResult completeEnlistmentChoice(GameData gameData, List<UUID> permanentIds,
                                                 MultiPermanentChoiceContext.Enlistment context) {
        List<UUID> remaining = context.remainingAttackerIds();
        if (remaining.isEmpty()) {
            return finishAttackerDeclaration(gameData, context.playerId(),
                    gameData.playerIdToName.get(context.playerId()),
                    gameData.playerBattlefields.get(context.playerId()), context.attackerIndices(),
                    context.resolvedTargets(), context.declaredAttackers(), context.boostPowers(),
                    context.enlistedSupporters());
        }

        UUID attackerId = remaining.getFirst();
        Permanent attacker = gameQueryService.findPermanentById(gameData, attackerId);
        Set<UUID> usedSupporterIds = new HashSet<>(context.usedSupporterIds());
        Map<UUID, Integer> boostPowers = new LinkedHashMap<>(context.boostPowers());
        Map<UUID, UUID> enlistedSupporters = new LinkedHashMap<>(context.enlistedSupporters());
        if (attacker != null && permanentIds != null && permanentIds.size() == 1) {
            Permanent supporter = gameQueryService.findPermanentById(gameData, permanentIds.getFirst());
            List<UUID> eligibleIds = eligibleEnlistmentSupporters(gameData, context.playerId(),
                    gameData.playerBattlefields.get(context.playerId()), usedSupporterIds);
            if (supporter != null && eligibleIds.contains(supporter.getId())) {
                supporter.tap();
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(supporter, context.playerId(), false));
                usedSupporterIds.add(supporter.getId());
                boostPowers.put(attacker.getId(), gameQueryService.getEffectivePower(gameData, supporter));
                enlistedSupporters.put(attacker.getId(), supporter.getId());
                gameLogService.append(gameData, GameLog.builder()
                        .text(gameData.playerIdToName.get(context.playerId()) + " taps ")
                        .ref(FaceDownVisibility.ref(gameData, supporter)).text(" to enlist ")
                        .ref(FaceDownVisibility.ref(gameData, attacker)).text(".").build());
            }
        }

        List<UUID> nextRemaining = remaining.subList(1, remaining.size());
        MultiPermanentChoiceContext.Enlistment nextContext = new MultiPermanentChoiceContext.Enlistment(
                context.playerId(), context.attackerIndices(), context.resolvedTargets(),
                context.declaredAttackers(), nextRemaining, usedSupporterIds, boostPowers, enlistedSupporters);
        List<Permanent> battlefield = gameData.playerBattlefields.get(context.playerId());
        if (!nextRemaining.isEmpty()) {
            beginNextEnlistmentChoice(gameData, battlefield, nextContext);
            if (gameData.interaction.isAwaitingInput()) {
                return null;
            }
        }
        return finishAttackerDeclaration(gameData, context.playerId(),
                gameData.playerIdToName.get(context.playerId()), battlefield,
                context.attackerIndices(), context.resolvedTargets(), context.declaredAttackers(), boostPowers,
                enlistedSupporters);
    }

    /**
     * Enlist's triggered ability ("when you do, this creature gets +X/+0 until end of turn, where X is the tapped
     * creature's power", CR 702.154a) of each attacker that enlisted a creature, then the attacker's "whenever this
     * creature enlists a creature" abilities. The enlisted creature is the entry's chosen permanent, whose power X reads.
     * Its trigger event is the enlist cost's tap, not the attack, so it isn't an ability its source's attacking caused:
     * Isshin, Two Heavens as One doesn't double it (only conditions directly related to attacking) and Firebender
     * Ascension doesn't count it.
     */
    private void addEnlistmentTriggers(GameData gameData, UUID playerId, Map<UUID, Integer> boostPowers,
                                       Map<UUID, UUID> enlistedSupporters) {
        for (Map.Entry<UUID, Integer> boost : boostPowers.entrySet()) {
            Permanent attacker = gameQueryService.findPermanentById(gameData, boost.getKey());
            if (attacker == null) {
                continue;
            }
            UUID enlistedId = enlistedSupporters.get(boost.getKey());
            if (triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ENLIST_ABILITY,
                    attacker.getCard(), attacker, playerId,
                    FaceDownVisibility.ref(gameData, attacker).renderPublic() + "'s enlist trigger",
                    ConditionContext.forPermanent(attacker, playerId), entry -> {
                        entry.setTargetId(attacker.getId());
                        entry.setNonTargeting(true);
                        entry.setChosenPermanentId(enlistedId);
                        entry.setSourcePermanentSnapshot(new Permanent(attacker));
                    }))) {
                gameLogService.append(gameData,
                        GameLog.builder().card(attacker.getCard()).text("'s enlist ability triggers.").build());
            }
        }
    }

    /**
     * Returns the player who declares this combat's attackers: the active player unless a
     * "you choose which creatures attack this turn" effect is in force.
     */
    private UUID attackerDeclarationChooser(GameData gameData, UUID activePlayerId) {
        var controls = gameData.declarationReplacements(DeclarationReplacementEffect.Kind.CONTROLLER_CHOOSES_ATTACKERS);
        return controls.isEmpty() ? activePlayerId : controls.getLast().controllerId();
    }

    /**
     * Puts {@code ability}, an ability a keyword of {@code attacker} gives it, on the stack through the stack door as one
     * object, described as the attacker's name and {@code description}: its source attacking caused it to trigger
     * (CR 508.3a), so the "triggers an additional time" effects that count those count it, and the "a creature you
     * control attacking causes a triggered ability of that creature to trigger" watchers see it. {@code record} stamps
     * what the attack was.
     *
     * @return whether it triggered
     */
    private boolean putKeywordAttackAbility(GameData gameData, UUID playerId, Permanent attacker,
                                            TriggeredAbility ability, String description,
                                            TriggeredAbilityRequest.TriggerRecord record) {
        return triggeredAbilityStackService.put(gameData, new TriggeredAbilityRequest(ability, attacker.getCard(),
                attacker, playerId, FaceDownVisibility.ref(gameData, attacker).renderPublic() + description,
                ConditionContext.forPermanent(attacker, playerId), record).causedBySourceAttacking());
    }

    /**
     * Returns the battlefield indices of creatures currently declared as attackers.
     */
    public List<Integer> getAttackingCreatureIndices(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return List.of();
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < battlefield.size(); i++) {
            if (battlefield.get(i).isAttacking()) {
                indices.add(i);
            }
        }
        return indices;
    }

    /**
     * CR 508.1d: why {@code attackerIndices} attacking {@code attackTargets} (the defending player without an entry) is
     * illegal, obeying fewer attack requirements than some declaration that disobeys no restriction and needs no
     * further cost to attack could obey; empty otherwise. {@link AttackRequirements} is the one judge, over every kind
     * of requirement together, and the declaration it finds names a requirement the refused one leaves unmet. Judging
     * only reads the game, so it runs in one query scope.
     */
    private Optional<GameText> checkAttackRequirements(GameData gameData, UUID playerId, List<Integer> attackable,
                                                       List<Integer> attackerIndices,
                                                       Map<Integer, UUID> attackTargets) {
        return gameQueryService.withQueryScope(gameData, () -> {
            UUID defenderId = gameQueryService.getOpponentId(gameData, playerId);
            Map<Integer, UUID> declared = new LinkedHashMap<>();
            for (int idx : attackerIndices) {
                UUID targetId = attackTargets == null ? null : attackTargets.get(idx);
                declared.put(idx, targetId == null ? defenderId : targetId);
            }
            AttackRequirements requirements = new AttackRequirements(gameData, playerId, attackable);
            return requirements.betterThan(declared, true)
                    .map(better -> requirements.firstMissed(declared, better));
        });
    }

    /**
     * "Attack with at least one creature", one requirement however many creatures could obey it: an attack on any of
     * {@code targets} obeys it, or on anything when that is {@code null}. {@code controllerId} is the player who and
     * whose planeswalkers those are.
     */
    private record AttackWithOne(UUID controllerId, Set<UUID> targets) {

        boolean obeyedBy(UUID targetId) {
            return targets == null || targets.contains(targetId);
        }
    }

    /**
     * "If one of {@code triggers} attacks, each of {@code required} attacks if able" (Ekundu Cyclops, Viashino Bey,
     * War's Toll, Magnetic Web), by battlefield index: a requirement for each creature required.
     */
    private record AttackTogether(Set<Integer> triggers, Set<Integer> required) {

        boolean appliesTo(Map<Integer, UUID> attackers) {
            return attackers.keySet().stream().anyMatch(triggers::contains);
        }
    }

    /**
     * The attack requirements of one combat (CR 508.1d), each effect a requirement of its own: a creature that attacks
     * if able, or attacks one of certain targets if able; "attack with at least one creature"
     * ({@link AttackWithOne}); and "if [a creature] attacks, [these creatures] attack if able" ({@link AttackTogether}).
     *
     * <p>The last kind is in force only for a declaration that meets its condition, so a declaration is weighed on the
     * requirements in force for it ({@link #inForceFor}): it is illegal when another one obeys more of those, and the
     * other obeys a conditional one only by meeting the condition too. Counting the condition unmet as the requirement
     * obeyed would let staying home beat every attack under War's Toll while one creature is tapped, though that
     * creature isn't able to attack. Some declaration always passes: the one that obeys the most of what is in force
     * for itself.
     *
     * <p>No requirement makes a player pay to attack, so the other declaration only pays what this one pays: it attacks
     * with a creature that has a cost only where this one has it attack.
     */
    private final class AttackRequirements {

        private final GameData gameData;
        private final UUID playerId;
        private final List<Permanent> battlefield;
        private final List<Integer> attackable;
        /** Each attackable creature's own requirements: what attacking obeys each, anything when empty. */
        private final Map<Integer, List<Set<UUID>>> own = new LinkedHashMap<>();
        private final List<AttackWithOne> attackWithOne = new ArrayList<>();
        private final List<AttackTogether> attackTogether = new ArrayList<>();
        private Set<UUID> attackTargetIds;

        private AttackRequirements(GameData gameData, UUID playerId, List<Integer> attackable) {
            this.gameData = gameData;
            this.playerId = playerId;
            this.attackable = attackable;
            this.battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
            if (attackable.isEmpty()) {
                return;
            }
            for (int idx : attackable) {
                own.put(idx, attackLegalityService.attackRequirements(gameData, battlefield.get(idx)));
            }
            for (var active : gameQueryService.activeStaticEffects(gameData, OpponentsMustAttackControllerEffect.class)) {
                if (active.controllerId().equals(playerId)) {
                    continue;
                }
                if (active.effect().anyDefender()) {
                    attackWithOne.add(new AttackWithOne(active.controllerId(), null));
                    continue;
                }
                Set<UUID> targets = new HashSet<>(Set.of(active.controllerId()));
                gameData.playerBattlefields.getOrDefault(active.controllerId(), List.of()).stream()
                        .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                        .forEach(planeswalker -> targets.add(planeswalker.getId()));
                attackWithOne.add(new AttackWithOne(active.controllerId(), targets));
            }
            for (var active : gameQueryService.activeStaticEffects(gameData,
                    CreaturesWithCounterAttackTogetherEffect.class)) {
                attackTogether.add(new AttackTogether(matching(active, active.effect().attackers()),
                        matching(active, active.effect().required())));
            }
        }

        private Set<Integer> matching(GameQueryService.ActiveStaticEffect<?> requirement, PermanentPredicate filter) {
            FilterContext context = FilterContext.of(gameData)
                    .withSourceCardId(requirement.source().getCard().getId())
                    .withSourcePermanentId(requirement.source().getId())
                    .withSourceControllerId(requirement.controllerId());
            return attackable.stream().filter(idx -> predicateEvaluationService.matchesPermanentPredicate(
                    battlefield.get(idx), filter, context)).collect(Collectors.toSet());
        }

        /** The requirements of {@link #attackTogether} whose condition {@code attackers} meet. */
        private List<AttackTogether> inForceFor(Map<Integer, UUID> attackers) {
            return attackTogether.stream().filter(requirement -> requirement.appliesTo(attackers)).toList();
        }

        /** How many of its own requirements the creature obeys by attacking {@code targetId}. */
        private int ownObeyed(int idx, UUID targetId) {
            int obeyed = 0;
            for (Set<UUID> targets : own.getOrDefault(idx, List.of())) {
                obeyed += targets.isEmpty() || targets.contains(targetId) ? 1 : 0;
            }
            return obeyed;
        }

        /** How many requirements {@code attackers} obey, of the conditional ones only those {@code inForce}. */
        private int obeyedBy(Map<Integer, UUID> attackers, List<AttackTogether> inForce) {
            int obeyed = 0;
            for (Map.Entry<Integer, UUID> attacker : attackers.entrySet()) {
                obeyed += ownObeyed(attacker.getKey(), attacker.getValue());
            }
            for (AttackWithOne requirement : attackWithOne) {
                obeyed += attackers.values().stream().anyMatch(requirement::obeyedBy) ? 1 : 0;
            }
            for (AttackTogether requirement : inForce) {
                if (requirement.appliesTo(attackers)) {
                    obeyed += (int) attackers.keySet().stream().filter(requirement.required()::contains).count();
                }
            }
            return obeyed;
        }

        /**
         * A declaration that disobeys no restriction, pays nothing {@code declared} doesn't and obeys more of the
         * requirements in force for {@code declared} than it does, or any number of them when {@code allowed} is false
         * and {@code declared} so no declaration at all. The one found obeys the most and, of those, is the closest to
         * the declared attackers: it keeps the most and adds the fewest. Empty when there is none or the search gives up,
         * so that a declaration is never refused without a better one to make instead.
         */
        private Optional<Map<Integer, UUID>> betterThan(Map<Integer, UUID> declared, boolean allowed) {
            List<AttackTogether> inForce = inForceFor(declared);
            int obeyed = allowed ? obeyedBy(declared, inForce) : -1;
            int most = own.values().stream().mapToInt(List::size).sum() + attackWithOne.size()
                    + inForce.stream().mapToInt(requirement -> requirement.required().size()).sum();
            return obeyed >= most ? Optional.empty()
                    : new AttackRequirementSearch(this, declared, inForce, obeyed).find();
        }

        /**
         * {@code declared} when nothing is {@link #betterThan} it, else what is better, or better than that in turn: a
         * better one can meet the condition of more requirements. Each obeys more requirements than the last, so they
         * end.
         */
        private Map<Integer, UUID> accepted(Map<Integer, UUID> declared, boolean allowed) {
            Map<Integer, UUID> accepted = declared;
            Optional<Map<Integer, UUID>> better = betterThan(declared, allowed);
            while (better.isPresent()) {
                accepted = better.get();
                better = betterThan(accepted, true);
            }
            return accepted;
        }

        /** What attacks when the player wants no attack: nothing, or the declaration accepted instead. */
        private Map<Integer, UUID> leastAttack() {
            return accepted(Map.of(), true);
        }

        /** The attackers that obey a requirement of their own, in battlefield order. */
        private Map<Integer, UUID> namedCreatures(Map<Integer, UUID> attackers) {
            Map<Integer, UUID> named = new LinkedHashMap<>();
            for (int idx : attackable) {
                UUID targetId = attackers.get(idx);
                if (targetId != null && ownObeyed(idx, targetId) > 0) {
                    named.put(idx, targetId);
                }
            }
            return named;
        }

        /**
         * Whether the player whose {@link #leastAttack} is {@code attackers} has to attack with at least one creature
         * besides what {@link #namedCreatures} says: an {@link AttackWithOne} asks it, or a creature that must attack
         * can't do so in the end (those it needs beside it make still others attack instead).
         */
        private boolean asksForAnAttacker(Map<Integer, UUID> attackers) {
            return !attackers.isEmpty() && (namedCreatures(attackers).isEmpty()
                    || attackWithOne.stream().anyMatch(requirement ->
                    attackers.values().stream().anyMatch(requirement::obeyedBy)));
        }

        /** What may be attacked, the defending player first and alone when another player chooses who attacks. */
        private Set<UUID> attackTargetIds() {
            if (attackTargetIds == null) {
                UUID defenderId = gameQueryService.getOpponentId(gameData, playerId);
                attackTargetIds = new LinkedHashSet<>(List.of(defenderId));
                if (attackerDeclarationChooser(gameData, playerId).equals(playerId)) {
                    attackLegalityService.getValidAttackTargetIds(gameData, playerId).stream()
                            .sorted(Comparator.comparing(UUID::toString)).forEach(attackTargetIds::add);
                }
            }
            return attackTargetIds;
        }

        /** Whether {@code attackers} disobey no restriction (CR 508.1c) and their non-mana costs can be paid. */
        private boolean allows(Map<Integer, UUID> attackers) {
            return attackers.entrySet().stream().allMatch(attacker -> attackable.contains(attacker.getKey())
                    && attackTargetIds().contains(attacker.getValue())
                    && attackLegalityService.canAttackDefender(gameData, battlefield.get(attacker.getKey()),
                    attacker.getValue()))
                    && allowsTogether(attackers);
        }

        /** {@link #allows} for attackers that may each attack what they attack. */
        private boolean allowsTogether(Map<Integer, UUID> attackers) {
            List<Integer> indices = List.copyOf(attackers.keySet());
            return restrictionsAllow(gameData, playerId, battlefield, indices, attackers)
                    && combatCostPaymentService.canPayAttackCosts(gameData, playerId,
                    indices.stream().map(battlefield::get).toList());
        }

        /** The first requirement {@code better} obeys and {@code declared} doesn't, in words. */
        private GameText firstMissed(Map<Integer, UUID> declared, Map<Integer, UUID> better) {
            Map<Integer, UUID> inOrder = new TreeMap<>(better);
            for (int idx : inOrder.keySet()) {
                if (!declared.containsKey(idx) && ownObeyed(idx, better.get(idx)) > 0) {
                    return GameText.of(creature(idx), " must attack this combat if able");
                }
            }
            for (int idx : inOrder.keySet()) {
                if (declared.containsKey(idx) && ownObeyed(idx, better.get(idx)) > ownObeyed(idx, declared.get(idx))) {
                    return attackTarget(GameText.builder().ref(creature(idx)).text(" must attack "), better.get(idx))
                            .text(" if able").build();
                }
            }
            for (AttackWithOne requirement : attackWithOne) {
                if (better.values().stream().anyMatch(requirement::obeyedBy)
                        && declared.values().stream().noneMatch(requirement::obeyedBy)) {
                    return GameText.plain("Must attack with at least one creature" + (requirement.targets() == null ? ""
                            : ": " + gameData.playerIdToName.get(requirement.controllerId())
                            + " or a planeswalker they control"));
                }
            }
            for (AttackTogether requirement : inForceFor(declared)) {
                for (int idx : inOrder.keySet()) {
                    if (requirement.appliesTo(better) && requirement.required().contains(idx)
                            && !declared.containsKey(idx)) {
                        return GameText.of(creature(idx), " must also attack if able beside the declared attackers");
                    }
                }
            }
            throw new IllegalArgumentException("Not a declaration obeying more requirements: " + better);
        }

        private GameText.ObjectRef creature(int idx) {
            return FaceDownVisibility.ref(gameData, battlefield.get(idx));
        }

        private GameText.Builder attackTarget(GameText.Builder text, UUID targetId) {
            return gameData.playerIds.contains(targetId) ? text.text(gameData.playerIdToName.get(targetId))
                    : text.ref(FaceDownVisibility.ref(gameData,
                    gameQueryService.findPermanentById(gameData, targetId)));
        }
    }

    /**
     * Upper bound on the flows one {@link AttackRequirementSearch} solves; past it the search logs a warning and
     * settles for the best declaration found.
     */
    private static final int ATTACK_BRANCHING_FLOW_BUDGET = 10_000;

    /**
     * One creature a requirement search may declare: the attack targets it may attack, each with what attacking it
     * scores ({@link AttackRequirementSearch}).
     */
    private record AttackOptions(int index, List<UUID> targets, List<Integer> scores) {

        int maximum() {
            return scores.stream().mapToInt(Integer::intValue).max().orElse(0);
        }
    }

    /**
     * Whether {@code creature} can attack {@code targetId} without its player paying a cost, mana, life or otherwise.
     * An attack requirement counts only as far as such an attack obeys it (CR 508.1d: the player is never required to
     * pay).
     */
    private boolean canAttackForFree(GameData gameData, UUID playerId, Permanent creature, UUID targetId) {
        return attackLegalityService.canAttackDefender(gameData, creature, targetId)
                && !requiresNonManaAttackCost(gameData, playerId, creature)
                && castingCostService.getAttackPaymentPerCreature(gameData, playerId, targetId, creature) == 0
                && castingCostService.getAttackLifePaymentPerCreature(gameData, playerId, targetId, creature) == 0
                && castingCostService.getPhyrexianAttackPaymentsPerCreature(gameData, playerId, targetId).isEmpty();
    }

    /**
     * Whether attacking with {@code creature} needs its player to pay a cost other than the mana and life a target's
     * controller charges per attacker (CR 508.1d: the player is never required to pay it): its own attack tax, a
     * creature to tap, permanents to sacrifice or permanents to return to hand.
     */
    private boolean requiresNonManaAttackCost(GameData gameData, UUID playerId, Permanent creature) {
        return gameQueryService.getCreatureAttackTax(gameData, creature) > 0
                || combatCostPaymentService.hasAttackCost(gameData, creature);
    }

    /**
     * Decides whether a declaration of attackers that disobeys no restriction and needs no further cost obeys more of the
     * {@link AttackRequirements} in force than {@code toBeat} (CR 508.1d), and finds the best one. A declaration scores
     * {@link #unit} for each requirement obeyed, plus one for each declared attacker it keeps and less one for each
     * attacker it adds, which together never make up a unit.
     *
     * <p>A maximum-gain flow ({@link #flowScore}) over the attackers weighs every requirement under the limits on how
     * many creatures may attack: one that counts every target the creatures can attack caps all of them together, and
     * one that counts a single target caps that target. "Attack with at least one creature" scores on the first attacker
     * only. The flow scores at least as much as any declaration a branch allows, so a branch is cut once it can't beat
     * the best declaration found; when its flow meets every restriction it is that branch's best declaration.
     *
     * <p>Branch and bound ({@link #branch}) meets what a flow can't express. A creature that can only attack alone is
     * tried attacking alone and is otherwise kept home. A creature the flow has attack without the other attackers one
     * of its restrictions needs ("can't attack alone", "unless a creature with greater power also attacks") is made to
     * attack (a bonus on its attack larger than every score together, so the flow takes it first) or kept home, and
     * once it must attack, so is one of those others the flow leaves home (the branch is cut when none is left). The
     * flow counts a conditional requirement as long as a creature that meets its condition may attack, so when none
     * does, one of those is made to attack or kept home. A limit counting some but not all of the targets that the
     * flow's attackers break has one of the creatures attacking such a target made to attack one of them or kept from
     * attacking any. A command-zone card's restriction on how many creatures may attack is met by fixing that number,
     * one allowed number at a time, through the same bonus. Attackers whose non-mana costs can't be paid together have
     * one of them made to attack or kept home. The branching gives up after {@link #ATTACK_BRANCHING_FLOW_BUDGET}
     * flows, logging a warning, and settles for the best found by then.
     */
    private final class AttackRequirementSearch {

        private final AttackRequirements requirements;
        private final GameData gameData;
        private final Map<Integer, UUID> declared;
        private final List<AttackTogether> inForce;
        private final List<AttackOptions> options;
        private final int unit;
        private final int bonus;
        private final List<UUID> targetIds;
        /** The {@link AttackWithOne} requirements any attack obeys, and the others counted by the targets they name. */
        private int anyAttackRequirements;
        private final Map<Set<UUID>, Integer> namedAttackRequirements = new LinkedHashMap<>();
        private final int allTargetsCap;
        private final Map<UUID, Integer> targetCaps = new HashMap<>();
        private final boolean[] onlyAlone;
        private final List<List<CantAttackOrBlockAloneEffect>> companionRestrictions = new ArrayList<>();
        private final List<List<boolean[]>> companions = new ArrayList<>();
        private final boolean countRestricted;
        /** The limits on how many creatures may attack that count some but not all of {@link #targetIds}. */
        private final List<Set<UUID>> partialLimits = new ArrayList<>();
        private final List<Integer> partialMaximums = new ArrayList<>();
        private Map<Integer, UUID> best;
        private int bestScore;
        private int flows;

        private AttackRequirementSearch(AttackRequirements requirements, Map<Integer, UUID> declared,
                                        List<AttackTogether> inForce, int toBeat) {
            this.requirements = requirements;
            this.gameData = requirements.gameData;
            this.declared = declared;
            this.inForce = inForce;
            this.countRestricted = CombatHelper.hasCommandZoneAttackCountRestriction(gameData, requirements.playerId);
            this.unit = declared.size() + requirements.attackable.size() + 1;
            this.bestScore = toBeat * unit + declared.size();
            this.options = options();
            Set<UUID> targets = new LinkedHashSet<>();
            options.forEach(creature -> targets.addAll(creature.targets()));
            this.targetIds = List.copyOf(targets);
            for (AttackWithOne requirement : requirements.attackWithOne) {
                if (requirement.targets() == null) {
                    anyAttackRequirements++;
                } else {
                    namedAttackRequirements.merge(requirement.targets(), 1, Integer::sum);
                }
            }
            this.bonus = options.stream().mapToInt(creature -> creature.maximum() + 2).sum()
                    + unit * (requirements.attackWithOne.size() + inForce.stream()
                    .mapToInt(requirement -> requirement.required().size()).sum()) + 1;
            int capAll = MaxGainFlow.UNBOUNDED;
            for (CombatHelper.AttackerLimit limit : CombatHelper.attackerLimits(gameData, gameQueryService)) {
                List<UUID> counted = targetIds.stream().filter(limit::appliesTo).toList();
                int maximum = Math.min(limit.limit().maxAttackers(), MaxGainFlow.UNBOUNDED);
                if (counted.size() == targetIds.size()) {
                    capAll = Math.min(capAll, maximum);
                } else if (counted.size() == 1) {
                    targetCaps.merge(counted.getFirst(), maximum, Math::min);
                } else if (!counted.isEmpty()) {
                    partialLimits.add(Set.copyOf(counted));
                    partialMaximums.add(maximum);
                }
            }
            this.allTargetsCap = capAll;
            this.onlyAlone = new boolean[options.size()];
            for (int p = 0; p < options.size(); p++) {
                Permanent creature = creature(p);
                onlyAlone[p] = canOnlyAttackAlone(gameData, creature);
                List<CantAttackOrBlockAloneEffect> restrictions =
                        combatCompanionRestrictions.restrictions(gameData, creature, true);
                List<boolean[]> companionsOf = new ArrayList<>();
                for (CantAttackOrBlockAloneEffect restriction : restrictions) {
                    boolean[] companion = new boolean[options.size()];
                    for (int q = 0; q < options.size(); q++) {
                        companion[q] = q != p && combatCompanionRestrictions.isCompanion(gameData, creature,
                                restriction, creature(q));
                    }
                    companionsOf.add(companion);
                }
                companionRestrictions.add(restrictions);
                companions.add(companionsOf);
            }
        }

        private Permanent creature(int position) {
            return requirements.battlefield.get(options.get(position).index());
        }

        /**
         * The creatures that may attack for free or as declared, highest score first. One that scores nothing itself is
         * left out when it can't help another score either: leaving it home then only eases how many creatures attack.
         */
        private List<AttackOptions> options() {
            List<AttackOptions> found = new ArrayList<>();
            for (int idx : requirements.attackable) {
                Permanent creature = requirements.battlefield.get(idx);
                List<UUID> targets = new ArrayList<>();
                List<Integer> scores = new ArrayList<>();
                for (UUID targetId : requirements.attackTargetIds()) {
                    boolean asDeclared = targetId.equals(declared.get(idx));
                    if (asDeclared ? attackLegalityService.canAttackDefender(gameData, creature, targetId)
                            : canAttackForFree(gameData, requirements.playerId, creature, targetId)) {
                        targets.add(targetId);
                        scores.add(unit * requirements.ownObeyed(idx, targetId) + closeness(idx, targetId));
                    }
                }
                if (!targets.isEmpty()) {
                    found.add(new AttackOptions(idx, targets, scores));
                }
            }
            found.sort(Comparator.comparingInt(AttackOptions::maximum).reversed());
            boolean othersMatter = countRestricted || !requirements.attackWithOne.isEmpty() || !inForce.isEmpty()
                    || found.stream().anyMatch(creature -> creature.maximum() > 0
                    && hasCantAttackOrBlockAlone(gameData, requirements.battlefield.get(creature.index())));
            if (!othersMatter) {
                found.removeIf(creature -> creature.maximum() <= 0);
            }
            return found;
        }

        /** What the attack adds to how close the declaration is to the declared one. */
        private int closeness(int idx, UUID targetId) {
            return !declared.containsKey(idx) ? -1 : targetId.equals(declared.get(idx)) ? 1 : 0;
        }

        private Optional<Map<Integer, UUID>> find() {
            if (bestScore < 0) {
                best = Map.of();
                bestScore = 0;
            }
            int[] choice = new int[options.size()];
            int[][] limitChoice = new int[options.size()][partialLimits.size()];
            for (int p = 0; p < options.size(); p++) {
                choice[p] = onlyAlone[p] ? -1 : 0;
            }
            if (!countRestricted) {
                branch(choice, limitChoice, -1);
            } else {
                for (int count = Math.min(options.size(), allTargetsCap); count > 0; count--) {
                    if (countAllowed(count)) {
                        branch(choice, limitChoice, count);
                    }
                }
            }
            // Last, so that of equally good declarations one without such a creature is found.
            for (int p = 0; p < options.size(); p++) {
                if (onlyAlone[p]) {
                    attackAlone(options.get(p));
                }
            }
            if (flows > ATTACK_BRANCHING_FLOW_BUDGET) {
                log.warn("Game {} - attack requirement search gave up after {} flows; settling for {}",
                        gameData.id, ATTACK_BRANCHING_FLOW_BUDGET, best);
            }
            return Optional.ofNullable(best);
        }

        /** Declares {@code creature} attacking alone, at any target the restrictions allow, if that beats the best. */
        private void attackAlone(AttackOptions creature) {
            for (int i = 0; i < creature.targets().size(); i++) {
                Map<Integer, UUID> attacker = Map.of(creature.index(), creature.targets().get(i));
                int score = unit * requirements.obeyedBy(attacker, inForce)
                        + closeness(creature.index(), creature.targets().get(i));
                if (score > bestScore && requirements.allowsTogether(attacker)) {
                    best = attacker;
                    bestScore = score;
                }
            }
        }

        private boolean countAllowed(int count) {
            return CombatHelper.checkCommandZoneAttackCount(gameData, requirements.playerId, count).isEmpty();
        }

        /**
         * One branch: {@code choice} makes each creature attack (1), stay home (-1) or leaves it free (0);
         * {@code limitChoice} makes each creature attack a target a partial limit counts (1), attack none of them (-1)
         * or leaves it free (0), by position then limit; and {@code count}, when not -1, is how many creatures attack.
         */
        private void branch(int[] choice, int[][] limitChoice, int count) {
            if (flows++ >= ATTACK_BRANCHING_FLOW_BUDGET) {
                return;
            }
            Map<Integer, UUID> flowTargets = new TreeMap<>();
            int score = flowScore(choice, limitChoice, count, flowTargets);
            if (score <= bestScore) {
                return;
            }
            for (int p : flowTargets.keySet()) {
                for (int r = 0; r < companionRestrictions.get(p).size(); r++) {
                    boolean[] companion = companions.get(p).get(r);
                    int attackingCompanions = 0;
                    int leftHome = -1;
                    for (int q = 0; q < options.size(); q++) {
                        if (!companion[q]) continue;
                        if (flowTargets.containsKey(q)) {
                            attackingCompanions++;
                        } else if (choice[q] == 0 && leftHome < 0) {
                            leftHome = q;
                        }
                    }
                    if (attackingCompanions >= companionRestrictions.get(p).get(r).otherCount()) {
                        continue;
                    }
                    int choose = choice[p] == 0 ? p : leftHome;
                    if (choose >= 0) {
                        branchOn(choose, choice, limitChoice, count);
                    }
                    return;
                }
            }
            for (AttackTogether requirement : inForce) {
                boolean counted = false;
                boolean applies = false;
                int trigger = -1;
                for (int p = 0; p < options.size(); p++) {
                    boolean attacks = flowTargets.containsKey(p);
                    counted |= attacks && requirement.required().contains(options.get(p).index());
                    if (requirement.triggers().contains(options.get(p).index())) {
                        applies |= attacks;
                        trigger = trigger < 0 && choice[p] == 0 ? p : trigger;
                    }
                }
                if (counted && !applies && trigger >= 0) {
                    branchOn(trigger, choice, limitChoice, count);
                    return;
                }
            }
            for (int l = 0; l < partialLimits.size(); l++) {
                int counted = 0;
                int free = -1;
                for (Map.Entry<Integer, UUID> attacker : flowTargets.entrySet()) {
                    if (partialLimits.get(l).contains(attacker.getValue())) {
                        counted++;
                        if (free < 0 && limitChoice[attacker.getKey()][l] == 0) {
                            free = attacker.getKey();
                        }
                    }
                }
                if (counted <= partialMaximums.get(l)) {
                    continue;
                }
                if (free < 0) {
                    return;
                }
                limitChoice[free][l] = 1;
                branch(choice, limitChoice, count);
                limitChoice[free][l] = -1;
                branch(choice, limitChoice, count);
                limitChoice[free][l] = 0;
                return;
            }
            Map<Integer, UUID> attackers = new LinkedHashMap<>();
            flowTargets.forEach((p, targetId) -> attackers.put(options.get(p).index(), targetId));
            if (requirements.allowsTogether(attackers)) {
                best = attackers;
                bestScore = score;
                return;
            }
            flowTargets.keySet().stream().filter(p -> choice[p] == 0).findFirst()
                    .ifPresent(p -> branchOn(p, choice, limitChoice, count));
        }

        /** Branches on making the creature at {@code position} attack, then on keeping it home. */
        private void branchOn(int position, int[] choice, int[][] limitChoice, int count) {
            choice[position] = 1;
            branch(choice, limitChoice, count);
            choice[position] = -1;
            branch(choice, limitChoice, count);
            choice[position] = 0;
        }

        /**
         * The most a declaration meeting {@code choice}, {@code limitChoice} and {@code count} could score, by a
         * maximum-gain flow: each creature sends at most one unit, to one of its targets, earning what attacking that
         * target scores, under the limits on how many creatures may attack all targets and each one. The target each
         * attacking creature attacks is put in {@code flowTargets} by its position. Returns -1 when the choices or the
         * count can't be met.
         */
        private int flowScore(int[] choice, int[][] limitChoice, int count, Map<Integer, UUID> flowTargets) {
            for (int l = 0; l < partialLimits.size(); l++) {
                int forcedInto = 0;
                for (int[] limits : limitChoice) {
                    forcedInto += limits[l] > 0 ? 1 : 0;
                }
                if (forcedInto > partialMaximums.get(l)) {
                    return -1;
                }
            }
            MaxGainFlow network = new MaxGainFlow();
            int source = network.addNode();
            int sink = network.addNode();
            int pool = network.addNode();
            int bonusUnits = Math.max(count, 0);
            int poolCap = count < 0 ? allTargetsCap : Math.min(count, allTargetsCap);
            int perAttacker = count < 0 ? 0 : bonus;
            int firstArc = network.addArc(source, pool, Math.min(poolCap, 1), perAttacker + unit * anyAttackRequirements);
            int poolArc = network.addArc(source, pool, poolCap - 1, perAttacker);
            Map<UUID, Integer> targetNodes = new HashMap<>();
            // The named targets of two such requirements are one player and that player's planeswalkers, so the same or disjoint.
            Map<Set<UUID>, Integer> namedNodes = new HashMap<>();
            namedAttackRequirements.forEach((targets, number) -> {
                int node = network.addNode();
                namedNodes.put(targets, node);
                network.addArc(node, sink, 1, unit * number);
                network.addArc(node, sink, MaxGainFlow.UNBOUNDED, 0);
            });
            for (UUID targetId : targetIds) {
                int node = network.addNode();
                targetNodes.put(targetId, node);
                int into = namedNodes.entrySet().stream().filter(named -> named.getKey().contains(targetId))
                        .map(Map.Entry::getValue).findFirst().orElse(sink);
                network.addArc(node, into, targetCaps.getOrDefault(targetId, MaxGainFlow.UNBOUNDED), 0);
            }
            int[] together = togetherScores(choice);
            int[] creatureArcs = new int[options.size()];
            boolean[] forced = new boolean[options.size()];
            int[][] targetArcs = new int[options.size()][];
            // Of equal paths a flow takes the arc added last, so the first creatures and targets are preferred.
            for (int p = options.size() - 1; p >= 0; p--) {
                creatureArcs[p] = -1;
                forced[p] = choice[p] > 0;
                for (int limit : limitChoice[p]) {
                    forced[p] |= limit > 0;
                }
                if (choice[p] < 0) {
                    if (forced[p]) {
                        return -1;
                    }
                    continue;
                }
                AttackOptions creature = options.get(p);
                int node = network.addNode();
                creatureArcs[p] = network.addArc(pool, node, 1, together[p] + (forced[p] ? bonus : 0));
                bonusUnits += forced[p] ? 1 : 0;
                targetArcs[p] = new int[creature.targets().size()];
                for (int i = creature.targets().size() - 1; i >= 0; i--) {
                    UUID targetId = creature.targets().get(i);
                    targetArcs[p][i] = attackAllowed(limitChoice[p], targetId)
                            ? network.addArc(node, targetNodes.get(targetId), 1, creature.scores().get(i))
                            : -1;
                }
            }
            int gain = network.maximize(source, sink);
            if (count >= 0 && network.flowOn(firstArc) + network.flowOn(poolArc) < count) {
                return -1;
            }
            for (int p = 0; p < options.size(); p++) {
                if (forced[p] && network.flowOn(creatureArcs[p]) == 0) {
                    return -1;
                }
                if (targetArcs[p] == null) {
                    continue;
                }
                for (int i = 0; i < targetArcs[p].length; i++) {
                    if (network.flowOn(targetArcs[p][i]) > 0) {
                        flowTargets.put(p, options.get(p).targets().get(i));
                    }
                }
            }
            return gain - bonusUnits * bonus;
        }

        /** What each creature's attack scores for the conditional requirements some creature may still turn on. */
        private int[] togetherScores(int[] choice) {
            int[] scores = new int[options.size()];
            for (AttackTogether requirement : inForce) {
                boolean mayApply = false;
                for (int p = 0; p < options.size() && !mayApply; p++) {
                    mayApply = choice[p] >= 0 && requirement.triggers().contains(options.get(p).index());
                }
                for (int p = 0; p < options.size() && mayApply; p++) {
                    scores[p] += requirement.required().contains(options.get(p).index()) ? unit : 0;
                }
            }
            return scores;
        }

        /** Whether attacking {@code targetId} meets a creature's {@code limitChoices}, one per partial limit. */
        private boolean attackAllowed(int[] limitChoices, UUID targetId) {
            for (int l = 0; l < limitChoices.length; l++) {
                boolean counted = partialLimits.get(l).contains(targetId);
                if (limitChoices[l] < 0 && counted || limitChoices[l] > 0 && !counted) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * CR 508.1c: whether {@code attackers} attacking {@code targets} disobey no restriction — who can't attack alone or
     * can only attack alone, who needs other or more powerful attackers beside it, and how many creatures may attack.
     */
    private boolean restrictionsAllow(GameData gameData, UUID playerId, List<Permanent> battlefield,
                                      List<Integer> attackers, Map<Integer, UUID> targets) {
        if (attackers.isEmpty()) {
            return true;
        }
        for (int idx : attackers) {
            if (hasUnmetAttackRestriction(gameData, battlefield, attackers, idx)) {
                return false;
            }
        }
        return CombatHelper.checkCommandZoneAttackCount(gameData, playerId, attackers.size()).isEmpty()
                && CombatHelper.checkMaximumAttackers(gameData, attackers, targets, gameQueryService).isEmpty();
    }

    /**
     * Whether this player has to attack with at least one creature though not with a certain one (CR 508.1d), most often
     * for an opponent's {@link OpponentsMustAttackControllerEffect}: some attack disobeys no restriction and needs no
     * cost.
     */
    public boolean isOpponentForcedToAttack(GameData gameData, UUID playerId) {
        return gameQueryService.withQueryScope(gameData, () -> {
            AttackRequirements requirements = new AttackRequirements(gameData, playerId,
                    getAttackableCreatureIndicesUnscoped(gameData, playerId));
            return requirements.asksForAnAttacker(requirements.leastAttack());
        });
    }

    private void validateCantAttackAlone(GameData gameData, List<Permanent> battlefield,
                                         List<Integer> attackerIndices) {
        if (attackerIndices.size() == 1) {
            validateCompanionsAlsoAttack(gameData, battlefield, attackerIndices);
        }
    }

    private void validateCanOnlyAttackAlone(GameData gameData, List<Permanent> battlefield,
                                            List<Integer> attackerIndices) {
        if (attackerIndices.size() <= 1) {
            return;
        }
        for (int idx : attackerIndices) {
            Permanent attacker = battlefield.get(idx);
            if (canOnlyAttackAlone(gameData, attacker)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, attacker),
                        " can only attack alone"));
            }
        }
    }

    /**
     * Whether {@code creature} disobeys a "can't block alone" or "unless [others] also block" restriction of its own when
     * {@code declared} (the creature among them, or not) are the declared blockers (CR 509.1b); for the AI, which builds
     * declarations before they are made.
     */
    public boolean hasUnmetBlockCompanionRestriction(GameData gameData, Permanent creature,
                                                     Collection<Permanent> declared) {
        return combatCompanionRestrictions.firstUnmet(gameData, creature, false, declared) != null;
    }

    private boolean hasCantAttackOrBlockAlone(GameData gameData, Permanent creature) {
        return combatCompanionRestrictions.isRestricted(gameData, creature, true);
    }

    /**
     * CR 508.1c: every declared attacker with "can't attack alone" or "can't attack unless [N other creatures, a
     * creature with greater power, a black or green creature] also attack" has those others beside it, judged as the
     * attackers are declared.
     */
    private void validateCompanionsAlsoAttack(GameData gameData, List<Permanent> battlefield,
                                              List<Integer> attackerIndices) {
        List<Permanent> attackers = attackerIndices.stream().map(battlefield::get).toList();
        for (Permanent attacker : attackers) {
            CantAttackOrBlockAloneEffect unmet = combatCompanionRestrictions.firstUnmet(gameData, attacker, true,
                    attackers);
            if (unmet != null) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, attacker), " "
                        + unmet.unmetText(true)));
            }
        }
    }

    /**
     * Validates the declared attacking bands (CR 702.22c/d) and returns them as index sets ready to
     * stamp with band ids. Each band must: contain at least one declared attacker, include at least
     * one creature with banding and at most one without, keep every member attacking the same target,
     * and not share a creature with another band. Returns an empty list when no bands are declared.
     */
    private List<Set<Integer>> validateBands(GameData gameData, List<Permanent> battlefield,
                                             Set<Integer> declaredAttackerIndices,
                                             Map<Integer, UUID> resolvedTargets,
                                             List<List<Integer>> bands) {
        List<Set<Integer>> result = new ArrayList<>();
        if (bands == null || bands.isEmpty()) {
            return result;
        }
        Set<Integer> alreadyBanded = new HashSet<>();
        for (List<Integer> band : bands) {
            if (band == null || band.isEmpty()) {
                continue;
            }
            Set<Integer> members = new LinkedHashSet<>(band);
            int withBanding = 0;
            int withoutBanding = 0;
            UUID sharedTarget = null;
            boolean first = true;
            for (int idx : members) {
                if (!declaredAttackerIndices.contains(idx)) {
                    throw new IllegalStateException("Band member " + idx + " is not a declared attacker");
                }
                if (!alreadyBanded.add(idx)) {
                    throw new IllegalStateException("Creature at index " + idx + " can't be a member of more than one band");
                }
                Permanent creature = battlefield.get(idx);
                if (gameQueryService.hasKeyword(gameData, creature, Keyword.BANDING)) {
                    withBanding++;
                } else {
                    withoutBanding++;
                }
                UUID target = resolvedTargets.get(idx);
                if (first) {
                    sharedTarget = target;
                    first = false;
                } else if (!Objects.equals(sharedTarget, target)) {
                    throw new IllegalStateException("All creatures in a band must attack the same player or planeswalker");
                }
            }
            if (withBanding < 1) {
                List<Permanent> bandPermanents = members.stream().map(battlefield::get).toList();
                if (!gameQueryService.canUseBandsWithOther(gameData, bandPermanents, false)) {
                    throw new IllegalStateException("A band must contain at least one creature with banding");
                }
            }
            if (withoutBanding > 1 && !gameQueryService.canUseBandsWithOther(
                    gameData, members.stream().map(battlefield::get).toList())) {
                throw new IllegalStateException("A band can contain at most one creature without banding");
            }
            result.add(members);
        }
        return result;
    }

    /**
     * Whether {@code playerId} can pay {@code amount} generic mana from {@code pool} as a cost to attack or block
     * (CR 508.1h, 509.1d): mana restricted to other payments, such as spells, doesn't count.
     */
    public boolean canPayCombatMana(GameData gameData, UUID playerId, ManaPool pool, int amount) {
        return pool != null && combatManaCost(amount, "").canPay(pool, combatCostContext(gameData, playerId), 0, 0);
    }

    /**
     * Pays from {@code pool} {@code playerId}'s mana costs to attack or block (CR 508.1h, 509.1d, 508.1j): {@code generic}
     * generic mana and, per attacked player, the Phyrexian symbols of {@code phyrexianByDefender} (one colour per
     * symbol), each paid with mana while that leaves the rest of the payment payable, otherwise left for 2 life. The
     * payment spends only mana it may be spent on, as the payer's spending permissions let it.
     *
     * @return how many Phyrexian symbols are left to be paid with life, per attacked player
     * @throws IllegalStateException if the mana can't be paid
     */
    public Map<UUID, Integer> payCombatMana(GameData gameData, UUID playerId, ManaPool pool, int generic,
                                            Map<UUID, List<ManaColor>> phyrexianByDefender) {
        ManaSpendContext context = combatCostContext(gameData, playerId);
        StringBuilder paidWithMana = new StringBuilder();
        Map<UUID, Integer> lifeSymbols = new LinkedHashMap<>();
        phyrexianByDefender.forEach((defenderId, colors) -> {
            int paidWithLife = 0;
            for (ManaColor color : colors) {
                String symbol = "{" + color.getCode() + "}";
                if (combatManaCost(generic, paidWithMana + symbol).canPay(pool, context, 0, 0)) {
                    paidWithMana.append(symbol);
                } else {
                    paidWithLife++;
                }
            }
            lifeSymbols.put(defenderId, paidWithLife);
        });
        ManaCost cost = combatManaCost(generic, paidWithMana.toString());
        if (!cost.canPay(pool, context, 0, 0)) {
            throw new IllegalStateException("Not enough mana to pay combat costs");
        }
        cost.pay(pool, context, 0, 0);
        return lifeSymbols;
    }

    private static ManaCost combatManaCost(int generic, String coloredSymbols) {
        return new ManaCost((generic > 0 ? "{" + generic + "}" : "") + coloredSymbols);
    }

    private ManaSpendContext combatCostContext(GameData gameData, UUID playerId) {
        return ManaSpendRules.contextFor(manaSpendRules, gameData, playerId, new ManaPaidFor.CombatCost());
    }

    /**
     * Renders a boost the way Magic writes it — "+1/+1", "-1/-0". A zero component takes the sign of
     * the non-zero one, so a -1/-0 debuff never reads as "-1/+0".
     */
    private Permanent snapshotDeclaredAttacker(GameData gameData, Permanent attacker) {
        Permanent snapshot = new Permanent(attacker);
        Card card = attacker.getCard().createRuntimeCopy();
        Set<com.github.laxika.magicalvibes.model.CardType> types = gameQueryService.getEffectiveCardTypes(gameData, attacker);
        card.setType(com.github.laxika.magicalvibes.model.CardType.CREATURE);
        card.setAdditionalTypes(types);
        card.setSupertypes(java.util.Arrays.stream(com.github.laxika.magicalvibes.model.CardSupertype.values())
                .filter(type -> gameQueryService.hasEffectiveSupertype(gameData, attacker, type))
                .collect(Collectors.toSet()));
        card.setSubtypes(List.copyOf(gameQueryService.getEffectiveSubtypes(gameData, attacker)));
        snapshot.setCard(card);
        snapshot.setLastKnownPower(gameQueryService.getEffectivePower(gameData, attacker));
        return snapshot;
    }

    /** The planeswalker or battle {@code targetId} as attackers are declared to attack it. */
    private AttackEvent.AttackedPermanent attackedPermanent(GameData gameData, UUID targetId) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return new AttackEvent.AttackedPermanent(null, false, false);
        }
        return new AttackEvent.AttackedPermanent(gameQueryService.findPermanentController(gameData, targetId),
                gameQueryService.isPlaneswalker(gameData, target), gameQueryService.isBattle(gameData, target));
    }

    private static String formatBoostPair(int power, int toughness) {
        String sign = (power < 0 || toughness < 0) ? "-" : "+";
        return sign + Math.abs(power) + "/" + sign + Math.abs(toughness);
    }
    /**
     * Double team's duplicate is a fresh card of the attacker's printing, without double team. A
     * card that carries no printing of its own (built straight from its class) is found by name.
     */
    private Optional<ConjureCardToHandEffect> conjureDoubleTeamDuplicate(Card attackerCard) {
        if (attackerCard.getSetCode() != null && attackerCard.getCollectorNumber() != null) {
            return Optional.of(ConjureCardToHandEffect.withoutKeyword(
                    attackerCard.getSetCode(), attackerCard.getCollectorNumber(), Keyword.DOUBLE_TEAM));
        }
        return cardCatalog.findLoadedPrintingByName(attackerCard.getName())
                .map(printing -> ConjureCardToHandEffect.withoutKeyword(
                        printing.setCode(), printing.collectorNumber(), Keyword.DOUBLE_TEAM));
    }
}
