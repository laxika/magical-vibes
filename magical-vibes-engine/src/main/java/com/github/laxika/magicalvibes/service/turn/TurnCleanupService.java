package com.github.laxika.magicalvibes.service.turn;

import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantNoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.EndOfTurnStateShare;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DamagePersistenceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentCreatureDamagePersistenceEffect;
import com.github.laxika.magicalvibes.model.effect.NoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersHaveNoMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventManaDrainEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceManaDrainWithColorlessEffect;
import com.github.laxika.magicalvibes.model.effect.SetControllerMaximumHandSizeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Handles end-of-turn cleanup, mana pool draining, and hand-size calculations.
 *
 * <p>Extracted from {@code TurnProgressionService} to isolate the cleanup-step
 * responsibilities (CR 514) into a focused service.  Key duties:
 * <ul>
 *   <li>Resetting "until end of turn" modifiers on permanents and global flags.</li>
 *   <li>Draining all mana pools between phases (unless prevented by e.g. Upwelling).</li>
 *   <li>Computing each player's effective maximum hand size, accounting for
 *       effects that change it ({@link SetControllerMaximumHandSizeEffect}) or
 *       remove it entirely ({@link NoMaximumHandSizeEffect} /
 *       {@link PlayersHaveNoMaximumHandSizeEffect}).</li>
 *   <li>Reconciling control at end of turn via {@link CreatureControlService} — expired
 *       until-end-of-turn control effects fall back to the next most recent still-active
 *       control effect, or to the owner (CR 613.7).</li>
 * </ul>
 */
@Slf4j
@Service
public class TurnCleanupService {

    private final CreatureControlService creatureControlService;
    private final PermanentRemovalService permanentRemovalService;
    private final ThreadLocal<Boolean> checkingGrantedHandSizeEffects = ThreadLocal.withInitial(() -> false);
    private final ThreadLocal<Boolean> computingMaxHandSize = ThreadLocal.withInitial(() -> false);

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService triggeredAbilityStackService;
    @Autowired
    @Lazy
    private GameQueryService gameQueryService;
    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    public TurnCleanupService(CreatureControlService creatureControlService,
                              @Lazy PermanentRemovalService permanentRemovalService) {
        this.creatureControlService = creatureControlService;
        this.permanentRemovalService = permanentRemovalService;
    }

    /**
     * Performs the full cleanup-step reset: puts the cleanup-step triggers that flagged permanents carry (such as
     * sacrificing a permanent) on the stack, clears all "until end of turn" modifiers on every
     * permanent and recomputes control of temporarily stolen permanents.
     *
     * @param gameData the current game state to modify
     */
    public void applyCleanupResets(GameData gameData) {
        sacrificePermanentsFlaggedForCleanup(gameData);
        resetEndOfTurnModifiers(gameData);
        creatureControlService.reconcileControl(gameData);
        gameData.endControlLossDelayedAbilitiesOfThisTurn();
    }

    /**
     * Puts a cleanup trigger on the stack for every permanent still carrying the Mirage flash clause's "sacrifice it
     * at the beginning of the next cleanup step" rider (Ward of Lights cast at instant speed). A resolved spell turns
     * the rider into its own delayed triggered ability as it enters, so this only catches a flag set some other
     * way. The sacrifice is a resolution step of that trigger, so it can ask its CR 616.1 questions before the
     * permanent leaves; the flag is cleared once the trigger owns it.
     */
    private void sacrificePermanentsFlaggedForCleanup(GameData gameData) {
        List<Permanent> doomed = new ArrayList<>();
        gameData.forEachPermanent((playerId, p) -> {
            if (p.isSacrificeAtNextCleanup()) {
                doomed.add(p);
            }
        });
        for (Permanent permanent : doomed) {
            permanent.setSacrificeAtNextCleanup(false);
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            var entry = TriggeredAbilityStackService.madeAbility(
                    permanent.getCard(), controllerId,
                    FaceDownVisibility.ref(gameData, permanent).renderPublic() + "'s cleanup trigger",
                    List.of(new SacrificePermanentsEffect(1,
                            new PermanentIsSpecificPermanentPredicate(permanent.getId()),
                            Subjects.eachPlayer())));
            entry.setNonTargeting(true);
            triggeredAbilityStackService.putDelayed(gameData, entry);
        }
    }

    /**
     * Resets all "until end of turn" modifiers on permanents (power/toughness
     * modifiers and the other "until end of turn" stores) and clears global damage-prevention state.
     *
     * @param gameData the current game state to modify
     */
    public void resetEndOfTurnModifiers(GameData gameData) {
        // The "until end of turn" floating continuous effects end here (CR 514.2), before the per-permanent
        // modifier reset below; the duration clock reverts an expiring layer-1 copy (Tilonalli's Skinshifter).
        // Runed Terror ruling (CR 514.2): while players take their phases sequentially, an "until end
        // of turn" effect ends only at the cleanup step of the player who was active when it began.
        boolean phaseSequence = gameData.runedTerrorPhaseSequenceActive && gameData.activePlayerId != null;
        Map<UUID, EndOfTurnStateShare> retainedState = phaseSequence
                ? releaseActivePlayerEndOfTurnState(gameData)
                : Map.of();
        if (!phaseSequence) {
            gameData.phaseSequenceEndOfTurnShares.clear();
            gameData.phaseSequenceAttributedEndOfTurnState.clear();
        }
        gameData.rulesEvents.occur(new TurnEvent.Cleanup(gameData.activePlayerId));

        List<DamagePersistence> persistences = new ArrayList<>();
        gameData.forEachPermanent((playerId, p) -> {
            for (CardEffect effect : gameQueryService.getActiveStaticEffects(gameData, p, playerId)) {
                if (effect instanceof OpponentCreatureDamagePersistenceEffect persistence) {
                    persistences.add(new DamagePersistence(p, playerId, persistence.creatures()));
                }
            }
        });

        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect fe : gameData.floatingEffects) {
                if (fe.effect() instanceof GrantStaticEffectToSourceEffect grant
                        && grant.staticEffect() instanceof OpponentCreatureDamagePersistenceEffect persistence) {
                    Permanent source = gameQueryService.findPermanentById(gameData, fe.sourcePermanentId());
                    if (source != null) {
                        persistences.add(new DamagePersistence(source,
                                gameQueryService.findPermanentController(gameData, source.getId()),
                                persistence.creatures()));
                    }
                }
            }
        }

        gameData.forEachPermanent((playerId, p) -> {
            // CR 514.2 — remove all damage marked on permanents during cleanup step
            List<CardEffect> activeStaticEffects =
                    new ArrayList<>(gameQueryService.getActiveStaticEffects(gameData, p, playerId));
            activeStaticEffects.addAll(gameQueryService.getGrantedEffects(gameData, p));
            boolean damagePersists = !gameData.losesAllAbilitiesByEffect(p)
                    && activeStaticEffects.stream().anyMatch(DamagePersistenceEffect.class::isInstance);
            if (!damagePersists && !persistences.isEmpty() && isCreatureForCleanup(gameData, p)) {
                damagePersists = persistences.stream().anyMatch(persistence -> gameQueryService.staticSubjectNames(
                        gameData, persistence.source(), persistence.controllerId(), playerId, p,
                        persistence.creatures(), SubjectResolutionService.StaticReads.knownCreature()));
            }
            if (!damagePersists) {
                p.setMarkedDamage(0);
                p.setDamagedByDeathtouch(false);
            }
            p.setTimesRegeneratedThisTurn(0);
            // Reset unconditionally: resetModifiers() only touches "until end of turn" state, so it is a
            // no-op on an unmodified permanent. Guarding it on a hand-maintained list of dirty flags let
            // state it clears (must-be-blocked, must-block, transient type overrides, ...) survive cleanup
            // whenever that was the permanent's only modification.
            p.resetModifiers();
            p.clearTappedPermanentsForAbilityThisTurn();
            EndOfTurnStateShare retained = retainedState.get(p.getId());
            if (retained != null) {
                p.addEndOfTurnState(retained);
            }
        });

        // CR 514.2 names phased-out permanents too. An ability that keeps damage on them doesn't apply to them (CR 702.26b).
        gameData.phasedOutPermanents.values().forEach(permanents -> permanents.forEach(permanent -> {
            permanent.healDamage();
            if (!phaseSequence) {
                permanent.setTimesRegeneratedThisTurn(0);
                permanent.resetModifiers();
                permanent.clearTappedPermanentsForAbilityThisTurn();
            }
        }));

        gameData.combatDamageExemptPredicate = null;
        gameData.combatDamageExemptControllerId = null;
        gameData.activeAdditionalCountersForEnchantmentCreatureEntryBatch.clear();
        gameData.sourceRedirectShieldsUsedInOpenEvent.clear();
        gameData.playerSourceShieldsUsedInOpenEvent.clear();
        gameData.nextDamageShieldsUsedInOpenEvent.clear();
        gameData.pendingEyeForAnEyeReflections.clear();
        gameData.pendingSourceDamageForReflection.clear();
        // A "this turn" one that waits for its controller to lose control of a permanent ends after control is
        // recomputed (applyCleanupResets), so it triggers as the control effect that ends with it ends.
        gameData.temporaryGlobalTriggeredAbilities.removeIf(watcher ->
                watcher.endsThisTurn() && !watcher.watchesControlLoss()
                        || watcher.untilTriggered() && watcher.watchedPermanentId() != null
                        && !watcher.waitsForStep()
                        && gameQueryService.findPermanentById(gameData, watcher.watchedPermanentId()) == null
                        || (watcher.untilEndOfNextTurn()
                        && gameData.activePlayerId.equals(watcher.expirationPlayerId() != null
                        ? watcher.expirationPlayerId() : watcher.controllerId())
                        && gameData.turnNumber != watcher.registrationTurnNumber()));
        gameData.drawReplacementsAppliedToCurrentDraw.clear();
        gameData.drawStepFirstDrawTaken.clear();
        gameData.activeMysticReflectionsForEntryBatch.clear();
        gameData.spellAdditionalEnterCounters.clear();
        gameData.spellGrantedSubtypesOnEntry.clear();
        gameData.spellsGrantedHasteOnEntry.clear();
        gameData.spellsGrantedPermanentHasteOnEntry.clear();
        gameData.spellsSacrificedAtEndStepOnEntry.clear();
        gameData.spellsGrantedRiotOnEntry.clear();
        EndOfTurnStateShare retainedGameState = retainedState.getOrDefault(
                GameData.GAME_END_OF_TURN_STATE_ID, EndOfTurnStateShare.EMPTY);
        gameData.conspiredSpellCopyCounts.clear();
        gameData.casualtySpellCopyCounts.clear();
        gameData.castCopyCreationZones.clear();

        // Defensive reset of graveyard-leave batching state (always balanced via try/finally,
        // but guard against any leaked batch depth across turns).
        gameData.graveyardLeaveNotificationDepth = 0;
        gameData.graveyardExileChoiceLeaveBatchOpen = false;
        gameData.closeLibraryExileBatch();
        gameData.clearCleanupStepRecords();
        if (phaseSequence) {
            // Each player's "this turn" records last until their own cleanup step (Runed Terror ruling).
            gameData.endTurnHistoryOf(gameData.activePlayerId);
        }

        int currentTurn = gameData.turnNumber;
        gameData.addGameEndOfTurnState(retainedGameState);

        // Clear persistent mana tracking so the next drain empties pools fully
        for (UUID playerId : gameData.orderedPlayerIds) {
            ManaPool manaPool = gameData.playerManaPools.get(playerId);
            if (manaPool != null) {
                manaPool.clearPersistentMana();
            }
        }
    }

    /**
     * Credits the active player with every permanent's and player's "until end of turn" / "this turn"
     * state that no player's share accounts for yet, i.e. what was created since the last attribution.
     * Called under Runed Terror's sequential phases whenever the active player is about to change and
     * at each cleanup step, so each player's share can end at that player's own cleanup step (Runed
     * Terror ruling, CR 514.2). A flag or set element that was already present when another player's
     * effect set it again stays credited to the first player only.
     *
     * @param gameData the current game state to modify
     */
    public void attributeEndOfTurnStateToActivePlayer(GameData gameData) {
        UUID activePlayerId = gameData.activePlayerId;
        if (activePlayerId == null) {
            return;
        }
        captureEndOfTurnStates(gameData).forEach((objectId, current) -> {
            EndOfTurnStateShare attributed =
                    gameData.phaseSequenceAttributedEndOfTurnState.getOrDefault(objectId, EndOfTurnStateShare.EMPTY);
            EndOfTurnStateShare fresh = current.since(attributed);
            if (fresh.isEmpty()) {
                return;
            }
            gameData.phaseSequenceAttributedEndOfTurnState.put(objectId, attributed.plus(fresh));
            Map<UUID, EndOfTurnStateShare> shares =
                    gameData.phaseSequenceEndOfTurnShares.computeIfAbsent(objectId, id -> new LinkedHashMap<>());
            EndOfTurnStateShare previous = shares.remove(activePlayerId);
            shares.put(activePlayerId, previous == null ? fresh : previous.plus(fresh));
        });
    }

    /**
     * Attributes the outstanding state to the active player, drops that player's shares and returns,
     * per permanent or player id, the combined shares of the other players (limited to what is still
     * present), which outlive this cleanup step.
     */
    private Map<UUID, EndOfTurnStateShare> releaseActivePlayerEndOfTurnState(GameData gameData) {
        attributeEndOfTurnStateToActivePlayer(gameData);
        Map<UUID, EndOfTurnStateShare> current = captureEndOfTurnStates(gameData);
        Map<UUID, EndOfTurnStateShare> retained = new HashMap<>();
        gameData.phaseSequenceEndOfTurnShares.entrySet().removeIf(entry -> {
            UUID objectId = entry.getKey();
            Map<UUID, EndOfTurnStateShare> shares = entry.getValue();
            shares.remove(gameData.activePlayerId);
            EndOfTurnStateShare now = current.get(objectId);
            if (now == null || shares.isEmpty()) {
                gameData.phaseSequenceAttributedEndOfTurnState.remove(objectId);
                return true;
            }
            EndOfTurnStateShare kept = EndOfTurnStateShare.sum(shares.values()).cappedBy(now);
            retained.put(objectId, kept);
            gameData.phaseSequenceAttributedEndOfTurnState.put(objectId, kept);
            return false;
        });
        gameData.phaseSequenceAttributedEndOfTurnState.keySet()
                .retainAll(gameData.phaseSequenceEndOfTurnShares.keySet());
        return retained;
    }

    /** The current "until end of turn" state of every battlefield permanent, by id, plus
     *  the game-wide state under {@link GameData#GAME_END_OF_TURN_STATE_ID}. */
    private Map<UUID, EndOfTurnStateShare> captureEndOfTurnStates(GameData gameData) {
        Map<UUID, EndOfTurnStateShare> states = new HashMap<>();
        gameData.forEachPermanent((ownerId, permanent) ->
                states.put(permanent.getId(), permanent.captureEndOfTurnState()));
        states.put(GameData.GAME_END_OF_TURN_STATE_ID, gameData.captureGameEndOfTurnState());
        return states;
    }

    private boolean isCreatureForCleanup(GameData gameData, Permanent permanent) {
        return gameQueryService == null
                ? permanent.getCard().hasType(CardType.CREATURE)
                : gameQueryService.isCreature(gameData, permanent);
    }

    private Permanent findPermanent(GameData gameData, UUID permanentId) {
        for (UUID pid : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(pid);
            if (bf == null) continue;
            for (Permanent p : bf) {
                if (p.getId().equals(permanentId)) {
                    return p;
                }
            }
        }
        return null;
    }

    /**
     * Drains each player's mana pool, applying global and controller-scoped prevention effects.
     * A controller's mana is converted to the replacement color instead when that controller has a
     * {@link ReplaceManaDrainWithColorlessEffect}. Mana marked as persistent survives the drain;
     * only non-persistent mana is removed.
     *
     * @param gameData the current game state to modify
     */
    public void drainManaPools(GameData gameData) {
        if (gameQueryService.activeStaticEffects(gameData, PreventManaDrainEffect.class).stream()
                .anyMatch(active -> active.effect().color() == null)) {
            return;
        }

        for (UUID playerId : gameData.orderedPlayerIds) {
            ManaPool manaPool = gameData.playerManaPools.get(playerId);
            if (manaPool != null) {
                ManaColor replacementColor = gameQueryService
                        .activeStaticEffects(gameData, playerId, ReplaceManaDrainWithColorlessEffect.class).stream()
                        .map(active -> active.effect().replacementColor())
                        .findFirst()
                        .orElse(null);
                Set<ManaColor> protectedColors = protectedManaColors(gameData, playerId);
                if (replacementColor != null) {
                    manaPool.convertNonPersistentManaTo(replacementColor, protectedColors);
                    protectedColors.add(replacementColor);
                }
                manaPool.drainNonPersistent(protectedColors);
            }
        }
    }

    private Set<ManaColor> protectedManaColors(GameData gameData, UUID playerId) {
        EnumSet<ManaColor> protectedColors = EnumSet.noneOf(ManaColor.class);
        for (GameQueryService.ActiveStaticEffect<PreventManaDrainEffect> active
                : gameQueryService.activeStaticEffects(gameData, playerId, PreventManaDrainEffect.class)) {
            if (active.effect().color() != null) {
                protectedColors.add(active.effect().color());
            }
        }
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (!playerId.equals(floating.affectedPlayerId())) {
                    continue;
                }
                if (floating.effect() instanceof PreventManaDrainEffect prevent) {
                    if (prevent.color() == null) {
                        protectedColors.addAll(Set.of(ManaColor.values()));
                    } else {
                        protectedColors.add(prevent.color());
                    }
                }
            }
        }
        return protectedColors;
    }

    /**
     * Calculates the effective maximum hand size for the given player: the default seven (CR 402.2), then every
     * {@link SetControllerMaximumHandSizeEffect} that names the player (a static ability's players judged against its
     * source and controller, a floated one on the player) applied to the running value in timestamp order, then
     * battlefield order.
     *
     * @param gameData the current game state
     * @param playerId the player whose hand-size limit to compute
     * @return the computed maximum hand size (may be negative before clamping)
     */
    public int getMaxHandSize(GameData gameData, UUID playerId) {
        boolean nested = computingMaxHandSize.get();
        if (nested) {
            return computeMaxHandSize(gameData, playerId, true);
        }
        computingMaxHandSize.set(true);
        try {
            return computeMaxHandSize(gameData, playerId, false);
        } finally {
            computingMaxHandSize.remove();
        }
    }

    /**
     * Folds the hand-size effects into the maximum hand size. A nested query, reached while a condition
     * of a static ability is being evaluated for this same computation, sees only the unconditional
     * printed static effects, so a condition that asks about maximum hand size cannot recurse forever.
     */
    private int computeMaxHandSize(GameData gameData, UUID playerId, boolean nested) {
        int maxHandSize = 7;
        List<HandSizeModifier> modifiers = new ArrayList<>();
        int order = 0;
        for (UUID otherPlayerId : gameData.orderedPlayerIds) {
            List<Permanent> bf = gameData.playerBattlefields.get(otherPlayerId);
            if (bf == null) continue;
            for (Permanent perm : bf) {
                List<CardEffect> staticEffects = nested
                        ? unconditionalPrintedStaticEffects(gameData, perm)
                        : gameQueryService.getActiveStaticEffects(gameData, perm, otherPlayerId);
                for (CardEffect effect : staticEffects) {
                    if (effect instanceof SetControllerMaximumHandSizeEffect change
                            && SubjectResolutionService.namesPlayer(gameData, perm, otherPlayerId, playerId,
                            change.players())) {
                        modifiers.add(new HandSizeModifier(change, perm, perm.getTimestamp(), order++, otherPlayerId));
                    }
                }
            }
        }
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floatingEffect : gameData.floatingEffects) {
                if (playerId.equals(floatingEffect.affectedPlayerId())
                        && floatingEffect.effect() instanceof SetControllerMaximumHandSizeEffect change) {
                    modifiers.add(new HandSizeModifier(change, null,
                            floatingEffect.timestamp(), order++, floatingEffect.controllerId()));
                }
            }
        }
        modifiers.sort(Comparator.comparingLong(HandSizeModifier::timestamp)
                .thenComparingInt(HandSizeModifier::order));
        for (HandSizeModifier modifier : modifiers) {
            int value = amountEvaluationService.evaluate(gameData, modifier.effect().amount(),
                    AmountContext.forStaticEffect(modifier.source(), modifier.sourceControllerId()));
            maxHandSize = modifier.effect().applyTo(maxHandSize, value);
        }
        return maxHandSize;
    }

    /** An ability that keeps damage on the creatures its subject names through cleanup. */
    private record DamagePersistence(Permanent source, UUID controllerId, PermanentSubject creatures) {
    }

    /** Orders hand-size effects like {@link #computeMaxHandSize}: by timestamp, then battlefield position. */
    private record HandSizeStamp(long timestamp, int position) {
        boolean isNewerThan(HandSizeStamp other) {
            return timestamp != other.timestamp ? timestamp > other.timestamp : position > other.position;
        }
    }

    private int handSizePosition(GameData gameData, Permanent target) {
        int position = 0;
        for (UUID otherPlayerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(otherPlayerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                if (perm == target) {
                    return position;
                }
                position++;
            }
        }
        return position;
    }

    /**
     * The newest maximum hand size setter ("your maximum hand size is N") that names this player, or null if none. Only
     * a setter overrides an older "no maximum hand size": applied in timestamp order (CR 613.11), an increase or a
     * reduction of no maximum leaves no maximum (Reliquary Tower's ruling). Outside a hand-size computation
     * a conditional change counts while its condition holds; inside one (a condition asking about maximum hand size)
     * only the unconditional printed ones count, so the query cannot recurse.
     */
    private HandSizeStamp latestHandSizeSettingStamp(GameData gameData, UUID playerId) {
        boolean nested = computingMaxHandSize.get();
        if (!nested) {
            computingMaxHandSize.set(true);
        }
        try {
            return latestHandSizeSettingStamp(gameData, playerId, nested);
        } finally {
            if (!nested) {
                computingMaxHandSize.remove();
            }
        }
    }

    private HandSizeStamp latestHandSizeSettingStamp(GameData gameData, UUID playerId, boolean nested) {
        HandSizeStamp latest = null;
        for (UUID otherPlayerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(otherPlayerId);
            if (battlefield == null) continue;
            for (Permanent perm : battlefield) {
                List<CardEffect> staticEffects = nested
                        ? unconditionalPrintedStaticEffects(gameData, perm)
                        : gameQueryService.getActiveStaticEffects(gameData, perm, otherPlayerId);
                for (CardEffect effect : staticEffects) {
                    if (effect instanceof SetControllerMaximumHandSizeEffect change
                            && change.change() == SetControllerMaximumHandSizeEffect.Change.SET
                            && SubjectResolutionService.namesPlayer(gameData, perm, otherPlayerId, playerId,
                            change.players())) {
                        HandSizeStamp stamp = new HandSizeStamp(perm.getTimestamp(), handSizePosition(gameData, perm));
                        if (latest == null || stamp.isNewerThan(latest)) {
                            latest = stamp;
                        }
                    }
                }
            }
        }
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (playerId.equals(floating.affectedPlayerId())
                        && floating.effect() instanceof SetControllerMaximumHandSizeEffect change
                        && change.change() == SetControllerMaximumHandSizeEffect.Change.SET) {
                    HandSizeStamp stamp = new HandSizeStamp(floating.timestamp(), Integer.MAX_VALUE);
                    if (latest == null || stamp.isNewerThan(latest)) {
                        latest = stamp;
                    }
                }
            }
        }
        return latest;
    }

    private List<CardEffect> unconditionalPrintedStaticEffects(GameData gameData, Permanent perm) {
        if (perm.isFaceDown() || gameQueryService.hasLostPrintedAbilities(gameData, perm)) {
            return List.of();
        }
        return perm.getCard().getStaticEffects().stream()
                .filter(effect -> !(effect instanceof ConditionalEffect))
                .toList();
    }

    private record HandSizeModifier(SetControllerMaximumHandSizeEffect effect, Permanent source, long timestamp, int order,
                                    UUID sourceControllerId) {}

    /**
     * Whether the given player has no maximum hand size: a {@link GrantNoMaximumHandSizeEffect} floating on them, an
     * emblem or permanent of theirs with {@link NoMaximumHandSizeEffect} (Spellbook), or any permanent or face-up
     * plane with {@link PlayersHaveNoMaximumHandSizeEffect} (Anvil of Bogardan). Effects on game rules apply in
     * timestamp order (CR 613.11), so each of them counts only when it is newer than the newest effect that sets the
     * player's maximum hand size.
     *
     * @param gameData the current game state
     * @param playerId the player to check
     * @return {@code true} if the player has no maximum hand size
     */
    public boolean hasNoMaximumHandSize(GameData gameData, UUID playerId) {
        HandSizeStamp removed = latestNoMaximumHandSizeStamp(gameData, playerId);
        if (removed == null) {
            return false;
        }
        HandSizeStamp set = latestHandSizeSettingStamp(gameData, playerId);
        return set == null || removed.isNewerThan(set);
    }

    /** The newest effect that gives this player no maximum hand size, or {@code null} if there is none. */
    private HandSizeStamp latestNoMaximumHandSizeStamp(GameData gameData, UUID playerId) {
        List<HandSizeStamp> stamps = new ArrayList<>();
        for (FloatingContinuousEffect grant
                : gameData.floatingEffectsOnPlayer(playerId, GrantNoMaximumHandSizeEffect.class)) {
            stamps.add(new HandSizeStamp(grant.timestamp(), Integer.MAX_VALUE));
        }
        synchronized (gameData.emblems) {
            for (var emblem : gameData.emblems) {
                if (playerId.equals(emblem.controllerId())
                        && emblem.staticEffects().stream().anyMatch(NoMaximumHandSizeEffect.class::isInstance)) {
                    stamps.add(new HandSizeStamp(emblem.timestamp(), Integer.MAX_VALUE));
                }
            }
        }
        List<Permanent> own = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        synchronized (gameData.floatingEffects) {
            for (FloatingContinuousEffect floating : gameData.floatingEffects) {
                if (floating.effect() instanceof NoMaximumHandSizeEffect
                        && playerId.equals(floating.affectedPlayerId())
                        && own.stream().anyMatch(perm -> perm.getId().equals(floating.sourcePermanentId()))) {
                    stamps.add(new HandSizeStamp(floating.timestamp(), Integer.MAX_VALUE));
                }
            }
        }
        for (Map.Entry<UUID, List<Permanent>> battlefield : gameData.playerBattlefields.entrySet()) {
            for (Permanent perm : battlefield.getValue()) {
                boolean controlled = playerId.equals(battlefield.getKey());
                if (gameQueryService.getActiveStaticEffects(gameData, perm, battlefield.getKey()).stream()
                        .anyMatch(effect -> effect instanceof PlayersHaveNoMaximumHandSizeEffect
                                || controlled && effect instanceof NoMaximumHandSizeEffect)) {
                    stamps.add(new HandSizeStamp(perm.getTimestamp(), handSizePosition(gameData, perm)));
                }
            }
        }
        addGrantedNoMaximumHandSizeStamps(gameData, own, stamps);
        if (gameData.planechase != null) {
            for (var planarObject : gameData.planechase.faceUp) {
                if (planarObject.getCard().getStaticEffects().stream()
                        .anyMatch(PlayersHaveNoMaximumHandSizeEffect.class::isInstance)) {
                    stamps.add(new HandSizeStamp(planarObject.getTimestamp(), Integer.MAX_VALUE));
                }
            }
        }
        return stamps.stream().reduce((first, second) -> second.isNewerThan(first) ? second : first).orElse(null);
    }

    /**
     * Adds the permanents another object's static ability gives "you have no maximum hand size" (Nerd Rage). Computing
     * a static bonus can evaluate a condition that asks about maximum hand size: that nested query still sees the
     * effects themselves, but doesn't compute bonuses again.
     */
    private void addGrantedNoMaximumHandSizeStamps(GameData gameData, List<Permanent> own,
                                                   List<HandSizeStamp> stamps) {
        if (checkingGrantedHandSizeEffects.get()) {
            return;
        }
        checkingGrantedHandSizeEffects.set(true);
        try {
            for (Permanent perm : own) {
                GameQueryService.StaticBonus staticBonus = gameQueryService.computeStaticBonus(gameData, perm);
                if (staticBonus != null && staticBonus.grantedEffects().stream()
                        .anyMatch(NoMaximumHandSizeEffect.class::isInstance)) {
                    stamps.add(new HandSizeStamp(grantedAbilityTimestamp(gameData, perm), handSizePosition(gameData, perm)));
                }
            }
        } finally {
            checkingGrantedHandSizeEffects.remove();
        }
    }

    /**
     * The timestamp of the "no maximum hand size" ability granted to {@code host}: its own, or that of the Aura or
     * Equipment that grants it when that is later (CR 613.7a).
     */
    private long grantedAbilityTimestamp(GameData gameData, Permanent host) {
        return gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(attachment -> host.getId().equals(attachment.getAttachedTo()))
                .filter(attachment -> attachment.getCard().getStaticEffects().stream()
                        .anyMatch(effect -> effect instanceof GrantEffectEffect grant
                                && grant.effect() instanceof NoMaximumHandSizeEffect))
                .mapToLong(Permanent::getTimestamp)
                .reduce(host.getTimestamp(), Math::max);
    }
}
