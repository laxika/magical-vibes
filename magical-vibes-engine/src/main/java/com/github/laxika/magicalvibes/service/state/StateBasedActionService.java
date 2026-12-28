package com.github.laxika.magicalvibes.service.state;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.combat.CombatRemoval;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.outcome.LossOutcome;
import com.github.laxika.magicalvibes.service.outcome.LossReason;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.effect.CantBeDestroyedByLethalDamageUnlessSingleSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterLimitEffect;
import com.github.laxika.magicalvibes.model.effect.PlaneswalkersYouControlSurviveZeroLoyaltyEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceToOwnerGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Performs the state-based actions (CR 704.3) and is the only place a creature dies from damage or from 0
 * toughness (CR 704.5f, 704.5g, 704.5h). Damage code only records: marked damage, the
 * {@code Permanent.damagedByDeathtouch} flag, loyalty or defense removal, and -1/-1 counters for infect and
 * wither. {@link #performStateBasedActions} turns those records into deaths, together with 0 loyalty, 0
 * defense, completed Sagas, the world rule, redundant Roles, illegal attachments and the players' loss
 * conditions; it is called after every stack resolution, input completion and combat damage step. Each check's
 * deaths leave as one {@code DepartureBatch}. The lethality test lives here alone:
 * {@code GameQueryService.getLethalDamageThreshold} is read elsewhere only to assign combat damage and to work
 * out excess damage.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StateBasedActionService {
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry commanderInteractions;

    private boolean offerCommanderReturn(GameData gameData) {
        if (gameData.interaction.isAwaitingInput() || gameData.deferPlayerLossCheck) return false;
        for (UUID owner : gameData.orderedPlayerIds) {
            for (Card card : gameData.playerCommanders.getOrDefault(owner, List.of())) {
                if (!gameData.commanderReturnCandidates.remove(card.getId())) continue;
                var zone = gameData.playerGraveyards.getOrDefault(owner, List.of()).stream().anyMatch(c -> c.getId().equals(card.getId()))
                        ? com.github.laxika.magicalvibes.model.Zone.GRAVEYARD
                        : gameData.findExiledCard(card.getId()) != null ? com.github.laxika.magicalvibes.model.Zone.EXILE : null;
                if (zone != null) {
                    commanderInteractions.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.CommanderReturnChoice(owner, card, zone));
                    return true;
                }
            }
        }
        return false;
    }

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.planar.PlanechaseService planechaseService;


    private final GameOutcomeService gameOutcomeService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final GraveyardService graveyardService;
    private final com.github.laxika.magicalvibes.service.battlefield.CreatureControlService creatureControlService;
    private final StateTriggerService stateTriggerService;
    private final LegendRuleService legendRuleService;
    private final com.github.laxika.magicalvibes.service.battle.BattleDefeatSupport battleDefeatSupport;
    private final DepartureService departureService;

    private enum DeathReason {
        ZERO_TOUGHNESS, LETHAL_DAMAGE, ZERO_LOYALTY, ZERO_DEFENSE, FINAL_CHAPTER, WORLD_RULE, REDUNDANT_ROLE, ILLEGAL_AURA
    }

    private record DeathEntry(Permanent permanent, DeathReason reason) {}

    private record RoleAttachmentKey(UUID hostId, UUID controllerId) {}

    /**
     * Safety bound on CR 704.3 repetition. Every productive pass removes at least one permanent
     * or zeroes out a counter pair, so a legal game converges long before this; the cap only
     * guards against a removal that unexpectedly leaves the permanent on the battlefield.
     */
    private static final int MAX_SBA_PASSES = 100;

    @org.springframework.beans.factory.annotation.Autowired
    private com.github.laxika.magicalvibes.service.replacement.HeldMoveService heldMoveService;
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.turnup.TurnFaceUpCopyService turnFaceUpCopyService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService predicateEvaluationService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.StoriedEffectHandler storiedEffectHandler;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.AscendEffectHandler ascendEffectHandler;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.turn.DayNightService dayNightService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private TriggeredAbilityStackService triggeredAbilityStackService;

    public void performStateBasedActions(GameData gameData) {
        // Not before the whole batch of triggered abilities is on the stack (CR 603.3b, 704.3).
        if (gameData.waitingForSubgame || gameData.triggerBatchOpen) return;
        // Damage and tapping can turn a masked creature face up in the domain model. Collect
        // its turn-up triggers before lethal damage can remove it from the battlefield. The domain
        // can't ask "can't be turned face up", so the creature is put back face down (a plain 2/2,
        // CR 708.2a) and asked here: when it can't be turned face up it stays face down (CR 101.2).
        Map<Permanent, UUID> automaticallyTurnedFaceUp = new LinkedHashMap<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (permanent.isPendingAutomaticTurnFaceUp()) {
                automaticallyTurnedFaceUp.put(permanent, controllerId);
            }
        });
        for (Map.Entry<Permanent, UUID> turnedUp : automaticallyTurnedFaceUp.entrySet()) {
            Permanent permanent = turnedUp.getKey();
            permanent.setPendingAutomaticTurnFaceUp(false);
            if (!permanent.isFaceDown()) {
                permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            }
            if (gameQueryService.isTurnFaceUpPrevented(gameData, permanent)) {
                continue;
            }
            turnFaceUpCopyService.turnFaceUpWithoutCost(gameData, permanent);
            if (gameData.interaction.isAwaitingInput()) return;
        }
        if (heldMoveService != null && heldMoveService.askNext(gameData)) return;
        if (graveyardService.hasPendingRegenerationChoice(gameData)) {
            graveyardService.processPendingRegenerationChoice(gameData);
            return;
        }
        initializeSpeedForPlayers(gameData);
        // CR 702.131b, 702.195a: ascend and storied are static abilities that check continuously, not only on entry.
        for (UUID playerId : gameData.orderedPlayerIds) {
            ascendEffectHandler.checkPermanentAscend(gameData, playerId);
            storiedEffectHandler.checkPermanentStoried(gameData, playerId);
        }
        // CR 702.145c, 702.145f: so do daybound and nightbound.
        boolean alreadyAwaitingInput = gameData.interaction.isAwaitingInput();
        dayNightService.applyDayNightRules(gameData);
        if (!alreadyAwaitingInput && gameData.interaction.isAwaitingInput()) return;

        // CR 603.8 — a state trigger fires as soon as the game state matches, which can be a state
        // that state-based actions are about to destroy (e.g. a creature with toughness 0 counting
        // toward the condition). Check before performing SBAs as well as after; the
        // stateTriggerOnStack guard keeps the second check from triggering the same ability again.
        stateTriggerService.checkStateTriggers(gameData);

        // CR 704.3-704.4 — all applicable state-based actions are performed as a batch, then the
        // check repeats until none are performed. One pass is not enough: a death can remove a
        // static effect (e.g. an anthem) and make another creature's marked damage newly lethal.
        // Permanents already sent to the graveyard this check are skipped on later passes so a
        // removal that leaves the permanent in place can't be performed twice.
        Set<UUID> processedIds = new HashSet<>();
        boolean anyPerformed;
        int passes = 0;
        do {
            anyPerformed = gameData.planechase != null && planechaseService.checkPhenomena(gameData);
            List<Permanent> scopedPermanents = new ArrayList<>();
            gameData.forEachPermanent((controllerId, permanent) -> scopedPermanents.add(permanent));
            anyPerformed |= !gameData.expireFloatingEffects(floating -> floating.expiresWhenScopeNoLongerMatches()
                    && scopedPermanents.stream().noneMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            gameData, permanent, floating.scope()))).isEmpty();
            anyPerformed |= enforceCounterLimits(gameData);

            // CR 704.5a — player with 0 or less life loses the game
            // CR 704.5c — player with ten or more poison counters loses the game
            // Checked before lethal creatures are destroyed: a loss replacement that exiles a creature
            // dying to the same damage (Exquisite Archangel) must still find that creature on the battlefield.
            if (gameOutcomeService.checkWinCondition(gameData)) {
                return;
            }

            anyPerformed |= performStateBasedDepartures(gameData, processedIds);
            if (graveyardService.hasPendingRegenerationChoice(gameData)) return;
            anyPerformed |= removeTokensOutsideBattlefield(gameData);

            anyPerformed |= sacrificeCreaturesOnSeraphControlLoss(gameData);
            anyPerformed |= putExiledCardsIntoGraveyardOnControlLoss(gameData);
            anyPerformed |= cancelCounters(gameData);

            // CR 704.5m / 704.5n — illegally attached auras die, illegal equipment unattaches.
            // The departed-host half runs unconditionally: enforceAttachmentLegality deliberately
            // skips a host that no longer exists, and every other removeOrphanedAuras call site
            // hangs off something dying, so a host that leaves without a death — phasing out
            // during the untap step (CR 702.26b) — would otherwise strand its attachments until
            // an unrelated sweep happened to run.
            anyPerformed |= permanentRemovalService.removeOrphanedAuras(gameData);
            anyPerformed |= permanentRemovalService.enforceAttachmentLegality(gameData);
            anyPerformed |= unpairNonCreatureSoulbondPairs(gameData);
            anyPerformed |= removeNonCreaturesFromCombat(gameData);

            // Debt of Loyalty: a creature that just regenerated off its shield changes controller.
            // Applied here, outside the battlefield iteration in the destroy pass that spent the
            // shield, because a control change moves the permanent between battlefield lists.
            anyPerformed |= creatureControlService.applyPendingRegenerationControlChanges(gameData);
            if (anyPerformed && gameData.currentStep == TurnStep.CLEANUP) {
                gameData.turnRecords.cleanupStepGivesPriority = true;
            }
            // What these actions moved or destroyed may wait for a choice; the check goes on once it is made.
            if (heldMoveService != null && heldMoveService.askNext(gameData)) return;
        } while (anyPerformed && ++passes < MAX_SBA_PASSES);

        if (passes >= MAX_SBA_PASSES) {
            log.warn("Game {} - state-based actions did not converge after {} passes", gameData.id, passes);
        }

        // Re-evaluate source-linked control conditions after the state has settled. This also
        // handles effects whose duration depends on a changing characteristic, such as Old Man
        // of the Sea's target-power restriction.
        creatureControlService.reconcileControl(gameData);

        // CR 704.5j — the legend rule is a state-based action, but performing it needs a player
        // choice, so it can't run synchronously inside the pass loop. Prompt only when no other
        // input flow is active or queued (a second begin would clobber it), but before the choices of waiting triggers
        // (CR 704.3); a deferred violation
        // is simply re-detected on the next check. After the player chooses,
        // PermanentChoiceBattlefieldHandlerService.handleLegendRule re-runs this service so any
        // remaining state-based actions (and further violations) are processed.
        if (!gameData.interaction.isAwaitingInput()
                && !gameData.hasPendingInteractionBesidesTriggers()
                && gameData.pendingMayAbilities.isEmpty()) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (legendRuleService.checkLegendRule(gameData, playerId)) {
                    return;
                }
            }
        }

        if (offerCommanderReturn(gameData)) return;

        // CR 603.8 — check state-triggered abilities after SBAs
        stateTriggerService.checkStateTriggers(gameData);

        checkEmptyLibraryLoss(gameData);
    }

    private void initializeSpeedForPlayers(GameData gameData) {
        gameData.forEachBattlefield((playerId, battlefield) -> {
            if (gameData.playerSpeeds.containsKey(playerId)) {
                return;
            }
            boolean hasStartYourEngines = gameQueryService.withQueryScope(gameData, () -> battlefield.stream()
                    .anyMatch(permanent -> gameQueryService.hasKeyword(
                            gameData, permanent, Keyword.START_YOUR_ENGINES)));
            if (hasStartYourEngines) {
                gameData.playerSpeeds.put(playerId, 1);
                String playerName = gameData.playerIdToName.get(playerId);
                gameLogService.append(gameData, GameLog.text(
                        playerName + " starts their engines at speed 1."));
                log.info("Game {} - {} starts their engines at speed 1", gameData.id, playerName);
            }
        });
    }

    /**
     * Removes tokens from every zone other than the battlefield after their zone-change events
     * and associated triggers have already been recorded (CR 111.7).
     */
    private boolean removeTokensOutsideBattlefield(GameData gameData) {
        List<Card> removedTokens = new ArrayList<>();
        Set<UUID> removedTokenIds = new HashSet<>();

        for (Card card : gameData.tokensAwaitingCease) {
            if (removedTokenIds.add(card.getId())) {
                removedTokens.add(card);
            }
        }
        gameData.tokensAwaitingCease.clear();
        gameData.playerDecks.values().forEach(zone -> removeTokensFromZone(gameData, zone, removedTokens, removedTokenIds));
        gameData.playerHands.values().forEach(zone -> removeTokensFromZone(gameData, zone, removedTokens, removedTokenIds));
        gameData.playerGraveyards.values().forEach(zone -> removeTokensFromZone(gameData, zone, removedTokens, removedTokenIds));
        gameData.playerCommandZones.values().forEach(zone -> removeTokensFromZone(gameData, zone, removedTokens, removedTokenIds));
        synchronized (gameData.exiledCards) {
            gameData.exiledCards.removeIf(entry -> {
                Card card = entry.card();
                if ((!card.isToken() && !gameData.dynamicTokenCardIds.contains(card.getId()))
                        || card.isTokenCard()) {
                    return false;
                }
                if (removedTokenIds.add(card.getId())) {
                    removedTokens.add(card);
                }
                return true;
            });
        }

        if (removedTokens.isEmpty()) {
            return false;
        }

        for (UUID cardId : removedTokenIds) {
            gameData.exiledCardCounters.remove(cardId);
            gameData.endFloatingEffectsOnCard(cardId);
            gameData.endExileInsteadOfGraveyard(cardId);
            gameData.foretoldCardIds.remove(cardId);
            gameData.endFloatingEffectsOnCard(cardId);
            // An exiled token that ceased to exist no longer keeps "for as long as those cards remain exiled" going.
            gameData.endDelayedAbilitiesLastingWhileExiled(cardId);
        }
        gameData.dynamicTokenCardIds.removeAll(removedTokenIds);
        gameData.imprintedCards.entrySet().removeIf(entry -> removedTokenIds.contains(entry.getValue().getId()));
        gameData.exileReturnOnPermanentLeave.entrySet().removeIf(entry -> {
            entry.getValue().removeIf(pending -> removedTokenIds.contains(pending.card().getId()));
            return entry.getValue().isEmpty();
        });

        for (Card token : removedTokens) {
            gameLogService.append(gameData, GameLog.cardThen(token, " ceases to exist."));
            log.info("Game {} - token {} ceases to exist", gameData.id, token.getName());
        }
        return true;
    }

    private void removeTokensFromZone(GameData gameData, List<Card> zone,
                                      List<Card> removedTokens, Set<UUID> removedTokenIds) {
        zone.removeIf(card -> {
            if ((!card.isToken() && !gameData.dynamicTokenCardIds.contains(card.getId()))
                    || card.isTokenCard()) {
                return false;
            }
            if (removedTokenIds.add(card.getId())) {
                removedTokens.add(card);
            }
            return true;
        });
    }

    /**
     * CR 702.95e — a paired creature becomes unpaired when it or its partner stops being a creature.
     * Pairs are cleared on both ends; a partner that already left the battlefield is handled by the
     * leave-the-battlefield path and is simply skipped here.
     */
    private boolean unpairNonCreatureSoulbondPairs(GameData gameData) {
        List<Permanent> pairedPermanents = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (permanent.getPairedWithId() != null) {
                pairedPermanents.add(permanent);
            }
        });
        boolean performed = false;
        for (Permanent permanent : pairedPermanents) {
            if (permanent.getPairedWithId() == null) {
                continue;
            }
            Permanent partner = gameQueryService.findPermanentById(gameData, permanent.getPairedWithId());
            boolean stillCreatures = gameQueryService.isCreature(gameData, permanent)
                    && (partner == null || gameQueryService.isCreature(gameData, partner));
            if (stillCreatures) {
                continue;
            }
            if (partner != null && permanent.getId().equals(partner.getPairedWithId())) {
                partner.setPairedWithId(null);
            }
            permanent.setPairedWithId(null);
            performed = true;
        }
        return performed;
    }

    /**
     * CR 506.4 — an attacking or blocking permanent that stops being a creature is removed from
     * combat. A creature it was blocking stays blocked, but no longer has a blocker to be dealt
     * damage by when this was its only one.
     */
    private boolean removeNonCreaturesFromCombat(GameData gameData) {
        List<Permanent> toRemove = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if ((permanent.isAttacking() || permanent.isBlocking())
                    && !gameQueryService.isCreature(gameData, permanent)) {
                toRemove.add(permanent);
            }
        });
        for (Permanent permanent : toRemove) {
            CombatRemoval.removeFromCombat(gameData, permanent);
            log.info("Game {} - {} stops being a creature and is removed from combat",
                    gameData.id, permanent.getCard().getName());
        }
        return !toRemove.isEmpty();
    }

    /**
     * CR 704.5z: each Role a player controls on a permanent that has another Role of theirs with a later timestamp.
     */
    private List<Permanent> redundantRoles(GameData gameData) {
        Map<RoleAttachmentKey, List<Permanent>> attachedRoles = new HashMap<>();
        gameData.forEachPermanent((playerId, permanent) -> {
            if (!permanent.isAttached()
                    || !permanent.getCard().getSubtypes()
                    .contains(com.github.laxika.magicalvibes.model.CardSubtype.ROLE)) {
                return;
            }
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            if (controllerId == null) {
                return;
            }
            attachedRoles.computeIfAbsent(
                    new RoleAttachmentKey(permanent.getAttachedTo(), controllerId), ignored -> new ArrayList<>())
                    .add(permanent);
        });

        List<Permanent> redundant = new ArrayList<>();
        for (List<Permanent> roles : attachedRoles.values()) {
            if (roles.size() < 2) {
                continue;
            }
            roles.stream()
                    .sorted(Comparator.comparingLong(Permanent::getTimestamp).reversed())
                    .skip(1)
                    .forEach(redundant::add);
        }
        return redundant;
    }

    /**
     * Performs every state-based action of this check that puts permanents into a graveyard as one departure batch
     * (CR 704.3: they are performed simultaneously as a single event): 0 toughness, lethal damage and deathtouch,
     * 0 loyalty, 0 defense, completed Sagas, the world rule, redundant Roles, and the illegally attached or
     * unattached Auras (CR 704.5m) whose move to the graveyard has a CR 616.1 question (the attachment sweeps put
     * the others there themselves).
     */
    private boolean performStateBasedDepartures(GameData gameData, Set<UUID> processedIds) {
        DepartureService.discardOrphanedStepBatch(gameData);
        DepartureBatch pending = gameData.pendingDepartureBatch;
        if (pending != null) {
            // A question about this check's deaths is open, or was just answered: the check is still
            // performing that batch (CR 704.3), so nothing new is looked for until it is done.
            if (pending.isAwaitingAnswer()
                    || pending.intents().stream().noneMatch(intent -> intent.cause().isStateBased())) {
                return false;
            }
            return depart(gameData, pending, Map.of(), processedIds);
        }
        List<DeathEntry> toDie = new ArrayList<>();
        List<DeathEntry> lethalDamageCandidates = new ArrayList<>();
        gameQueryService.withQueryScope(gameData, () -> {
            findStateBasedDepartures(gameData, processedIds, toDie, lethalDamageCandidates);
            return null;
        });

        List<DepartureIntent> intents = new ArrayList<>();
        Map<UUID, DeathReason> reasons = new HashMap<>();
        for (DeathEntry entry : toDie) {
            // CR 704.5s: the Saga's controller sacrifices it.
            intents.add(new DepartureIntent(entry.permanent().getId(), entry.reason() == DeathReason.FINAL_CHAPTER
                    ? DepartureCause.STATE_BASED_SACRIFICE : DepartureCause.STATE_BASED));
            reasons.put(entry.permanent().getId(), entry.reason());
        }
        // CR 704.5g/704.5h: regeneration can replace these, so they are destructions.
        for (DeathEntry entry : lethalDamageCandidates) {
            intents.add(new DepartureIntent(entry.permanent().getId(), DepartureCause.STATE_BASED_DESTROY));
            reasons.put(entry.permanent().getId(), entry.reason());
        }
        return depart(gameData, DepartureBatch.of(intents), reasons, processedIds);
    }

    /**
     * Finds what this check puts into a graveyard, in one query scope of its caller: {@code lethalDamageCandidates} are
     * destroyed by lethal damage (CR 704.5g, 704.5h), {@code toDie} is everything else.
     */
    private void findStateBasedDepartures(GameData gameData, Set<UUID> processedIds, List<DeathEntry> toDie,
                                          List<DeathEntry> lethalDamageCandidates) {
        List<Permanent> permanents = new ArrayList<>();
        gameData.forEachPermanent((playerId, permanent) -> permanents.add(permanent));
        for (Permanent p : permanents) {
            if (processedIds.contains(p.getId())) {
                continue;
            }
            if (gameQueryService.isCreature(gameData, p)
                    && gameQueryService.getEffectiveToughness(gameData, p) <= 0) {
                toDie.add(new DeathEntry(p, DeathReason.ZERO_TOUGHNESS));
            } else if (gameQueryService.isCreature(gameData, p)
                    && isDestroyedByLethalDamage(gameData, p)
                    && !gameQueryService.hasKeyword(gameData, p, Keyword.INDESTRUCTIBLE)) {
                // CR 704.5g — creature with lethal damage is destroyed, and
                // CR 704.5h — creature dealt damage by a deathtouch source since the last check
                // is destroyed (regeneration can replace either)
                lethalDamageCandidates.add(new DeathEntry(p, DeathReason.LETHAL_DAMAGE));
            } else if (gameQueryService.isPlaneswalker(gameData, p)
                    && (gameQueryService.isToughnessAsLoyaltyPermanent(gameData, p)
                    ? gameQueryService.getEffectiveToughness(gameData, p) <= 0
                    : p.getCounterCount(CounterType.LOYALTY) <= 0)
                    && !survivesZeroLoyalty(gameData, p)) {
                toDie.add(new DeathEntry(p, DeathReason.ZERO_LOYALTY));
            } else if (gameQueryService.isBattle(gameData, p)
                    && p.getCounterCount(CounterType.DEFENSE) <= 0
                    && !battleDefeatSupport.hasDefeatTriggerOnStack(gameData, p.getId())) {
                // CR 704.5v — battle with no defense counters is put into the graveyard unless a
                // "when this battle is defeated" ability is still on the stack.
                toDie.add(new DeathEntry(p, DeathReason.ZERO_DEFENSE));
            }
        }

        Set<UUID> dying = new HashSet<>();
        toDie.forEach(entry -> dying.add(entry.permanent().getId()));
        lethalDamageCandidates.forEach(entry -> dying.add(entry.permanent().getId()));
        for (Permanent saga : completedSagas(gameData, processedIds)) {
            if (dying.add(saga.getId())) {
                toDie.add(new DeathEntry(saga, DeathReason.FINAL_CHAPTER));
            }
        }
        for (Permanent world : worldRuleLosers(gameData)) {
            if (!processedIds.contains(world.getId()) && dying.add(world.getId())) {
                toDie.add(new DeathEntry(world, DeathReason.WORLD_RULE));
            }
        }
        for (Permanent role : redundantRoles(gameData)) {
            if (!processedIds.contains(role.getId()) && dying.add(role.getId())) {
                toDie.add(new DeathEntry(role, DeathReason.REDUNDANT_ROLE));
            }
        }
        // CR 704.5m: the attachment sweeps leave an Aura with a CR 616.1 question for this batch.
        for (Permanent aura : permanentRemovalService.aurasLeftForStateBasedDepartures(gameData)) {
            if (!processedIds.contains(aura.getId()) && dying.add(aura.getId())) {
                toDie.add(new DeathEntry(aura, DeathReason.ILLEGAL_AURA));
            }
        }
    }

    /**
     * Performs one CR 704.3 check's deaths as one departure batch: every question about them (destruction
     * replacements, then CR 616.1 death replacements) is asked before any of them leaves, and the check
     * resumes the pending batch once they are answered. Returns whether anything was performed.
     */
    private boolean depart(GameData gameData, DepartureBatch batch, Map<UUID, DeathReason> reasons,
                           Set<UUID> processedIds) {
        Map<UUID, Permanent> departing = new HashMap<>();
        Map<UUID, DeathReason> deathReasons = new HashMap<>(reasons);
        Map<UUID, DepartureIntent> intents = new HashMap<>();
        batch.intents().forEach(intent -> intents.put(intent.permanentId(), intent));
        gameData.forEachPermanent((controllerId, permanent) -> {
            DepartureIntent intent = intents.get(permanent.getId());
            if (intent != null) {
                departing.put(permanent.getId(), permanent);
                deathReasons.computeIfAbsent(permanent.getId(), id -> deathReason(gameData, permanent, intent));
            }
        });
        if (!(departureService.depart(gameData, batch) instanceof DepartureService.Outcome.Done done)) {
            return false;
        }

        // CR 704.5h spans "since the last state-based check" and this pass is that check:
        // consume the deathtouch memory so survivors (indestructible, regenerated) aren't
        // re-destroyed by a later pass or a later check.
        gameData.forEachPermanent((controllerId, permanent) -> permanent.setDamagedByDeathtouch(false));

        boolean performed = !done.survivorIds().isEmpty();
        boolean anyLeft = false;
        for (DepartureResult result : done.results()) {
            Permanent permanent = departing.get(result.permanentId());
            if (permanent == null || done.survivorIds().contains(permanent.getId())) {
                continue;
            }
            // Skipped by later passes of this check, so a removal that left it in place isn't performed twice.
            processedIds.add(permanent.getId());
            performed = true;
            if (result.left()) {
                anyLeft = true;
                DeathReason reason = deathReasons.get(permanent.getId());
                logDeath(gameData, permanent.getCard(), reason);
                if (reason == DeathReason.ILLEGAL_AURA
                        && gameQueryService.findCardInGraveyardById(gameData, permanent.getOriginalCard().getId()) != null) {
                    gameData.markUnattachedAuraPutIntoGraveyard(permanent);
                }
                if (reason == DeathReason.FINAL_CHAPTER && result.lastKnownControllerId() != null) {
                    // CR 704.5s: the Saga's controller sacrifices it.
                    ActionEvents.sacrificed(gameData, result.lastKnownControllerId(), permanent.getCard());
                }
            }
        }

        if (anyLeft) {
            permanentRemovalService.removeOrphanedAuras(gameData);
        }
        return performed;
    }

    /** Why a permanent of a resumed state-based batch dies, judged the way the check that found it judged it. */
    private DeathReason deathReason(GameData gameData, Permanent permanent, DepartureIntent intent) {
        if (intent.cause() == DepartureCause.STATE_BASED_DESTROY) {
            return DeathReason.LETHAL_DAMAGE;
        }
        if (intent.cause() == DepartureCause.STATE_BASED_SACRIFICE) {
            return DeathReason.FINAL_CHAPTER;
        }
        if (gameQueryService.isCreature(gameData, permanent)
                && gameQueryService.getEffectiveToughness(gameData, permanent) <= 0) {
            return DeathReason.ZERO_TOUGHNESS;
        }
        if (gameQueryService.isPlaneswalker(gameData, permanent)) {
            return DeathReason.ZERO_LOYALTY;
        }
        if (gameQueryService.isBattle(gameData, permanent)) {
            return DeathReason.ZERO_DEFENSE;
        }
        if (permanent.getCard().isSaga()) {
            return DeathReason.FINAL_CHAPTER;
        }
        if (gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.WORLD)) {
            return DeathReason.WORLD_RULE;
        }
        if (permanentRemovalService.aurasLeftForStateBasedDepartures(gameData).contains(permanent)) {
            return DeathReason.ILLEGAL_AURA;
        }
        if (permanent.getCard().getSubtypes().contains(com.github.laxika.magicalvibes.model.CardSubtype.ROLE)) {
            return DeathReason.REDUNDANT_ROLE;
        }
        return DeathReason.ZERO_TOUGHNESS;
    }

    private void logDeath(GameData gameData, Card card, DeathReason reason) {
        String name = card.getName();
        switch (reason) {
            case ZERO_TOUGHNESS -> {
                gameLogService.append(gameData, GameLog.cardThen(card, " is put into the graveyard (0 toughness)."));
                log.info("Game {} - {} dies to state-based actions (0 toughness)", gameData.id, name);
            }
            case LETHAL_DAMAGE -> {
                gameLogService.append(gameData, GameLog.cardThen(card, " is destroyed (lethal damage)."));
                log.info("Game {} - {} dies to state-based actions (lethal damage)", gameData.id, name);
            }
            case ZERO_LOYALTY -> {
                gameLogService.append(gameData, GameLog.cardThen(card, " has no loyalty counters and is put into the graveyard."));
                log.info("Game {} - {} dies to state-based actions (0 loyalty)", gameData.id, name);
            }
            case ZERO_DEFENSE -> {
                gameLogService.append(gameData, GameLog.cardThen(card, " has no defense counters and is put into the graveyard."));
                log.info("Game {} - {} dies to state-based actions (0 defense)", gameData.id, name);
            }
            case FINAL_CHAPTER -> {
                gameLogService.append(gameData, GameLog.cardThen(card, " is sacrificed (final chapter reached)."));
                log.info("Game {} - {} sacrificed (lore counters >= final chapter)", gameData.id, name);
            }
            case WORLD_RULE -> {
                gameLogService.append(gameData, GameLog.cardThen(card, " is put into the graveyard (world rule)."));
                log.info("Game {} - {} is put into the graveyard (world rule)", gameData.id, name);
            }
            case REDUNDANT_ROLE -> {
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " is put into its owner's graveyard because its controller controls another Role attached to the same permanent."));
                log.info("Game {} - redundant Role {} is put into its owner's graveyard", gameData.id, name);
            }
            case ILLEGAL_AURA -> {
                gameLogService.append(gameData, GameLog.cardThen(card,
                        " is put into the graveyard (Aura not legally attached)."));
                log.info("Game {} - {} removed (Aura not legally attached)", gameData.id, name);
            }
        }
    }

    private boolean enforceCounterLimits(GameData gameData) {
        List<CounterLimit> exceeded = new ArrayList<>();
        gameQueryService.withQueryScope(gameData, () -> {
            gameData.forEachPermanent((playerId, permanent) -> collectExceededCounterLimits(gameData, permanent, exceeded));
            return null;
        });
        boolean changed = false;
        for (CounterLimit exceededLimit : exceeded) {
            Permanent permanent = exceededLimit.permanent();
            CounterLimitEffect limit = exceededLimit.limit();
            if (permanent.getCounterCount(limit.counterType()) > limit.maximum()) {
                permanent.setCounterCount(limit.counterType(), limit.maximum());
                gameData.reportCountersRemoved(permanent);
                changed = true;
            }
        }
        return changed;
    }

    /** A limit on the counters of {@code permanent} that it exceeds. */
    private record CounterLimit(Permanent permanent, CounterLimitEffect limit) {
    }

    private void collectExceededCounterLimits(GameData gameData, Permanent permanent, List<CounterLimit> exceeded) {
        if (permanent.getCounters().isEmpty()) {
            return;
        }
        List<CardEffect> effects = new ArrayList<>();
        if (!gameData.losesAllAbilitiesByEffect(permanent)) {
            effects.addAll(permanent.getCard().getStaticEffects());
        }
        effects.addAll(gameQueryService.getGrantedEffects(gameData, permanent));
        for (CardEffect effect : effects) {
            if (effect instanceof CounterLimitEffect limit
                    && !gameData.removesOwnStaticAbility(permanent.getId(), effect.getClass())
                    && permanent.getCounterCount(limit.counterType()) > limit.maximum()) {
                exceeded.add(new CounterLimit(permanent, limit));
            }
        }
    }

    /**
     * CR 704.5s: each Saga whose lore counters reached its final chapter and that isn't the source of a chapter
     * ability that has triggered but not yet left the stack, one still waiting to be put there included.
     */
    private List<Permanent> completedSagas(GameData gameData, Set<UUID> processedIds) {
        List<Permanent> sagasToSacrifice = new ArrayList<>();
        gameData.forEachPermanent((playerId, p) -> {
            if (processedIds.contains(p.getId())) return;
            if (!p.getCard().isSaga()) return;
            // Only a Saga with one or more chapter abilities, as the layers leave it, is sacrificed (CR 704.5s).
            int finalChapter = gameQueryService.sagaFinalChapterNumber(gameData, p);
            if (finalChapter <= 0 || p.getCounterCount(CounterType.LORE) < finalChapter) return;

            boolean chapterOnStack = gameData.stack.stream()
                    .anyMatch(e -> e.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                            && !e.isReflexiveTrigger()
                            && p.getId().equals(e.getSourcePermanentId()));
            StackEntry pendingResolution = gameData.pendingEffectResolutionEntry;
            if (!chapterOnStack && pendingResolution != null) {
                chapterOnStack = pendingResolution.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && p.getId().equals(pendingResolution.getSourcePermanentId());
            }
            if (!chapterOnStack && !hasWaitingChapter(gameData, p)) {
                sagasToSacrifice.add(p);
            }
        });

        return sagasToSacrifice;
    }

    private static boolean hasWaitingChapter(GameData gameData, Permanent saga) {
        for (PendingInteraction pending : gameData.pendingInteractions) {
            if (pending instanceof PermanentChoiceContext.TriggerTargetChoice(StackEntry trigger)
                    && !trigger.isReflexiveTrigger() && saga.getId().equals(trigger.getSourcePermanentId())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Seraph and Krovikan Vampire: "Sacrifice it when you lose control of this creature." Each creature
     * the source returned is linked to it. When the source changes controllers or leaves the
     * battlefield (the player no longer controls it), the player who lost control gets a triggered
     * ability that sacrifices each linked creature they still control when it resolves. Modeled as an
     * SBA-timed check because the engine has no control-change triggered-ability slot.
     */
    private boolean sacrificeCreaturesOnSeraphControlLoss(GameData gameData) {
        if (gameData.seraphReturnedCreatures.isEmpty()) return false;

        boolean queued = false;
        for (UUID seraphId : new ArrayList<>(gameData.seraphReturnedCreatures.keySet())) {
            Permanent seraph = gameQueryService.findPermanentById(gameData, seraphId);
            java.util.Set<UUID> linked = gameData.seraphReturnedCreatures.get(seraphId);
            linked.removeIf(id -> gameQueryService.findPermanentById(gameData, id) == null);

            UUID currentController = seraph == null ? null : gameData.findControllerOf(seraph);
            UUID prevController = gameData.seraphControlWatch.get(seraphId);
            UUID linkedController = gameData.seraphLinkedController.getOrDefault(seraphId, prevController);
            if (prevController != null && !prevController.equals(currentController)
                    && prevController.equals(linkedController)) {
                for (UUID creatureId : new ArrayList<>(linked)) {
                    Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
                    if (creature != null && prevController.equals(gameData.findControllerOf(creature))) {
                        // "Sacrifice the creature when you lose control of [this]": a delayed triggered ability the
                        // returning ability made (CR 603.7), about the creature it returned, which it acts on.
                        StackEntry trigger = TriggeredAbilityStackService.madeAbility(creature.getCard(),
                                prevController,
                                FaceDownVisibility.ref(gameData, creature).renderPublic()
                                + "'s control-loss sacrifice ability",
                                List.of(SacrificeSelfEffect.ofTriggeringPermanent()), (UUID) null, seraphId);
                        trigger.setTriggeringPermanentId(creatureId);
                        trigger.setNonTargeting(true);
                        triggeredAbilityStackService.putDelayed(gameData, trigger);
                        gameLogService.append(gameData, GameLog.abilityTriggers(creature.getCard()));
                        queued = true;
                    }
                }
                // The control-loss event happens once: after the returning player loses control of the
                // source, later control changes of the source no longer concern the linked creatures.
                linked.clear();
            }
            if (seraph == null) {
                gameData.seraphReturnedCreatures.remove(seraphId);
                gameData.seraphControlWatch.remove(seraphId);
                gameData.seraphLinkedController.remove(seraphId);
                continue;
            }
            gameData.seraphControlWatch.put(seraphId, currentController);
            if (linked.isEmpty()) {
                gameData.seraphReturnedCreatures.remove(seraphId);
                gameData.seraphControlWatch.remove(seraphId);
                gameData.seraphLinkedController.remove(seraphId);
            }
        }
        return queued;
    }

    /** Queues the registered control-loss ability when its watched permanent changes controller or leaves. */
    private boolean putExiledCardsIntoGraveyardOnControlLoss(GameData gameData) {
        if (gameData.exiledCardsToGraveyardOnControlLossWatch.isEmpty()) return false;

        boolean anyQueued = false;
        for (UUID permanentId : new ArrayList<>(gameData.exiledCardsToGraveyardOnControlLossWatch.keySet())) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            var watch = gameData.exiledCardsToGraveyardOnControlLossWatch.get(permanentId);
            UUID previousController = watch.controllerId();
            UUID currentController = permanent != null ? gameData.findControllerOf(permanent) : null;
            if (permanent != null && previousController.equals(currentController)) {
                continue;
            }

            if (permanent == null && watch.sourceCard().getTriggerEffects(Triggers.leavesBattlefield(ObjectRelation.THIS))
                    .stream().anyMatch(ReturnAllCardsExiledWithSourceToOwnerGraveyardEffect.class::isInstance)) {
                gameData.exiledCardsToGraveyardOnControlLossWatch.remove(permanentId);
                continue;
            }

            // Whether the watch still has anything to act on; the ability it acts with reads its own cards.
            boolean hasLinkedCards = gameData.exiledCards.stream()
                    .anyMatch(exiled -> permanentId.equals(exiled.sourcePermanentId()));
            if ((hasLinkedCards || permanent != null)
                    && (permanent == null || !gameQueryService.hasLostAllAbilities(gameData, permanent))) {
                // The ability the watch was registered for acts on the cards exiled with the source, which it names by
                // the source's id even once the source has left; it keeps the source and controller it was registered
                // with, as a delayed ability does (CR 603.7e), and chooses nothing.
                Card sourceCard = watch.sourceCard();
                StackEntry trigger = TriggeredAbilityStackService.madeAbility(sourceCard, previousController,
                        sourceCard.getName() + "'s control-loss ability",
                        List.of(new ReturnAllCardsExiledWithSourceToOwnerGraveyardEffect()), (UUID) null,
                        permanentId);
                trigger.setNonTargeting(true);
                triggeredAbilityStackService.putDelayed(gameData, trigger);
                gameLogService.append(gameData, GameLog.abilityTriggers(sourceCard));
                anyQueued = true;
            }
            if (permanent == null) {
                gameData.exiledCardsToGraveyardOnControlLossWatch.remove(permanentId);
            } else {
                gameData.exiledCardsToGraveyardOnControlLossWatch.put(permanentId,
                        new com.github.laxika.magicalvibes.model.ExiledCardsControlLossWatch(
                                currentController, watch.sourceCard()));
            }
        }
        return anyQueued;
    }

    /** CR 704.5k: every world permanent except the one that has been a world for the shortest time. */
    private List<Permanent> worldRuleLosers(GameData gameData) {
        List<Permanent> worlds = new ArrayList<>();
        gameData.forEachPermanent((playerId, p) -> {
            if (gameQueryService.hasEffectiveSupertype(gameData, p, CardSupertype.WORLD)) {
                worlds.add(p);
            }
        });
        if (worlds.size() < 2) return List.of();

        long newest = worlds.stream().mapToLong(Permanent::getTimestamp).max().orElseThrow();
        boolean uniqueNewest = worlds.stream().filter(p -> p.getTimestamp() == newest).count() == 1;

        return worlds.stream()
                .filter(p -> !(uniqueNewest && p.getTimestamp() == newest))
                .toList();
    }

    // CR 704.5q — +1/+1 and -1/-1 counters cancel each other out
    private boolean cancelCounters(GameData gameData) {
        List<Permanent> cancelledOn = new ArrayList<>();
        gameData.forEachPermanent((pid, p) -> {
            int plus = p.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE);
            int minus = p.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE);
            if (plus > 0 && minus > 0) {
                cancelledOn.add(p);
                int cancelled = Math.min(plus, minus);
                p.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, plus - cancelled);
                p.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, minus - cancelled);
            }
        });
        cancelledOn.forEach(gameData::reportCountersRemoved);
        return !cancelledOn.isEmpty();
    }

    // CR 704.5b — player who attempted to draw from an empty library loses the game
    private void checkEmptyLibraryLoss(GameData gameData) {
        if (gameData.deferPlayerLossCheck) return;
        if (gameData.playersAttemptedDrawFromEmptyLibrary.isEmpty()) return;
        if (gameData.status == com.github.laxika.magicalvibes.model.GameStatus.MULLIGAN
                || gameData.currentStep == com.github.laxika.magicalvibes.model.TurnStep.UNTAP) return;

        List<UUID> losers = new java.util.ArrayList<>();
        for (UUID playerId : List.copyOf(gameData.playersAttemptedDrawFromEmptyLibrary)) {
            // Consume the flag before resolving rather than clearing the whole set afterwards: a
            // replacement can re-arm it during this very pass (Lich's Mirror running the library
            // dry on its seven-card draw), and that fresh flag has to survive so the next check
            // finishes the game.
            gameData.playersAttemptedDrawFromEmptyLibrary.remove(playerId);

            if (gameOutcomeService.resolveLoss(gameData, playerId, LossReason.EMPTY_LIBRARY) == LossOutcome.LOSES) {
                String logEntry = gameData.playerIdToName.get(playerId) + " attempted to draw from an empty library and loses the game.";
                gameLogService.append(gameData, GameLog.text(logEntry));
                log.info("Game {} - {} loses (drew from empty library)", gameData.id, gameData.playerIdToName.get(playerId));
                losers.add(playerId);
            }
        }
        if (losers.size() == gameData.playerIds.size()) gameOutcomeService.declareDraw(gameData);
        else if (!losers.isEmpty()) gameOutcomeService.declareWinner(gameData, gameQueryService.getOpponentId(gameData, losers.getFirst()));
    }

    /**
     * Whether CR 704.5i passes over planeswalker {@code p}: its controller controls a permanent whose active static
     * ability says planeswalkers they control aren't put into their owners' graveyards for having 0 loyalty
     * ({@link PlaneswalkersYouControlSurviveZeroLoyaltyEffect}, Sanctum Lurker).
     */
    private boolean survivesZeroLoyalty(GameData gameData, Permanent p) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, p.getId());
        if (controllerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        return battlefield != null && battlefield.stream().anyMatch(source ->
                gameQueryService.hasActiveStaticEffect(gameData, source, PlaneswalkersYouControlSurviveZeroLoyaltyEffect.class));
    }

    /**
     * CR 704.5g/h lethal-damage destruction, including Ogre Enforcer's single-source restriction:
     * total marked damage (or deathtouch) is lethal only when a single source has marked lethal
     * damage — or when deathtouch damage from a source was recorded — on creatures with
     * {@link CantBeDestroyedByLethalDamageUnlessSingleSourceEffect}.
     */
    private boolean isDestroyedByLethalDamage(GameData gameData, Permanent p) {
        int lethalDamageThreshold = gameQueryService.getLethalDamageThreshold(gameData, p);
        boolean totalLethal = p.getMarkedDamage() >= lethalDamageThreshold || p.isDamagedByDeathtouch();
        if (!totalLethal) {
            return false;
        }
        if (gameData.losesAllAbilitiesByEffect(p)
                || gameQueryService.computeStaticBonus(gameData, p).losesAllAbilities()) {
            return true;
        }
        boolean requiresSingleSource = p.getCard().getStaticEffects().stream()
                .anyMatch(CantBeDestroyedByLethalDamageUnlessSingleSourceEffect.class::isInstance);
        if (!requiresSingleSource) {
            return true;
        }
        // Deathtouch from any single source is lethal damage from that source (CR 704.5h).
        return p.isDamagedByDeathtouch() || p.hasLethalDamageFromSingleSource(lethalDamageThreshold);
    }
}
