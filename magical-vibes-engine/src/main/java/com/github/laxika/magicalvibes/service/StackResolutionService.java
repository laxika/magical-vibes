package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.PlayerSourceNextDamageShield;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.effect.DelayedExiledCardReturns;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReboundCastFromExileEffectHandler;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.SpellweaverVoluteEnterEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ChoiceContext.ResolvingSpellReplacementChoice;
import com.github.laxika.magicalvibes.model.effect.TriggeringSpellExile;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.SpellExileReplacement;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseBasicLandTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseManaValueParityOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePrimalClayFormOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.FlashCastWithCleanupSacrificeEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.NumberChoiceEffect;
import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SubtypeChoiceOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.YouAndOpponentChooseCardNamesOnEnterEffect;
import com.github.laxika.magicalvibes.model.event.VisualCueType;
import com.github.laxika.magicalvibes.model.rules.RoomEvent;
import com.github.laxika.magicalvibes.model.rules.SagaEvent;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.SagaChapterService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import com.github.laxika.magicalvibes.service.effect.CardAdvantagePostResolutionService;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.GraveyardReturnSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.event.VisualCueService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.paradigm.ParadigmService;
import com.github.laxika.magicalvibes.service.room.RoomNameSupport;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;



@Slf4j
@Service
public class StackResolutionService {

    private final BattlefieldEntryService battlefieldEntryService;

    private final SagaChapterService sagaChapterService;

    private final CloneService cloneService;

    private final GraveyardService graveyardService;

    private final LegendRuleService legendRuleService;

    private final StateBasedActionService stateBasedActionService;

    private final GameQueryService gameQueryService;

    private final TargetLegalityService targetLegalityService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.MutationSupport mutationSupport;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;

    private final GameLogService gameLogService;

    private final EffectResolutionService effectResolutionService;

    private final PlayerInputService playerInputService;

    private final TriggeredAbilityQueueService triggeredAbilityQueueService;

    private final CreatureControlService creatureControlService;

    private final StateTriggerService stateTriggerService;

    private final ExileService exileService;

    private final ParadigmService paradigmService;

    private final GraveyardReturnSupport graveyardReturnSupport;


    private final GameMutationCoordinator mutationCoordinator;

    private final CardRevealService cardRevealService;

    private final AttachmentTriggers attachmentTriggers;

    @org.springframework.beans.factory.annotation.Autowired
    private VisualCueService visualCueService;

    public StackResolutionService(BattlefieldEntryService battlefieldEntryService,
                                  SagaChapterService sagaChapterService,
                                  CloneService cloneService,
                                  GraveyardService graveyardService,
                                  LegendRuleService legendRuleService,
                                  StateBasedActionService stateBasedActionService,
                                  GameQueryService gameQueryService,
                                  TargetLegalityService targetLegalityService,
                                  GameLogService gameLogService,
                                  EffectResolutionService effectResolutionService,
                                  PlayerInputService playerInputService,
                                  TriggeredAbilityQueueService triggeredAbilityQueueService,
                                  CreatureControlService creatureControlService,
                                  StateTriggerService stateTriggerService,
                                  ExileService exileService,
                                  GraveyardReturnSupport graveyardReturnSupport,
                                  GameMutationCoordinator mutationCoordinator,
                                  CardRevealService cardRevealService,
                                  @Lazy AttachmentTriggers attachmentTriggers,
                                  @Lazy ParadigmService paradigmService) {
        this.battlefieldEntryService = battlefieldEntryService;
        this.sagaChapterService = sagaChapterService;
        this.cloneService = cloneService;
        this.graveyardService = graveyardService;
        this.legendRuleService = legendRuleService;
        this.stateBasedActionService = stateBasedActionService;
        this.gameQueryService = gameQueryService;
        this.targetLegalityService = targetLegalityService;
        this.gameLogService = gameLogService;
        this.effectResolutionService = effectResolutionService;
        this.playerInputService = playerInputService;
        this.triggeredAbilityQueueService = triggeredAbilityQueueService;
        this.creatureControlService = creatureControlService;
        this.stateTriggerService = stateTriggerService;
        this.exileService = exileService;
        this.graveyardReturnSupport = graveyardReturnSupport;
        this.mutationCoordinator = mutationCoordinator;
        this.cardRevealService = cardRevealService;
        this.attachmentTriggers = attachmentTriggers;
        this.paradigmService = paradigmService;
    }

    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private com.github.laxika.magicalvibes.service.effect.entryfx.LoseLifeEqualToLifeTotalAsEntersEffectHandler
            loseLifeAsEntersHandler;

    public void resolveTopOfStack(GameData gameData) {
        if (gameData.stack.isEmpty()) return;
        // Everything already on the stack has been through a priority window, so no later trigger
        // batch may reorder it (CR 603.3b).
        TriggeredAbilityQueueService.markTriggersOrdered(gameData);
        gameData.dropTriggerRecordInHand();
        if (gameData.pendingEffectResolutionEntry == null) {
            // No resolution is waiting, so none is parked behind a nested one: a nested resolution that was
            // abandoned leaves nothing for the next object to resume.
            gameData.parkedOuterResolutions.clear();
        }

        StackEntry entry = gameQueryService.stackUsesFirstInFirstOut(gameData)
                ? gameData.stack.getFirst()
                : gameData.stack.getLast();
        if (gameData.wordOfCommandAwaitingCardResolution && entry.getCard() != null
                && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(entry.getCard().getId())
                && gameData.mindControllerPlayerId() == null
                && gameData.wordOfCommandControllerPlayerId != null
                && gameData.wordOfCommandControlledPlayerId != null) {
            // Word of Command: "If the chosen card is cast as a spell, you control the player while
            // that spell is resolving."
            gameData.controlPlayer("Word of Command", null, gameData.wordOfCommandControllerPlayerId,
                    gameData.wordOfCommandControlledPlayerId, Duration.PERMANENT, false);
        }
        // CR 616.1f: Lich's "as this enters, you lose life" asks a Lich's Duel Mastery sacrifice's questions before
        // the permanent enters; the spell stays on the stack and resolves once they are answered.
        if (loseLifeAsEntersHandler != null && loseLifeAsEntersHandler.askBeforeResolving(gameData, entry)) {
            return;
        }
        // CR 608.2n: an instant or sorcery spell or an ability stays on the stack until the final part of its
        // resolution, so spells cast while it resolves can still target it.
        if (!isInstantOrSorcerySpell(entry) && !isAbility(entry)) {
            gameData.removeResolvingSpellFromStack(entry);
        }
        if (entry.getCard() != null && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY) {
            gameData.spellsMadeUncounterable.remove(entry.getCard().getId());
        }
        // CR 117.3b: the active player receives priority after a spell or ability resolves.
        gameData.resetPriorityToActivePlayer();

        // CR 603.8 — clean up state-trigger tracking when the ability leaves the stack
        stateTriggerService.cleanupResolvedStateTrigger(gameData, entry);

        // CR 603.7a: what this resolution schedules for later is its own delayed triggered ability, told from the
        // one another resolution of the same source creates.
        gameData.resolutionOrdinal++;
        // Track who controls the resolving spell/ability so that causation-sensitive triggers
        // (e.g. Sacred Ground) can tell whether a permanent left the battlefield because of an
        // opponent's spell or ability. Cleared once resolution finishes.
        gameData.currentlyResolvingControllerId = entry.getControllerId();
        gameData.currentlyResolvingTriggeredAbilityControllerId =
                entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY ? entry.getControllerId() : null;
        CardAdvantagePostResolutionService.snapshotBeforeResolution(gameData, entry);
        try {
            switch (entry.getEntryType()) {
                case CREATURE_SPELL -> resolveCreatureSpell(gameData, entry);
                case ENCHANTMENT_SPELL -> resolveEnchantmentSpell(gameData, entry);
                case ARTIFACT_SPELL -> resolveArtifactSpell(gameData, entry);
                case PLANESWALKER_SPELL -> resolvePlaneswalkerSpell(gameData, entry);
                case BATTLE_SPELL -> resolveBattleSpell(gameData, entry);
                case TRIGGERED_ABILITY, ACTIVATED_ABILITY, SORCERY_SPELL, INSTANT_SPELL ->
                        resolveSpellOrAbility(gameData, entry);
            }
        } finally {
            gameData.currentlyResolvingControllerId = null;
            gameData.currentlyResolvingTriggeredAbilityControllerId = null;
        }

        if (gameData.waitingForSubgame) return;
        if (gameData.pendingEffectResolutionEntry != null) {
            // An effect may pause after queuing a payment choice. Present that choice before
            // returning so its answer can resume the parked resolution.
            if (!gameData.interaction.isAwaitingInput() && !gameData.pendingMayAbilities.isEmpty()) {
                playerInputService.processNextMayAbility(gameData);
            }
            return;
        }
        if (!gameData.interaction.isAwaitingInput() && gameData.pendingMayAbilities.isEmpty()) {
            collectCardAdvantageTriggers(gameData, entry);
        }

        // Resolution-time may choices are part of the resolving ability, so present them before
        // state-based actions can orphan an Aura that the choice may move.
        if (!gameData.interaction.isAwaitingInput() && !gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return;
        }

        // If the ETB handler or a resolution-time may choice already set up a user interaction,
        // skip post-resolution SBA until the choice resolves.
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }

        if (resumeWordOfCommandIfReady(gameData)) {
            if (!gameData.pendingMayAbilities.isEmpty() || gameData.interaction.isAwaitingInput()) {
                if (!gameData.interaction.isAwaitingInput() && !gameData.pendingMayAbilities.isEmpty()) {
                    playerInputService.processNextMayAbility(gameData);
                }
                return;
            }
        }

        // Check SBA after resolution — creatures may have 0 toughness from effects (e.g. -1/-1)
        stateBasedActionService.performStateBasedActions(gameData);

        if (gameData.hasPendingInteraction(PermanentChoiceContext.TriggeredModalTrigger.class)) {
            triggeredAbilityQueueService.processNextTriggeredModalTrigger(gameData);
            if (gameData.interaction.isAwaitingInput()) {
                return;
            }
        }

        triggeredAbilityQueueService.beginStackDoorChoices(gameData);
        if (gameData.interaction.isAwaitingInput()) {
            return;
        }

        if (gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class)) {
            triggeredAbilityQueueService.processNextSagaChapterTarget(gameData);
            if (gameData.interaction.isAwaitingInput()) {
                return;
            }
        }

        if (gameData.hasPendingInteraction(PermanentChoiceContext.SagaChapterPlayerTarget.class)) {
            triggeredAbilityQueueService.processNextSagaChapterPlayerTarget(gameData);
            if (gameData.interaction.isAwaitingInput()) {
                return;
            }
        }

        PendingInteraction.EspersToMagiciteCreatureChoice reflexiveCopyChoice = gameData
                .pollPendingInteraction(PendingInteraction.EspersToMagiciteCreatureChoice.class);
        if (reflexiveCopyChoice != null) {
            interactionHandlerRegistry.begin(gameData, reflexiveCopyChoice);
            return;
        }

        if (!gameData.pendingMayAbilities.isEmpty()) {
            playerInputService.processNextMayAbility(gameData);
            return;
        }

        mutationCoordinator.invalidateAllPlayerViews(gameData);
    }

    /** Completes Word of Command after the card it controlled has finished resolving. */
    private boolean resumeWordOfCommandIfReady(GameData gameData) {
        StackEntry pendingEntry = gameData.wordOfCommandPendingResolutionEntry;
        if (pendingEntry == null || gameData.wordOfCommandCastingCard) {
            return false;
        }
        if (gameData.wordOfCommandAwaitingCardResolution
                && gameData.stack.stream().anyMatch(entry -> entry.getCard() != null
                && gameData.wordOfCommandCardId != null
                && gameData.wordOfCommandCardId.equals(entry.getCard().getId()))) {
            return false;
        }

        gameData.wordOfCommandAwaitingCardResolution = false;
        gameData.wordOfCommandPendingResolutionEntry = null;
        gameData.wordOfCommandCardId = null;
        if (gameData.wordOfCommandControllerPlayerId != null && gameData.wordOfCommandControlledPlayerId != null) {
            gameData.endPlayerControl(gameData.wordOfCommandControllerPlayerId,
                    gameData.wordOfCommandControlledPlayerId);
        }
        gameData.wordOfCommandControllerPlayerId = null;
        gameData.wordOfCommandControlledPlayerId = null;
        gameData.pendingEffectResolutionEntry = pendingEntry;
        gameData.pendingEffectResolutionIndex = gameData.wordOfCommandPendingResolutionIndex;
        gameData.wordOfCommandPendingResolutionIndex = 0;
        effectResolutionService.resolveEffectsFrom(gameData, pendingEntry,
                gameData.pendingEffectResolutionIndex);
        return true;
    }

    /** CR 702.146 / siege defeat: while cast transformed, the spell has back-face characteristics. */
    private static Card disturbCharacteristics(StackEntry entry, Card card) {
        if ((entry.isCastWithDisturb() || entry.isCastTransformed()) && card.getBackFaceCard() != null) {
            return card.getBackFaceCard();
        }
        return card;
    }

    /** Permanent enters with front-face identity; Disturb/siege-defeat flips current face to the back. */
    private Permanent createEnteringPermanent(GameData gameData, StackEntry entry, Card card, Card characteristics) {
        return createEnteringPermanent(gameData, entry, card, characteristics, false);
    }

    private Permanent createEnteringPermanent(GameData gameData, StackEntry entry, Card card, Card characteristics,
                                              boolean bestowAsAura) {
        Permanent perm = new Permanent(entry.getBestowOriginalCard() != null
                ? entry.getBestowOriginalCard() : entry.getPhysicalCard());
        if (entry.isCastFaceDown()) {
            if (entry.isCastWithDisguise()) {
                perm.setFaceDownAsDisguised();
            } else {
                perm.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            }
            if (entry.isFaceDownTurnsFaceUpOnDamageOrTap()) {
                perm.setTurnsFaceUpOnDamageOrTap(true);
            }
        }
        perm.setCastFromZone(entry.getSourceZone());
        perm.setCastFromAnotherPlayersHand(entry.getSourceZone() == Zone.HAND && !entry.wasCastFrom(Zone.HAND));
        if (entry.getSourceZone() == Zone.GRAVEYARD) {
            perm.setCastFromGraveyardOwnerId(entry.getOwnerId());
        }
        // What its permission and the payment for it granted the spell: the permanent enters with them alongside its
        // other entry counters, as one event.
        entry.getEnteringCounters().forEach(perm::enterWithCounters);
        if (entry.getAdditionalEnterCounters() > 0) {
            perm.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, entry.getAdditionalEnterCounters());
        }
        perm.setAlternativeCost(entry.getAlternativeCost());
        perm.setGrantedAlternativeCost(entry.isGrantedAlternativeCost());
        perm.setAlternateCostSacrificedToughness(entry.getSacrificedToughness());
        perm.setCastWithWarp(entry.isCastWithWarp());
        perm.setMadness(entry.isMadness());
        perm.setCollectEvidenceCostPaid(entry.isCollectEvidenceCostPaid());
        perm.setCastSacrificedCard(entry.getSacrificedCard() != null
                ? entry.getSacrificedCard() : entry.getSacrificedCardSnapshot());
        perm.setEscaped(entry.isCastWithEscape());
        perm.setWebSlingingReturnedCreatureManaValue(entry.getWebSlingingReturnedCreatureManaValue());
        perm.setEnteredFromZone(entry.getSourceZone());
        // CR 707.10: a copy of a spell put onto the stack was never cast, so the permanent it
        // resolves into didn't enter as the result of a cast spell either.
        perm.setCast(!entry.isCopy() || entry.isCastCopy());
        perm.setCastControllerId(entry.isCopy() && !entry.isCastCopy() ? null : entry.getCasterId());
        perm.setManaSpentToCast(entry.getManaSpentToCast());
        perm.setManaSpentByColorToCast(perm.isCast() ? entry.getManaSpentByColorToCast() : Map.of());
        perm.setRevealCardFromHandCostPaid(entry.isRevealCardFromHandCostPaid());
        perm.setWaterbendCostPaid(entry.isWaterbendCostPaid());
        perm.setControlledDragonAsCast(entry.isControlledDragonAsCast());
        perm.setGiftPromised(entry.isGiftPromised());
        perm.setDelvedCards(entry.getDelvedCards());
        // What the permanent shows as the source of what it gained as a spell; a face-down one had no name (CR 708.2).
        String spellName = entry.isCastFaceDown() ? StackEntry.FACE_DOWN_SPELL : card.getName();
        // Keywords the spell grants the permanent as it enters (Choreographed Sparks' hasty copy).
        if (!entry.getGrantedKeywordsOnEntry().isEmpty()) {
            gameData.addEffectOnPermanent(spellName, null, entry.getControllerId(),
                    new GrantKeywordEffect(Set.copyOf(entry.getGrantedKeywordsOnEntry()), Subjects.target()),
                    perm.getId(), Duration.UNTIL_END_OF_TURN);
        }
        // Keywords granted until the controller's next turn while the spell was on the stack (Jade Orb's hexproof).
        if (!entry.getUntilNextTurnKeywordsOnEntry().isEmpty()) {
            gameData.addEffectOnPermanent(spellName, null, entry.getControllerId(),
                    new GrantKeywordEffect(Set.copyOf(entry.getUntilNextTurnKeywordsOnEntry()), Subjects.target(),
                            Duration.UNTIL_YOUR_NEXT_TURN),
                    perm.getId(), Duration.UNTIL_YOUR_NEXT_TURN);
        }
        // Bloodthirst granted while the spell was on the stack (Bloodlord of Vaasgoth).
        perm.setGrantedBloodthirst(entry.getGrantedBloodthirst());
        // Devour granted while the spell was on the stack (Jund).
        perm.setGrantedDevour(entry.getGrantedDevour());
        // Abilities the spell grants the permanent as it enters (CR 611.2a): until end of turn, or indefinitely.
        entry.getGrantedAbilitiesOnEntry().forEach(ability -> gameData.grantAbilityToPermanent(spellName, null,
                entry.getControllerId(), ability, perm.getId(), Duration.UNTIL_END_OF_TURN));
        entry.getPersistentAbilitiesOnEntry().forEach(ability -> gameData.grantAbilityToPermanent(spellName, null,
                entry.getControllerId(), ability, perm.getId(), Duration.PERMANENT));
        // Mirage flash clause: cast at a time a sorcery couldn't have been cast, so its controller
        // sacrifices the permanent it becomes at the beginning of the next cleanup step.
        if (entry.isCastWhenSorceryCouldNotBeCast() && card.getStaticEffects().stream()
                .anyMatch(FlashCastWithCleanupSacrificeEffect.class::isInstance)) {
            perm.setSacrificeAtNextCleanup(true);
        }
        if (bestowAsAura) {
            perm.setCard(characteristics);
            perm.setBestow(true);
        } else if (!entry.isCastFaceDown() && card.getRoomDoorManaCosts().size() == 2) {
            // A Room spell is named for the door being cast; the permanent has both halves (CR 709.5, 709.5b).
            Card room = characteristics.createRuntimeCopy();
            room.setName(RoomNameSupport.combinedName(card));
            room.freeze();
            perm.setCard(room);
        } else if (entry.getPhysicalCard() != card) {
            perm.setCard(characteristics);
            if (entry.isCastTransformed() || entry.isCastWithDisturb()) {
                perm.setTransformed(true);
            }
        } else if ((entry.isCastWithDisturb() || entry.isCastTransformed()) && characteristics != card) {
            perm.setCard(characteristics);
            perm.setTransformed(true);
        }
        if (entry.isCopy()) {
            perm.becomeTokenFromCopiedSpell();
        }
        return perm;
    }

    /**
     * A permanent spell controlled by someone other than its owner (cast from an opponent's hand via Sen Triplets,
     * or a spell whose control changed) enters under its controller's control (CR 110.2): record the owner and the
     * control effect that keeps it there, so it doesn't fall back to its owner when another control effect ends.
     */
    private void keepWithNonOwnerController(GameData gameData, UUID controllerId, Permanent permanent,
                                            StackEntry entry) {
        UUID ownerId = entry.getOwnerIdOverride();
        if (entry.isCopy() || ownerId == null || ownerId.equals(controllerId)
                || !gameData.playerIds.contains(ownerId)
                || gameData.stolenCreatures.containsKey(permanent.getId())) {
            return;
        }
        graveyardReturnSupport.trackStolenCreature(gameData, permanent.getId(), controllerId, ownerId);
    }

    private void putResolvedPermanentOntoBattlefield(GameData gameData, UUID controllerId,
                                                     Permanent permanent, StackEntry entry) {
        if (entry.isEntersTapped()) {
            permanent.tap();
        }
        permanent.setRepeatedAdditionalCosts(entry.getRepeatedAdditionalCosts());
        if (permanent.isSacrificeAtNextCleanup()) {
            permanent.setSacrificeAtNextCleanup(false);
            gameData.temporaryGlobalTriggeredAbilities.add(
                    com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility.atNextStep(
                            com.github.laxika.magicalvibes.model.trigger.Triggers.cleanup(), entry.getControllerId(),
                            entry.getCard(), null, null,
                            new com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect(1,
                                    new com.github.laxika.magicalvibes.model.filter
                                            .PermanentIsSpecificPermanentPredicate(permanent.getId()),
                                    com.github.laxika.magicalvibes.model.effect.Subjects.eachPlayer())));
        }
        gameData.transferCardsExiledByPermanent(entry.getCard().getId(), permanent.getId());
        if (entry.getRepeatedAdditionalCosts().isEmpty() && entry.getConvokeCreatureIds().isEmpty()) {
            battlefieldEntryService.putPermanentOntoBattlefield(
                    gameData, controllerId, permanent, entry.getXValue(), entry.isKicked(), entry);
        } else {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, permanent,
                    entry.getXValue(), entry.isKicked(), entry.getRepeatedAdditionalCosts(),
                    entry.getConvokeCreatureIds().size(), entry);
        }
        if (gameQueryService.findPermanentById(gameData, permanent.getId()) == null) {
            return;
        }
        keepWithNonOwnerController(gameData, controllerId, permanent, entry);
        if (entry.isSuspendHasteOnEntry()) {
            gameData.addFloatingEffect(new com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect(
                    UUID.randomUUID(), entry.isCastFaceDown() ? StackEntry.FACE_DOWN_SPELL : entry.getCard().getName(),
                    permanent.getId(), controllerId,
                    new com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect(
                            Keyword.HASTE, com.github.laxika.magicalvibes.model.effect.Subjects.target(),
                            Duration.UNTIL_CONTROL_LOST),
                    permanent.getId(), null, null, Duration.UNTIL_CONTROL_LOST, 0));
        }
        if (entry.isDashCostPaid() && entry.getCard().getKeywords().contains(Keyword.DASH)) {
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(Triggers.endStep(
                    ActivePlayer.ANY), entry.getControllerId(), entry.getCard(), permanent.getId(), permanent.getId(),
                    com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect.self()));
        }
    }

    private void queueWarpExileIfPresent(GameData gameData, StackEntry entry, Permanent permanent) {
        if (entry.isCastWithWarp()
                && gameQueryService.findPermanentById(gameData, permanent.getId()) != null) {
            DelayedPermanentActions.schedule(gameData, entry,
                    new DelayedPermanentAction(permanent.getId(), DelayedPermanentActionKind.EXILE_WARPED_AT_END_STEP),
                    ActivePlayer.ANY);
        }
    }

    private void handleResolvedPermanentEtb(GameData gameData, UUID controllerId, Card card,
                                            UUID targetId, int etbMode, StackEntry entry) {
        int stackSizeBeforeEtb = gameData.stack.size();
        if (entry.getRepeatedAdditionalCosts().isEmpty() && entry.getConvokeCreatureIds().isEmpty()) {
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, controllerId, card,
                    targetId, true, etbMode, entry.getXValue(), entry.isKicked(), entry.getTargetIds());
        } else if (entry.getRepeatedAdditionalCosts().isEmpty()) {
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, controllerId, card,
                    targetId, true, etbMode, entry.getXValue(), entry.isKicked(), entry.getTargetIds(),
                    List.of(), entry.getConvokeCreatureIds());
        } else {
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, controllerId, card,
                    targetId, true, etbMode, entry.getXValue(), entry.isKicked(), entry.getTargetIds(),
                    entry.getRepeatedAdditionalCosts(), entry.getConvokeCreatureIds());
        }
        carrySacrificedCardToEtbEntries(gameData, card, entry, stackSizeBeforeEtb);
        if (entry.isGiftPromised()) {
            for (int i = stackSizeBeforeEtb; i < gameData.stack.size(); i++) {
                StackEntry triggeredEntry = gameData.stack.get(i);
                if (triggeredEntry.getCard() != null && card.getId().equals(triggeredEntry.getCard().getId())) {
                    triggeredEntry.setGiftPromised(true);
                }
            }
        }
    }

    private void processResolvedPermanentEtb(GameData gameData, UUID controllerId, Card card,
                                             UUID targetId, StackEntry entry) {
        // A noncreature permanent's "as this enters, choose a player / a creature" is asked before its entry
        // abilities, as a creature's is (the answer goes on with them); an Aura's "as this becomes attached" abilities
        // apply once those choices are made (Metamorphic Alteration's copy of the chosen creature).
        Permanent entering = gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(card.getId())
                        || permanent.getOriginalCard().getId().equals(card.getId()))
                .findFirst().orElse(null);
        if (battlefieldEntryService.beginPlayerChoiceAsEnters(gameData, controllerId, card, entering, targetId,
                true, entry.getXValue(), entry.getXValue(), entry.isKicked(), entry.getTargetIds(),
                entry.getRepeatedAdditionalCosts(), entry.getConvokeCreatureIds())
                || battlefieldEntryService.beginPermanentChoiceAsEnters(gameData, controllerId, card, entering,
                targetId, true, entry.getXValue(), entry.getXValue(), entry.isKicked(), entry.getTargetIds(),
                entry.getRepeatedAdditionalCosts(), entry.getConvokeCreatureIds())) {
            return;
        }
        attachmentTriggers.auraEnteredAttached(gameData, entering);
        int stackSizeBeforeEtb = gameData.stack.size();
        if (entry.getRepeatedAdditionalCosts().isEmpty() && entry.getConvokeCreatureIds().isEmpty()) {
            battlefieldEntryService.processCreatureETBEffects(gameData, controllerId, card, targetId,
                    true, entry.getXValue(), entry.getXValue(), entry.isKicked(), entry.getTargetIds());
        } else if (entry.getRepeatedAdditionalCosts().isEmpty()) {
            battlefieldEntryService.processCreatureETBEffects(gameData, controllerId, card, targetId,
                    true, entry.getXValue(), entry.getXValue(), entry.isKicked(), entry.getTargetIds(),
                    List.of(), entry.getConvokeCreatureIds());
        } else {
            battlefieldEntryService.processCreatureETBEffects(gameData, controllerId, card, targetId,
                    true, entry.getXValue(), entry.getXValue(), entry.isKicked(), entry.getTargetIds(),
                    entry.getRepeatedAdditionalCosts(), entry.getConvokeCreatureIds());
        }
        carrySacrificedCardToEtbEntries(gameData, card, entry, stackSizeBeforeEtb);
        if (entry.isGiftPromised()) {
            for (int i = stackSizeBeforeEtb; i < gameData.stack.size(); i++) {
                StackEntry triggeredEntry = gameData.stack.get(i);
                if (triggeredEntry.getCard() != null && card.getId().equals(triggeredEntry.getCard().getId())) {
                    triggeredEntry.setGiftPromised(true);
                }
            }
        }
    }

    private void carrySacrificedCardToEtbEntries(GameData gameData, Card card,
                                                  StackEntry sourceEntry, int stackSizeBeforeEtb) {
        Card sacrificedCard = sourceEntry.getSacrificedCard() != null
                ? sourceEntry.getSacrificedCard() : sourceEntry.getSacrificedCardSnapshot();
        if (sacrificedCard == null) {
            return;
        }
        for (int i = stackSizeBeforeEtb; i < gameData.stack.size(); i++) {
            StackEntry triggeredEntry = gameData.stack.get(i);
            if (triggeredEntry.getCard() != null && card.getId().equals(triggeredEntry.getCard().getId())) {
                triggeredEntry.setSacrificedCardId(sourceEntry.getSacrificedCardId());
                triggeredEntry.setSacrificedCardSnapshot(sacrificedCard);
                triggeredEntry.setSacrificedCard(sacrificedCard);
            }
        }
    }

    /**
     * Flashback/Disturb spells that leave the stack without resolving are exiled
     * (CR 702.33a / back-face exile replacement for Disturb). Siege-defeat casts use normal GY.
     */
    private void disposeFizzledPermanentSpell(GameData gameData, StackEntry entry, Card card) {
        UUID ownerId = entry.getOwnerId();
        Card physicalCard = entry.getPhysicalCard();
        gameData.spellColorOverrides.remove(physicalCard.getId());
        gameData.endSpellColorUntilEndOfTurn(physicalCard.getId());
        gameData.spellTextReplacements.remove(physicalCard.getId());
        gameData.clearSpellEntryGrants(card.getId());
        gameData.spellGrantedSubtypesOnEntry.remove(card.getId());
        if (entry.isPutOnBottomOfOwnersLibraryInsteadOfGraveyard()) {
            gameData.playerDecks.get(ownerId).add(physicalCard);
        } else if (entry.isCastWithFlashback() || entry.isCastWithDisturb()
                || entry.isExileInsteadOfGraveyard()) {
            exileService.exileCard(gameData, ownerId, physicalCard);
        } else {
            graveyardService.addCardToGraveyardFromSpell(gameData, ownerId, physicalCard,
                    entry.getControllerId());
        }
    }

    /**
     * Starts the "as this permanent enters, choose a card name" choice (CR 614.1c) if {@code card} has
     * one, first granting whatever hand access the effect specifies. Returns {@code false} when there is
     * no such effect, or when the effect restricts the name to opponents' revealed cards and they hold
     * none — in both cases the caller lets the permanent enter right away.
     */
    private boolean beginChooseCardNameOnEnter(GameData gameData, UUID controllerId, Card card) {
        return beginChooseCardNameOnEnter(gameData, controllerId, card, null);
    }

    private boolean beginChooseCardNameOnEnter(
            GameData gameData, UUID controllerId, Card card, UUID attachedTo) {
        ChooseCardNameOnEnterEffect effect = card.getStaticEffects().stream()
                .filter(e -> e instanceof ChooseCardNameOnEnterEffect)
                .map(e -> (ChooseCardNameOnEnterEffect) e)
                .findFirst().orElse(null);
        if (effect == null) {
            return false;
        }
        switch (effect.handAccess()) {
            case LOOK_AT_OPPONENT_HAND -> cardRevealService.lookAtOpponentHand(gameData, controllerId);
            case REVEAL_OPPONENT_HAND -> gameData.playerIds.stream()
                    .filter(playerId -> !playerId.equals(controllerId))
                    .forEach(playerId -> cardRevealService.revealHandToAllPlayers(gameData, playerId));
            case NONE -> {
            }
        }
        boolean restrictToRevealedCards =
                effect.handAccess() == ChooseCardNameOnEnterEffect.HandAccess.REVEAL_OPPONENT_HAND;
        if (effect.nonbasicLandOnly()) {
            return playerInputService.beginCardNameChoice(
                    gameData, controllerId, card, effect.excludedTypes(), restrictToRevealedCards,
                    true, attachedTo);
        }
        if (effect.requiredType() != null) {
            return playerInputService.beginCardNameChoice(
                    gameData, controllerId, card, effect.excludedTypes(), restrictToRevealedCards,
                    false, attachedTo, effect.requiredType());
        }
        return playerInputService.beginCardNameChoice(
                gameData, controllerId, card, effect.excludedTypes(), restrictToRevealedCards,
                false, attachedTo);
    }

    private boolean beginChooseCardTypeOnEnter(GameData gameData, UUID controllerId, Card card) {
        ChooseCardTypeOnEnterEffect effect = card.getStaticEffects().stream()
                .filter(e -> e instanceof ChooseCardTypeOnEnterEffect)
                .map(e -> (ChooseCardTypeOnEnterEffect) e)
                .findFirst().orElse(null);
        if (effect == null) {
            return false;
        }
        if (effect.lookAtOpponentHand()) {
            cardRevealService.lookAtOpponentHand(gameData, controllerId);
        }
        playerInputService.beginCardTypeOnEnterChoice(gameData, controllerId, card, effect.excludedTypes());
        return true;
    }

    private void resolveCreatureSpell(GameData gameData, StackEntry entry) {
        emitSpellResolved(gameData, entry);
        if (exileWithRebound(gameData, entry)) {
            return;
        }

        // Buyback on a creature (Innocuous Insect) returns it as it resolves,
        // before it can enter the battlefield.
        if (entry.isBuyback()) {
            if (!entry.isCopy()) {
                gameData.addCardToHand(entry.getOwnerId(), entry.getPhysicalCard());
                gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                        " is returned to its owner's hand."));
            }
            return;
        }

        Card card = entry.getCard();
        Card characteristics = disturbCharacteristics(entry, card);
        UUID controllerId = entry.getControllerId();

        if (entry.isCastWithMutate() && mutationSupport.beginResolvingMutation(gameData, entry)) {
            return;
        }

        // CR 614.12: an "enter as a copy" choice is made by the player the creature will enter under,
        // after control-changing replacements such as Gather Specimens' have applied.
        UUID enteringControllerId = characteristics.hasType(CardType.CREATURE)
                ? gameQueryService.resolveGatherSpecimensController(gameData, controllerId)
                : controllerId;
        if (!entry.isCastFaceDown() && cloneService.prepareCloneReplacementEffect(
                gameData, enteringControllerId, characteristics, entry.getTargetId(), entry.getXValue(),
                entry.getManaSpentToCast(), entry.getPhysicalCard(), characteristics != card)) {
            return;
        }

        // "As enters" card name choice (e.g. Meddling Mage) — name must be chosen BEFORE the
        // permanent enters the battlefield (MTG Rule 614.1c)
        if (!entry.isCastFaceDown()
                && (beginChooseCardNameOnEnter(gameData, controllerId, card)
                || beginChooseCardTypeOnEnter(gameData, controllerId, card))) {
            return;
        }

        Permanent perm = createEnteringPermanent(gameData, entry, card, characteristics);
        // CR 609.7a: a shield chosen for this permanent spell now tracks the permanent it became, so a later
        // bounce and recast of the same card (a new object) is not shielded.
        UUID spellCardId = entry.getCard().getId();
        gameData.updateShields(PlayerSourceNextDamageShield.class, shield -> spellCardId.equals(shield.sourceId())
                ? shield.withSourceId(perm.getId()) : shield);
        perm.setChosenSubtype(entry.getBeholdChosenSubtype());
        // Carry the zone the spell was cast from so an "if cast from a graveyard, it enters with …
        // counters" as-enters replacement (e.g. Worldheart Phoenix) can gate on it during entry.
        // (castFromZone already set in createEnteringPermanent)

        // Gather Specimens (CR 614.1): if this creature would enter under an opponent's control, it
        // enters under the gatherer's control instead. Resolve up front so the log, ETB triggers, and
        // legend check below all attribute to the effective controller.
        controllerId = battlefieldEntryService.resolveEnteringController(gameData, controllerId, perm);

        // "Enters with … counters" replacement effects (MTG Rule 614.1c) are applied during
        // battlefield entry; pass the spell's cast context (X paid, kicked) along.
        perm.setCollectEvidenceCostPaid(entry.isCollectEvidenceCostPaid());
        putResolvedPermanentOntoBattlefield(gameData, controllerId, perm, entry);
        if (gameQueryService.findPermanentById(gameData, perm.getId()) == null) {
            return;
        }
        if (entry.isCastWithEscape()) {
            entry.getEscapeExiledCardIds().forEach(cardId ->
                    gameData.associateExiledCardWithSource(cardId, perm.getId()));
        }
        applySneakAttackState(perm, entry);
        if (entry.isCastWithWarp()) {
            DelayedPermanentActions.schedule(gameData, entry,
                    new DelayedPermanentAction(perm.getId(), DelayedPermanentActionKind.EXILE_WARPED_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        gameData.transferCardsExiledByPermanent(entry.getPhysicalCard().getId(), perm.getId());
        registerBeheldCardReturn(gameData, entry, perm);
        // Carry evoke cast context to the permanent so its evoke sacrifice ETB trigger can gate on it.
        perm.setEvoked(entry.isEvoked());
        // Carry prowl cast context so an "if its prowl cost was paid" ETB trigger can gate on it.
        perm.setProwl(entry.isProwl());
        perm.setMadness(entry.isMadness());
        // Carry spectacle cast context so spectacle-dependent ETB effects can select their branch.
        perm.setSpectacle(entry.isSpectacle());

        // After putPermanentOntoBattlefield, the permanent's card may have been replaced by
        // a copy (e.g. Essence of the Wild). Use the permanent's current card for ETB processing
        // and logging so that the copy's characteristics are used, not the original's.
        Card enteredCard = perm.getCard();

        String playerName = gameData.playerIdToName.get(controllerId);
        if (perm.isFaceDown()) {
            gameLogService.append(gameData, GameLog.text(playerName + " puts a card onto the battlefield face down."));
        } else if (hasEnterWithCountersEffect(enteredCard, CounterType.PLUS_ONE_PLUS_ONE) && perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                    enteredCard, perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) + " +1/+1 counters", playerName));
        } else if (perm.getCounterCount(CounterType.WISH) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                    enteredCard, perm.getCounterCount(CounterType.WISH) + " wish counters", playerName));
        } else {
            logEnterBattlefield(gameData, enteredCard, controllerId);
        }

        NumberChoiceEffect numberChoice = enteredCard.getStaticEffects().stream()
                .filter(NumberChoiceEffect.class::isInstance)
                .map(NumberChoiceEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (numberChoice != null && !numberChoice.chooseRandomly()) {
            playerInputService.beginNumberChoice(gameData, controllerId, perm.getId(),
                    numberChoice.minNumber(), numberChoice.maxNumber());
        }

        // "As enters" phylactery counter placement — replacement effect (MTG Rule 614.1c),
        // happens as part of the entering process before state-based actions are checked.
        boolean awaitingEntryMayChoice = gameData.interaction.activeInteraction()
                instanceof PendingInteraction.MayAbilityChoice;
        if (!perm.isFaceDown()
                && (!gameData.interaction.isAwaitingInput() || awaitingEntryMayChoice)) {
            int etbMode = entry.getXValue();
            handleResolvedPermanentEtb(gameData, controllerId, enteredCard, entry.getTargetId(), etbMode, entry);
        } else if (perm.isFaceDown()) {
            battlefieldEntryService.processFaceDownCreatureETBTriggers(gameData, controllerId, enteredCard);
        }
        checkLegendRuleIfIdle(gameData, controllerId);
    }

    private void applySneakAttackState(Permanent permanent, StackEntry entry) {
        if (entry.isAlternateCost() && entry.getAttackedTargetId() != null) {
            permanent.setAttacking(true);
            permanent.setAttackTarget(entry.getAttackedTargetId());
        }
    }

    private void registerBeheldCardReturn(GameData gameData, StackEntry entry, Permanent source) {
        Card beheldCard = entry.getBeheldCard();
        if (beheldCard == null || gameData.findExiledCard(beheldCard.getId()) == null) {
            return;
        }
        UUID ownerId = entry.getBeheldCardOwnerId() != null
                ? entry.getBeheldCardOwnerId() : entry.getControllerId();
        gameData.addExileReturnOnPermanentLeave(source.getId(),
                new PendingExileReturn(beheldCard, ownerId, false, true));
        entry.setBeheldCard(null);
        entry.setBeheldCardOwnerId(null);
    }

    /**
     * Whether the card has an "enters with … counters" replacement effect of the given counter
     * type, bare or wrapped in a {@link ConditionalEffect} ("if kicked", "Raid —"). Used only to
     * pick the entry log message; the counters themselves are applied during battlefield entry.
     */
    private boolean hasEnterWithCountersEffect(Card card, CounterType type) {
        return card.getStaticEffects().stream()
                .anyMatch(e -> (e instanceof EnterWithCountersEffect enterWith && enterWith.type() == type)
                        || (e instanceof ConditionalEffect conditional
                        && conditional.wrapped() instanceof EnterWithCountersEffect wrapped
                        && wrapped.type() == type));
    }

    /**
     * Resolves a reanimation Aura spell by putting it onto the battlefield attached to its creature
     * card in a graveyard. Its enter-the-battlefield ability performs the reanimation later.
     */
    private void resolveReanimationAura(GameData gameData, StackEntry entry, Card card, UUID controllerId) {
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, entry.getTargetId());
        if (graveyardCard == null || !graveyardCard.hasType(CardType.CREATURE)) {
            gameLogService.append(gameData, GameLog.builder()
                    .card(card)
                    .text(" fizzles (enchanted creature card no longer in a graveyard).")
                    .build());
            graveyardService.addCardToGraveyardFromSpell(gameData, entry.getOwnerId(), card,
                    entry.getControllerId());
            log.info("Game {} - {} fizzles, reanimation target {} not in graveyard", gameData.id, card.getName(), entry.getTargetId());
            return;
        }
        emitSpellResolved(gameData, entry);

        Permanent auraPerm = createEnteringPermanent(gameData, entry, card, card);
        auraPerm.setAttachedTo(graveyardCard.getId());
        putResolvedPermanentOntoBattlefield(gameData, controllerId, auraPerm, entry);
        queueWarpExileIfPresent(gameData, entry, auraPerm);

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.builder()
                .card(card)
                .text(" enters the battlefield attached to ")
                .card(graveyardCard)
                .text(" under " + playerName + "'s control.")
                .build());
        log.info("Game {} - {} enters attached to {} in a graveyard for {}",
                gameData.id, card.getName(), graveyardCard.getName(), playerName);
        processResolvedPermanentEtb(gameData, controllerId, card, null, entry);
    }

    /** Whether {@code card} is an Aura that enters attached to an instant card in a graveyard (Spellweaver Volute). */
    private static boolean isSpellweaverVolute(Card card) {
        return card.getSpellEffects().stream().anyMatch(SpellweaverVoluteEnterEffect.class::isInstance)
                || card.getOwnEntryEffects().stream().anyMatch(SpellweaverVoluteEnterEffect.class::isInstance);
    }

    private void resolveSpellweaverVoluteAura(GameData gameData, StackEntry entry,
                                              Card card, Card characteristics, UUID controllerId) {
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, entry.getTargetId());
        if (graveyardCard == null || !graveyardCard.hasType(CardType.INSTANT)) {
            gameLogService.append(gameData, GameLog.builder()
                    .card(characteristics)
                    .text(" fizzles (enchanted instant card is no longer in a graveyard).")
                    .build());
            disposeFizzledPermanentSpell(gameData, entry, card);
            return;
        }
        emitSpellResolved(gameData, entry);

        Permanent aura = createEnteringPermanent(gameData, entry, card, characteristics);
        aura.setAttachedTo(graveyardCard.getId());
        putResolvedPermanentOntoBattlefield(gameData, controllerId, aura, entry);

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.builder()
                .card(characteristics)
                .text(" enters the battlefield attached to ")
                .card(graveyardCard)
                .text(" in a graveyard under " + playerName + "'s control.")
                .build());
        log.info("Game {} - {} enters attached to {} in a graveyard for {}",
                gameData.id, characteristics.getName(), graveyardCard.getName(), playerName);
        processResolvedPermanentEtb(gameData, controllerId, characteristics, entry.getTargetId(), entry);
    }

    private void resolveEnchantmentSpell(GameData gameData, StackEntry entry) {
        if (exileWithRebound(gameData, entry)) {
            emitSpellResolved(gameData, entry);
            return;
        }

        Card card = entry.getCard();
        UUID controllerId = entry.getControllerId();
        // CR 702.146: a spell cast via Disturb has the characteristics of its back face while on the stack.
        Card characteristics = disturbCharacteristics(entry, card);

        // Don't Worry About It enchants a card that remains in its controller's hand.
        if (characteristics.isAura() && entry.getTargetZone() == Zone.HAND && entry.getTargetId() != null) {
            Card handCard = gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                    .filter(candidate -> candidate.getId().equals(entry.getTargetId()))
                    .findFirst().orElse(null);
            if (handCard == null) {
                gameLogService.append(gameData, GameLog.builder()
                        .card(characteristics)
                        .text(" fizzles (enchanted card is no longer in its owner's hand).")
                        .build());
                disposeFizzledPermanentSpell(gameData, entry, card);
            } else {
                emitSpellResolved(gameData, entry);
                Permanent aura = createEnteringPermanent(gameData, entry, card, characteristics);
                aura.setAttachedTo(handCard.getId());
                putResolvedPermanentOntoBattlefield(gameData, controllerId, aura, entry);
                queueWarpExileIfPresent(gameData, entry, aura);
                processResolvedPermanentEtb(gameData, controllerId, characteristics, entry.getTargetId(), entry);
            }
            return;
        }

        if (cloneService.prepareCloneReplacementEffect(gameData, controllerId, characteristics, entry.getTargetId(),
                entry.getXValue())) {
            emitSpellResolved(gameData, entry);
            return;
        }

        // Reanimation Aura that enchants a creature card in a graveyard (e.g. Animate Dead): return
        // the enchanted card to the battlefield under the Aura's controller and attach the Aura to it.
        if (characteristics.isAura() && entry.getTargetZone() == Zone.GRAVEYARD && entry.getTargetId() != null) {
            if (isSpellweaverVolute(characteristics)) {
                resolveSpellweaverVoluteAura(gameData, entry, card, characteristics, controllerId);
            } else {
                resolveReanimationAura(gameData, entry, card, controllerId);
            }
            return;
        }

        if (entry.getBestowOriginalCard() != null
                && (entry.getTargetId() == null
                || targetLegalityService.isTargetIllegalOnResolution(gameData, entry))) {
            emitSpellResolved(gameData, entry);
            resolveBestowAsCreature(gameData, entry, controllerId);
            return;
        }

        // Aura that enchants a player (e.g. Curses)
        if (characteristics.isAura() && characteristics.isEnchantPlayer() && entry.getTargetId() != null) {
            UUID targetPlayerId = entry.getTargetId();
            if (!gameData.playerIds.contains(targetPlayerId)) {
                gameLogService.append(gameData, GameLog.builder()
                        .card(characteristics)
                        .text(" fizzles (enchanted player no longer in the game).")
                        .build());
                disposeFizzledPermanentSpell(gameData, entry, card);
                log.info("Game {} - {} fizzles, target player {} no longer in game", gameData.id, characteristics.getName(), targetPlayerId);
            } else if (beginChooseCardNameOnEnter(gameData, controllerId, card, targetPlayerId)) {
                emitSpellResolved(gameData, entry);
                return;
            } else {
                emitSpellResolved(gameData, entry);
                Permanent perm = createEnteringPermanent(gameData, entry, card, characteristics);
                perm.setAttachedTo(targetPlayerId);
                putResolvedPermanentOntoBattlefield(gameData, controllerId, perm, entry);
                queueWarpExileIfPresent(gameData, entry, perm);

                String targetPlayerName = gameData.playerIdToName.get(targetPlayerId);
                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.builder()
                        .card(characteristics)
                        .text(" enters the battlefield attached to " + targetPlayerName + " under " + playerName + "'s control.")
                        .build());
                log.info("Game {} - {} resolves, attached to player {} for {}", gameData.id, characteristics.getName(), targetPlayerName, playerName);
                processResolvedPermanentEtb(gameData, controllerId, characteristics, targetPlayerId, entry);
            }
        // Aura fizzles if its target is no longer on the battlefield
        } else if (characteristics.isAuraThatRequiresAttachment() && entry.getTargetId() != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, entry.getTargetId());
            if (target == null || targetLegalityService.isTargetIllegalOnResolution(gameData, entry)) {
                gameLogService.append(gameData, GameLog.builder()
                        .card(characteristics)
                        .text(" fizzles (Aura target is no longer legal).")
                        .build());
                disposeFizzledPermanentSpell(gameData, entry, card);

                log.info("Game {} - {} fizzles, target {} no longer exists", gameData.id, characteristics.getName(), entry.getTargetId());
            } else if (beginChooseCardNameOnEnter(gameData, controllerId, card, entry.getTargetId())) {
                emitSpellResolved(gameData, entry);
                return;
            } else {
                emitSpellResolved(gameData, entry);
                Permanent perm = createEnteringPermanent(
                        gameData, entry, card, characteristics, entry.getBestowOriginalCard() != null);
                perm.setAttachedTo(entry.getTargetId());
                putResolvedPermanentOntoBattlefield(gameData, controllerId, perm, entry);
                queueWarpExileIfPresent(gameData, entry, perm);

                String playerName = gameData.playerIdToName.get(controllerId);
                gameLogService.append(gameData, GameLog.builder()
                        .card(characteristics)
                        .text(" enters the battlefield attached to ")
                        .card(target.getCard())
                        .text(" under " + playerName + "'s control.")
                        .build());
                log.info("Game {} - {} resolves, attached to {} for {}", gameData.id, characteristics.getName(), target.getCard().getName(), playerName);

                // Handle control-changing auras (e.g., Persuasion): a WHILE_ATTACHED floating
                // layer-2 control effect keyed to the aura permanent
                CardEffect controlEffect = characteristics.getStaticEffects().stream()
                        .filter(e -> e instanceof ControlEnchantedCreatureEffect)
                        .findFirst()
                        .orElse(null);
                if (controlEffect != null) {
                    creatureControlService.applyControlEffect(gameData, controllerId, target,
                            controlEffect, Duration.WHILE_ATTACHED,
                            perm.getId(), characteristics.getName());
                }

                // Check if aura has "as enters" basic land type choice (e.g. Convincing Mirage)
                if (maybeBeginBasicLandTypeChoice(gameData, controllerId, characteristics)) {
                    gameData.interaction.setPendingAuraResolutionEntry(entry);
                }

                // Check if aura has "as enters, choose a color" (e.g. Prismatic Ward)
                ChooseColorEffect auraColorChoice = characteristics.getStaticEffects().stream()
                        .filter(e -> e instanceof ChooseColorEffect)
                        .map(e -> (ChooseColorEffect) e)
                        .findFirst().orElse(null);
                if (auraColorChoice != null) {
                    List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
                    Permanent justEntered = bf.get(bf.size() - 1);
                    playerInputService.beginColorChoice(gameData, controllerId, justEntered.getId(), null,
                            auraColorChoice);
                }

                // Process aura ETB effects (e.g., Volition Reins)
                if (!gameData.interaction.isAwaitingInput()) {
                    processResolvedPermanentEtb(gameData, controllerId, characteristics, entry.getTargetId(), entry);
                }
            }
        } else {
            emitSpellResolved(gameData, entry);
            // "As enters" card name choice (e.g. Nevermore) — name must be chosen
            // BEFORE the permanent enters the battlefield (MTG Rule 614.1c)
            if (beginChooseCardNameOnEnter(gameData, controllerId, card)
                    || beginChooseCardTypeOnEnter(gameData, controllerId, card)) {
                return;
            }

            // "As this enters, you and an opponent each choose a card name" (Null Chamber) — both
            // names are chosen before the permanent enters (CR 614.1c); the controller names first.
            boolean dualNameChoice = card.getStaticEffects().stream()
                    .anyMatch(e -> e instanceof YouAndOpponentChooseCardNamesOnEnterEffect);
            if (dualNameChoice) {
                playerInputService.beginDualCardNameChoice(gameData,
                        new ChoiceContext.DualCardNameChoice(card, controllerId, controllerId, null));
                return;
            }

            Card enteringCharacteristics = characteristics;
            if (card.getSelectedRoomDoor() != null && characteristics.getTargetGroups().isEmpty()) {
                enteringCharacteristics = characteristics.createRuntimeCopy();
                // The door abilities' effects as the card bound them to their target groups.
                enteringCharacteristics.appendSpellTargetingForEffectsFrom(entry.getPhysicalCard(),
                        WatchedAbilities.rawEffects(entry.getPhysicalCard().getTriggeredAbilities().stream()
                                .filter(ability -> ability.hasWatchedTrigger(Triggers.doorUnlocked()))
                                .toList()));
            }
            Permanent enchPerm = createEnteringPermanent(gameData, entry, card, enteringCharacteristics);
            if (card.getSelectedRoomDoor() != null) {
                enchPerm.unlockRoomDoor(card.getSelectedRoomDoor());
            }
            // Pass cast X / kicked so "enters with X counters" replacements and ETB triggers that
            // read XValue (e.g. The Meathook Massacre) see the paid X.
            putResolvedPermanentOntoBattlefield(gameData, controllerId, enchPerm, entry);
            if (card.getSelectedRoomDoor() != null) {
                gameData.rulesEvents.occur(new RoomEvent.DoorUnlocked(enchPerm, controllerId, card.getSelectedRoomDoor()));
            }
            queueWarpExileIfPresent(gameData, entry, enchPerm);
            Card enteredCard = enchPerm.getCard();
            logEnterBattlefield(gameData, enteredCard, controllerId);

            // Saga ETB: place first lore counter and trigger chapter I (CR 715.3a)
            if (enteredCard.isSaga()) {
                sagaChapterService.initializeSaga(gameData, enchPerm, enteredCard, controllerId);
            }

            // Check if enchantment has "as enters" color choice
            ChooseColorEffect enchantmentColorChoice = enteredCard.getStaticEffects().stream()
                    .filter(e -> e instanceof ChooseColorEffect)
                    .map(e -> (ChooseColorEffect) e)
                    .findFirst().orElse(null);
            if (enchantmentColorChoice != null) {
                List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
                Permanent justEntered = bf.get(bf.size() - 1);
                playerInputService.beginColorChoice(gameData, controllerId, justEntered.getId(), null,
                        enchantmentColorChoice);
            }

            // Check if enchantment has "as enters" basic land type choice (e.g. Illusionary Terrain)
            maybeBeginBasicLandTypeChoice(gameData, controllerId, card);

            // Check if enchantment has "as enters" creature type choice (e.g. Xenograft)
            SubtypeChoiceOnEnterEffect subtypeChoice = enteredCard.getStaticEffects().stream()
                    .filter(SubtypeChoiceOnEnterEffect.class::isInstance)
                    .map(SubtypeChoiceOnEnterEffect.class::cast)
                    .findFirst()
                    .orElse(null);
            if (subtypeChoice != null) {
                List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
                Permanent justEntered = bf.get(bf.size() - 1);
                playerInputService.beginSubtypeChoice(gameData, controllerId, justEntered.getId(), subtypeChoice);
            }

            // Check if enchantment has "as enters, choose odd or even" (Ashling's Prerogative)
            boolean needsParityChoice = enteredCard.getStaticEffects().stream()
                    .anyMatch(e -> e instanceof ChooseManaValueParityOnEnterEffect);
            if (needsParityChoice) {
                List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
                Permanent justEntered = bf.get(bf.size() - 1);
                playerInputService.beginManaValueParityChoice(gameData, controllerId, justEntered.getId());
            }

            // Process general ETB effects (e.g., token creation, exile-until-leaves).
            // Pass cast X as etbMode so the ETB stack entry snapshots it for XValue amounts.
            if (!gameData.interaction.isAwaitingInput()) {
                processResolvedPermanentEtb(gameData, controllerId, enteredCard, entry.getTargetId(), entry);
            }

            checkLegendRuleIfIdle(gameData, controllerId);
        }
    }

    private void resolveBestowAsCreature(GameData gameData, StackEntry entry, UUID controllerId) {
        Card card = entry.getBestowOriginalCard();
        if (beginChooseCardNameOnEnter(gameData, controllerId, card)) {
            return;
        }

        Permanent perm = createEnteringPermanent(gameData, entry, card, card);
        controllerId = battlefieldEntryService.resolveEnteringController(gameData, controllerId, perm);
        putResolvedPermanentOntoBattlefield(gameData, controllerId, perm, entry);
        queueWarpExileIfPresent(gameData, entry, perm);
        Card enteredCard = perm.getCard();
        logEnterBattlefield(gameData, enteredCard, controllerId);
        handleResolvedPermanentEtb(gameData, controllerId, enteredCard, null, entry.getXValue(), entry);
        checkLegendRuleIfIdle(gameData, controllerId);
    }

    private void resolveArtifactSpell(GameData gameData, StackEntry entry) {
        if (entry.isCastFaceDown()) {
            resolveCreatureSpell(gameData, entry);
            return;
        }
        emitSpellResolved(gameData, entry);
        if (exileWithRebound(gameData, entry)) {
            return;
        }

        Card card = entry.getCard();
        Card characteristics = disturbCharacteristics(entry, card);
        UUID controllerId = entry.getControllerId();

        if (cloneService.prepareCloneReplacementEffect(gameData, controllerId, characteristics, entry.getTargetId(),
                entry.getXValue())) {
            return;
        }

        // "As enters" card name choice (e.g. Pithing Needle, Phyrexian Revoker, Sorcerous Spyglass)
        // — name must be chosen BEFORE the permanent enters the battlefield (MTG Rule 614.1c)
        if (beginChooseCardNameOnEnter(gameData, controllerId, characteristics)
                || beginChooseCardTypeOnEnter(gameData, controllerId, characteristics)) {
            return;
        }

        Permanent perm = createEnteringPermanent(gameData, entry, card, characteristics);

        // Gather Specimens (CR 614.1): an artifact creature that would enter under an opponent's
        // control instead enters under the gatherer's control. Resolve up front so the log, ETB
        // triggers, and legend check below all attribute to the effective controller.
        controllerId = battlefieldEntryService.resolveEnteringController(gameData, controllerId, perm);

        // "Enters with … counters" replacement effects (MTG Rule 614.1c) are applied during
        // battlefield entry; pass the spell's cast context (X paid, kicked) along.
        putResolvedPermanentOntoBattlefield(gameData, controllerId, perm, entry);
        if (gameQueryService.findPermanentById(gameData, perm.getId()) == null) {
            return;
        }
        if (entry.isCastWithWarp()) {
            DelayedPermanentActions.schedule(gameData, entry,
                    new DelayedPermanentAction(perm.getId(), DelayedPermanentActionKind.EXILE_WARPED_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        applySneakAttackState(perm, entry);
        // Carry evoke cast context to the permanent so its evoke sacrifice ETB trigger can gate on it.
        perm.setEvoked(entry.isEvoked());
        // Carry prowl cast context so an "if its prowl cost was paid" ETB trigger can gate on it.
        perm.setProwl(entry.isProwl());
        perm.setMadness(entry.isMadness());
        perm.setSpectacle(entry.isSpectacle());

        // After putPermanentOntoBattlefield, the permanent's card may have been replaced by
        // a copy (e.g. Essence of the Wild). Use the permanent's current card for ETB processing
        // and logging so that the copy's characteristics are used, not the original's.
        Card enteredCard = perm.getCard();

        String playerName = gameData.playerIdToName.get(controllerId);
        if (perm.getCounterCount(CounterType.CHARGE) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                    enteredCard, perm.getCounterCount(CounterType.CHARGE) + " charge counters", playerName));
        } else if (perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                    enteredCard, perm.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) + " +1/+1 counters", playerName));
        } else if (perm.getCounterCount(CounterType.WISH) > 0) {
            gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                    enteredCard, perm.getCounterCount(CounterType.WISH) + " wish counters", playerName));
        } else {
            gameLogService.append(gameData, GameLog.entersBattlefieldUnder(enteredCard, playerName));
        }

        log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, enteredCard.getName(), playerName);

        // Check if artifact has "as enters" color choice.
        ChooseColorEffect artifactColorChoice = enteredCard.getStaticEffects().stream()
                .filter(e -> e instanceof ChooseColorEffect)
                .map(e -> (ChooseColorEffect) e)
                .findFirst().orElse(null);
        if (artifactColorChoice != null) {
            List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
            Permanent justEntered = bf.get(bf.size() - 1);
            playerInputService.beginColorChoice(gameData, controllerId, justEntered.getId(), null,
                    artifactColorChoice);
        }

        // Check if artifact has "as enters" creature type choice (e.g. Pillar of Origins)
        SubtypeChoiceOnEnterEffect subtypeChoice = enteredCard.getStaticEffects().stream()
                .filter(SubtypeChoiceOnEnterEffect.class::isInstance)
                .map(SubtypeChoiceOnEnterEffect.class::cast)
                .findFirst()
                .orElse(null);
        if (subtypeChoice != null && !gameData.interaction.isAwaitingInput()) {
            List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
            Permanent justEntered = bf.get(bf.size() - 1);
            playerInputService.beginSubtypeChoice(gameData, controllerId, justEntered.getId(), subtypeChoice);
        }

        // Check if artifact creature has "as this creature enters, it becomes your choice of ..."
        // shape choice (Primal Clay)
        boolean needsPrimalClayFormChoice = enteredCard.getStaticEffects().stream()
                .anyMatch(e -> e instanceof ChoosePrimalClayFormOnEnterEffect);
        if (needsPrimalClayFormChoice) {
            List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
            Permanent justEntered = bf.get(bf.size() - 1);
            playerInputService.beginPrimalClayFormChoice(gameData, controllerId, justEntered.getId());
        }

        // Check if artifact has "as this enters, choose a number between X and Y" (Shapeshifter)
        NumberChoiceEffect numberChoice = enteredCard.getStaticEffects().stream()
                .filter(e -> e instanceof NumberChoiceEffect)
                .map(e -> (NumberChoiceEffect) e)
                .findFirst().orElse(null);
        if (numberChoice != null && !numberChoice.chooseRandomly()) {
            List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
            Permanent justEntered = bf.get(bf.size() - 1);
            playerInputService.beginNumberChoice(gameData, controllerId, justEntered.getId(),
                    numberChoice.minNumber(), numberChoice.maxNumber());
        }

        // Process ETB effects for all artifacts (creature and non-creature)
        if (!gameData.interaction.isAwaitingInput()) {
            int etbMode = entry.getXValue();
            handleResolvedPermanentEtb(gameData, controllerId, enteredCard, entry.getTargetId(), etbMode, entry);
        }

        checkLegendRuleIfIdle(gameData, controllerId);
    }

    private void resolvePlaneswalkerSpell(GameData gameData, StackEntry entry) {
        emitSpellResolved(gameData, entry);
        if (exileWithRebound(gameData, entry)) {
            return;
        }

        Card physicalCard = entry.getCard();
        // A defeated Siege cast transformed (or a Disturb cast) enters with its back-face characteristics.
        Card card = disturbCharacteristics(entry, physicalCard);
        UUID controllerId = entry.getControllerId();

        // The permanent records what its spell was cast with ("if it was cast", the zone, the mana spent).
        Permanent perm = createEnteringPermanent(gameData, entry, physicalCard, card);
        // Planeswalkers with printed loyalty "X" (e.g. Nissa, Steward of Elements) enter with
        // loyalty counters equal to the X paid for their {X} cost. Scryfall's non-numeric "X"
        // loyalty parses to 0, so an {X} in the mana cost is the reliable signal.
        int startingLoyalty = entry.getStartingLoyalty() != null
                ? entry.getStartingLoyalty()
                : card.getLoyalty() != null ? card.getLoyalty() : 0;
        ManaCost manaCost = gameData.manaCostOf(card);
        if (entry.getStartingLoyalty() == null && manaCost != null && manaCost.hasX()
                && (card.getLoyalty() == null || card.getLoyalty() == 0)) {
            startingLoyalty = entry.getXValue();
        }
        startingLoyalty += entry.getGrantedAdditionalLoyaltyCounters();
        if (card.getKeywords().contains(Keyword.COMPLEATED)) {
            startingLoyalty -= 2 * entry.getPhyrexianManaPaidWithLife();
        }
        // Its starting loyalty replaces the printed one, and enters with its other entry counters as one event.
        perm.enterWithCounters(CounterType.LOYALTY, startingLoyalty);
        perm.setSummoningSick(false);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, perm);
        if (gameQueryService.findPermanentById(gameData, perm.getId()) != null) {
            keepWithNonOwnerController(gameData, controllerId, perm, entry);
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                card, perm.getCounterCount(CounterType.LOYALTY) + " loyalty", playerName));

        log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, card.getName(), playerName);
        if (!gameData.interaction.isAwaitingInput()) {
            handleResolvedPermanentEtb(gameData, controllerId, perm.getCard(), entry.getTargetId(), entry.getXValue(), entry);
        }
        checkLegendRuleIfIdle(gameData, controllerId);
    }

    private void resolveBattleSpell(GameData gameData, StackEntry entry) {
        emitSpellResolved(gameData, entry);
        if (exileWithRebound(gameData, entry)) {
            return;
        }

        Card card = entry.getCard();
        UUID controllerId = entry.getControllerId();

        // The permanent records what its spell was cast with ("if it was cast", the zone, the mana spent).
        Permanent perm = createEnteringPermanent(gameData, entry, card, card);
        perm.setSummoningSick(false);
        // Siege: as this battle enters, choose an opponent to protect it (2p: the only opponent).
        UUID opponentId = gameQueryService.getOpponentId(gameData, controllerId);
        perm.setProtectorPlayerId(opponentId);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, perm);
        if (gameQueryService.findPermanentById(gameData, perm.getId()) != null) {
            keepWithNonOwnerController(gameData, controllerId, perm, entry);
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.entersBattlefieldWithUnder(
                card, perm.getCounterCount(CounterType.DEFENSE) + " defense", playerName));

        log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, card.getName(), playerName);

        // Process ETB (e.g. Invasion of Innistrad's -13/-13)
        if (!gameData.interaction.isAwaitingInput()) {
            battlefieldEntryService.handleCreatureEnteredBattlefield(
                    gameData, controllerId, card, entry.getTargetId(), true, entry.getXValue(),
                    entry.isKicked(), entry.getTargetIds());
        }
        checkLegendRuleIfIdle(gameData, controllerId);
    }

    /**
     * A spell with several targets is only removed from the stack for having no legal targets when every
     * target is illegal. A spell whose primary target (e.g. the spell Devious Cover-Up counters) is gone
     * still resolves while one of its separately chosen graveyard-card targets remains in a graveyard.
     */
    private boolean hasLegalGraveyardCardTargetBesidesPrimary(GameData gameData, StackEntry entry) {
        if (entry.getTargetId() == null || entry.getTargetCardIds().isEmpty()) {
            return false;
        }
        return entry.getTargetCardIds().stream()
                .filter(id -> !id.equals(entry.getTargetId()))
                .anyMatch(id -> gameQueryService.findCardInGraveyardById(gameData, id) != null);
    }

    private void resolveSpellOrAbility(GameData gameData, StackEntry entry) {
        // Check if targeted spell/ability fizzles due to illegal target
        boolean targetFizzled = entry.getEffectsToResolve().stream()
                .noneMatch(CardEffect::resolvesWhenTargetIllegal)
                && targetLegalityService.isTargetIllegalOnResolution(gameData, entry)
                && !hasLegalGraveyardCardTargetBesidesPrimary(gameData, entry);

        if (targetFizzled) {
            ActionEvents.completeDungeonRoomIfReady(gameData, entry);
            gameLogService.append(gameData, hidesSource(gameData, entry)
                    ? GameLog.text("An ability of a face-down card fizzles (illegal target).")
                    : GameLog.builder()
                            .card(entry.getCard())
                            .text(" fizzles (illegal target).")
                            .build());
            log.info("Game {} - {} fizzles, target {} is illegal",
                    gameData.id, entry.getDescription(), entry.getTargetId());

            gameData.removeResolvingSpellFromStack(entry);
            CounterSupport.emitCounteredOrFizzled(gameData, entry);

            // Fizzled spells still go to graveyard (copies cease to exist per rule 707.10a)
            // Flashback spells are exiled instead (CR 702.33a)
            if (isNonCopySpell(entry)) {
                Card dispositionCard = entry.getPhysicalCard();
                if (entry.isPutOnBottomOfOwnersLibraryInsteadOfGraveyard()) {
                    gameData.playerDecks.get(entry.getOwnerId()).add(dispositionCard);
                } else if (entry.isCastWithFlashback()
                        || entry.isExileInsteadOfGraveyard()) {
                    exileService.exileCard(gameData, entry.getOwnerId(), dispositionCard);
                    gameLogService.append(gameData, GameLog.isExiled(dispositionCard));
                } else {
                    graveyardService.addCardToGraveyardFromSpell(gameData, entry.getOwnerId(), dispositionCard,
                            entry.getControllerId());
                }
            }
        } else {
            emitSpellResolved(gameData, entry);
            gameLogService.append(gameData, hidesSource(gameData, entry)
                    ? GameLog.text("An ability of a face-down card resolves.")
                    : GameLog.resolves(entry.getCard(), entry.getDescription()));
            log.info("Game {} - {} resolves", gameData.id, entry.getDescription());

            countAbilityResolution(gameData, entry);
            giveGiftIfPromised(gameData, entry);
            effectResolutionService.resolveEffects(gameData, entry);

            // A spell that pauses for input must remain undisposed until its effects finish.
            if (gameData.pendingEffectResolutionEntry != null) {
                return;
            }

            checkSagaFinalChapterResolution(gameData, entry);

            if (gameData.restartTurnRequested) {
                gameData.restartTurnRequested = false;
                gameData.removeResolvingSpellFromStack(entry);
                if (isNonCopySpell(entry)) {
                    Card cardToExile = entry.getPhysicalCard();
                    removeCardFromRestartedSourceZone(gameData, entry, cardToExile);
                    exileService.exileCard(gameData, entry.getOwnerId(), cardToExile);
                }
                return;
            }

            // Rule 725.1b: "End the turn" exiles the resolving spell itself (copies cease to exist per rule 707.10a)
            if (gameData.endTurnRequested) {
                gameData.endTurnRequested = false;
                gameData.removeResolvingSpellFromStack(entry);
                if (isNonCopySpell(entry)) {
                    exileService.exileCard(gameData, entry.getOwnerId(), entry.getPhysicalCard());
                }
                return;
            }

            handleSpellDisposition(gameData, entry);
        }

        // Only clear cast-time mana snapshots when resolution finished synchronously. If it paused
        // for player input (pendingEffectResolutionEntry set), the snapshots must survive until the
        // resumed resolution drains — EffectResolutionService clears them at that point. Clearing
        // now would break a ColorSpentToCast condition re-checked on a "you may" resume.
        if (entry.getCard() != null && !entry.isCopy() && gameData.pendingEffectResolutionEntry == null) {
            gameData.clearSpellCastConvergeValue(entry.getCard().getId());
            gameData.clearSpellCastColorsSpent(entry.getCard().getId());
            gameData.clearSpellCastManaSpentByColor(entry.getCard().getId());
            gameData.clearSpellCastSnowManaSpent(entry.getCard().getId());
            gameData.clearSpellCastSnowManaSpentByColor(entry.getCard().getId());
            gameData.clearSpellCastTreasureManaSpent(entry.getCard().getId());
            gameData.clearSpellCastArtifactManaSpent(entry.getCard().getId());
            gameData.clearSpellCastCaveManaSpent(entry.getCard().getId());
            gameData.clearSpellCastDesertManaSpent(entry.getCard().getId());
            gameData.clearSpellCastManaSpentOnX(entry.getCard().getId());
        }
    }

    /**
     * Whether {@code entry}, an ability, has a face-down source (CR 708.2). A copy of one has a card of its own, so
     * the log can't tell that by the card.
     */
    private static boolean hidesSource(GameData gameData, StackEntry entry) {
        return (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                && !FaceDownVisibility.maySeeOnStack(gameData, entry, null);
    }

    public void completeDeferredAuraResolution(GameData gameData, StackEntry entry) {
        Card characteristics = disturbCharacteristics(entry, entry.getCard());
        battlefieldEntryService.processCreatureETBEffects(gameData, entry.getControllerId(), characteristics,
                entry.getTargetId(), true, entry.getTargetIds());
        handleSpellDisposition(gameData, entry);
        collectCardAdvantageTriggers(gameData, entry);
    }

    /** Completes disposition for a spell whose effect resolution resumed after player input. */
    public void completeDeferredSpellResolution(GameData gameData, StackEntry entry) {
        checkSagaFinalChapterResolution(gameData, entry);
        handleSpellDisposition(gameData, entry);
        collectCardAdvantageTriggers(gameData, entry);
    }

    /**
     * Collects the "whenever a spell you control causes you to gain card advantage" abilities once {@code entry}, a
     * spell, finished resolving and gave its controller card advantage against the counts it recorded as it began to
     * resolve.
     */
    private void collectCardAdvantageTriggers(GameData gameData, StackEntry entry) {
        if (CardAdvantagePostResolutionService.causedCardAdvantage(gameData, entry)) {
            gameData.rulesEvents.separately(() -> gameData.rulesEvents.emit(new SpellEvent.CardAdvantage(new StackEntry(entry))));
        }
    }

    /**
     * Emits the cosmetic {@link VisualCueType#SPELL_RESOLVED} cue for a spell (never an ability)
     * that is resolving, before its effects, so the client shows the spell resolve before what it
     * does. Callers emit it only on paths where the spell resolves, never where it is removed for
     * illegal targets.
     */
    private void emitSpellResolved(GameData gameData, StackEntry entry) {
        if (visualCueService == null || entry.getCard() == null
                || entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            return;
        }
        visualCueService.emit(gameData, VisualCueType.SPELL_RESOLVED, VisualCueService.Source.of(entry),
                null, null, null);
    }

    /**
     * An instant or sorcery spell whose gift was promised gives its controller's gift as it resolves, before its other
     * effects (CR 702.174c, 702.174j), and so does a permanent's gift triggered ability (CR 702.174c), whether or not
     * the chosen player gets the gift (Jolly Gerbils' ruling). A spell or ability that doesn't resolve gives none.
     */
    private static void giveGiftIfPromised(GameData gameData, StackEntry entry) {
        boolean giftSpell = isInstantOrSorcerySpell(entry) && entry.getCard() != null
                && entry.getCard().getStaticEffects().stream().anyMatch(GiftEffect.class::isInstance);
        boolean giftAbility = entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY && entry.isGiftAbility();
        if ((giftSpell || giftAbility) && entry.isGiftPromised()) {
            ActionEvents.giftGiven(gameData, entry.getControllerId());
        }
    }

    private static boolean isInstantOrSorcerySpell(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.INSTANT_SPELL
                || entry.getEntryType() == StackEntryType.SORCERY_SPELL;
    }

    private static boolean isAbility(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY;
    }

    private boolean exileWithRebound(GameData gameData, StackEntry entry) {
        if (!entry.wasCastFrom(Zone.HAND) || entry.isCastFaceDown() || entry.isCopy()) {
            return false;
        }
        Card card = entry.getCard();
        if (!card.getKeywords().contains(Keyword.REBOUND)
                && !entry.getGrantedKeywordsOnEntry().contains(Keyword.REBOUND)
                && !gameQueryService.hasSpellCastingAbilityGrant(
                        gameData, entry.getControllerId(), card, Keyword.REBOUND)) {
            return false;
        }

        gameData.addToExile(entry.getOwnerId(), card);
        gameData.temporaryGlobalTriggeredAbilities.add(
                ReboundCastFromExileEffectHandler.reboundAbility(entry.getControllerId(), card));
        gameLogService.append(gameData, GameLog.cardThen(card, " is exiled with rebound."));
        return true;
    }

    private void checkSagaFinalChapterResolution(GameData gameData, StackEntry entry) {
        Card card = entry.getCard();
        if (card == null || !card.isSaga() || entry.getDescription() == null) return;

        String finalChapter = switch (card.getSagaFinalChapter()) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            default -> null;
        };
        if (finalChapter == null
                || !entry.getDescription().equals(card.getName() + "'s chapter " + finalChapter + " ability")) {
            return;
        }
        // "A Saga you control" is checked as the ability resolves, so a Saga that changed hands while
        // its chapter ability was on the stack counts for its new controller.
        UUID sagaControllerId = entry.getControllerId();
        if (entry.getSourcePermanentId() != null) {
            UUID currentController = gameQueryService.findPermanentController(gameData, entry.getSourcePermanentId());
            if (currentController != null) {
                sagaControllerId = currentController;
            }
        }
        gameData.rulesEvents.occur(new SagaEvent(SagaEvent.Kind.FINAL_CHAPTER_RESOLVED, sagaControllerId,
                gameData.manaValueOf(card)));
    }

    /**
     * Counts this resolution in {@code GameData.permanentAbilityResolutionsThisTurn} when the
     * entry is an activated or triggered ability whose effects branch on a resolution count
     * (explicitly through {@code NthAbilityResolutionThisTurn} or through a dynamic amount such as
     * Bronze Cudgels' "where X is the number of times this ability has resolved this turn").
     * Counted at resolution (not activation), so copies of the ability count but activations
     * countered on the stack do not; fizzled abilities never reach this point. Incremented before
     * effect dispatch so the condition sees the count including the current resolution, and only
     * here (not on async resume) so each resolution counts exactly once.
     */
    private void countAbilityResolution(GameData gameData, StackEntry entry) {
        if ((entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY)
                || resolutionSourcePermanentId(entry) == null) {
            return;
        }
        boolean countsResolutions = entry.getEffectsToResolve().stream()
                .anyMatch(CardEffect::hasAbilityResolutionCondition);
        if (countsResolutions) {
            gameData.permanentAbilityResolutionsThisTurn.merge(
                    resolutionSourcePermanentId(entry), 1, Integer::sum);
        }
    }

    private UUID resolutionSourcePermanentId(StackEntry entry) {
        return entry.getSourcePermanentId() != null
                ? entry.getSourcePermanentId()
                : entry.getSourcePermanentSnapshot() == null
                        ? null : entry.getSourcePermanentSnapshot().getId();
    }

    /**
     * Determines where a resolved spell card ends up: hand, exile, library, or graveyard.
     * Copies cease to exist per rule 707.10a and abilities have no card to dispose of.
     */
    private void handleSpellDisposition(GameData gameData, StackEntry entry) {
        gameData.removeResolvingSpellFromStack(entry);
        if (entry.isSpellDispositionHandled()) {
            return;
        }
        if (!isNonCopySpell(entry)) {
            // A copy ceases to exist, but resolving it still counts as resolving a spell with that
            // name, so a paradigm copy registers its delayed trigger here. Only the original is exiled.
            if ((entry.getEntryType() == StackEntryType.SORCERY_SPELL
                    || entry.getEntryType() == StackEntryType.INSTANT_SPELL)
                    && entry.isCopy()
                    && entry.getCard() != null && entry.getCard().getKeywords().contains(Keyword.PARADIGM)) {
                paradigmService.onParadigmSpellResolved(gameData, entry);
            }
            return;
        }

        // A spell leaves for its OWNER's zone (graveyard / hand / library), which equals the controller
        // for every normal cast; it only diverges when the spell was cast by a non-owner (Sen Triplets),
        // where entry.getOwnerId() carries the true owner so the card returns to their zones.
        UUID ownerId = entry.getOwnerId();
        Card physicalCard = entry.getPhysicalCard();
        gameData.spellColorOverrides.remove(physicalCard.getId());
        gameData.endSpellColorUntilEndOfTurn(physicalCard.getId());
        gameData.spellTextReplacements.remove(physicalCard.getId());
        if (entry.isSpellMovedDuringResolution()) {
            return;
        }
        ExileSpellEffect exileSpellEffect = entry.getEffectsToResolve().stream()
                .filter(ExileSpellEffect.class::isInstance)
                .map(ExileSpellEffect.class::cast)
                .findFirst()
                .orElse(null);

        // Flashback exiles the spell instead of putting it anywhere else (CR 702.34a): its own instructions'
        // destination, or the library an omen is shuffled into. A spell that would only go to the graveyard
        // offers flashback among its other graveyard replacements below.
        if (entry.isCastWithFlashback() && exileSpellEffect == null
                && (movesItselfOutsideGraveyard(entry) || entry.isCastWithOmen())) {
            gameData.addToExile(ownerId, physicalCard);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " is exiled (flashback)."));
        } else if (entry.isCastWithOmen()) {
            // An omen's and an adventure's own replacements are applied before other replacements
            // (CR 721.3d, 716.3d, 616.1a). The omen face's ShuffleIntoLibraryEffect may already have put the card
            // into the library during effect resolution; only dispose of it here when it is still outside it.
            List<Card> deck = gameData.playerDecks.get(ownerId);
            if (!deck.contains(physicalCard)) {
                deck.add(physicalCard);
                LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
                gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " is shuffled into its owner's library."));
            }
        } else if (entry.isCastWithAdventure()) {
            gameData.addToExile(ownerId, physicalCard);
            // That player may play it, but not cast it as an Adventure this way (CR 716.3d).
            gameData.grantExilePlayPermission(physicalCard.getId(),
                    new ExilePlayPermissionEffect(entry.getControllerId()).withNotAsAdventure(true), null,
                    entry.getControllerId(), Duration.PERMANENT);
            gameLogService.append(gameData, GameLog.cardThen(physicalCard, " is exiled with permission to "
                    + (physicalCard.hasType(CardType.LAND) ? "play" : "cast") + " it."));
        } else if (entry.isReturnToHandAfterResolving() && exileSpellEffect == null) {
            gameData.addCardToHand(ownerId, physicalCard);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " is returned to its owner's hand."));
        } else if (entry.getPutIntoLibraryPositionAfterResolving() != null) {
            // Approach of the Second Sun: the resolved spell goes into its owner's library N from the top.
            List<Card> deck = gameData.playerDecks.get(ownerId);
            int position = Math.min(entry.getPutIntoLibraryPositionAfterResolving(), deck.size());
            deck.add(position, physicalCard);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    " is put " + (position + 1) + " from the top of its owner's library."));
        } else if (exileSpellEffect != null) {
            if (exileSpellEffect.sourcePermanentId() == null) {
                gameData.addToExile(ownerId, physicalCard);
            } else {
                gameData.addToExile(ownerId, physicalCard, exileSpellEffect.sourcePermanentId());
            }
            entry.getEffectsToResolve().stream()
                    .filter(ExileSpellEffect.class::isInstance)
                    .map(ExileSpellEffect.class::cast)
                    .mapToInt(ExileSpellEffect::suspendTimeCounters)
                    .filter(counters -> counters > 0 && gameData.findExiledCard(physicalCard.getId()) != null)
                    .findFirst()
                    .ifPresent(counters -> gameData.setExiledCardCounters(physicalCard.getId(), CounterType.TIME,
                            counters));
            if (exileSpellEffect.screamCounterCount() > 0) {
                gameData.setExiledCardCounters(physicalCard.getId(), CounterType.SCREAM, exileSpellEffect.screamCounterCount());
            }
            gameLogService.append(gameData, GameLog.isExiled(entry.getCard()));
        } else if (entry.getEffectsToResolve().stream()
                .anyMatch(ShuffleIntoLibraryEffect.class::isInstance)) {
            List<Card> deck = gameData.playerDecks.get(ownerId);
            if (deck.stream().noneMatch(libraryCard -> libraryCard.getId().equals(physicalCard.getId()))) {
                deck.add(physicalCard);
                LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
                gameLogService.append(gameData, GameLog.cardThen(
                        entry.getCard(), " is shuffled into its owner's library."));
            }
        } else if (entry.getEffectsToResolve().stream()
                .anyMatch(e -> e instanceof PutSelfOnBottomOfOwnersLibraryEffect)) {
            List<Card> deck = gameData.playerDecks.get(ownerId);
            deck.add(physicalCard);
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), " is put on the bottom of its owner's library."));
        } else if (entry.getCard().getKeywords().contains(Keyword.PARADIGM)) {
            paradigmService.onParadigmSpellResolved(gameData, entry);
        } else {
            putResolvedSpellIntoGraveyardOrReplacement(gameData, entry, ownerId, physicalCard);
        }
    }

    /** Whether the spell's own instructions put it somewhere other than a graveyard as it resolves. */
    private static boolean movesItselfOutsideGraveyard(StackEntry entry) {
        return entry.isReturnToHandAfterResolving()
                || entry.getPutIntoLibraryPositionAfterResolving() != null
                || entry.getEffectsToResolve().stream().anyMatch(effect ->
                        effect instanceof ShuffleIntoLibraryEffect
                                || effect instanceof PutSelfOnBottomOfOwnersLibraryEffect);
    }

    /**
     * The last step of a spell's resolution puts it into its owner's graveyard (CR 608.2n), unless replacement
     * effects put it elsewhere: the only outcome when they all agree, otherwise the one its controller picks
     * (CR 616.1). The card stays out of every zone until the controller answers. When the spell has no replacement
     * of its own, {@link GraveyardService} settles the battlefield-wide ones as the card moves.
     */
    private void putResolvedSpellIntoGraveyardOrReplacement(GameData gameData, StackEntry entry, UUID ownerId,
                                                            Card physicalCard) {
        List<ResolvingSpellReplacementChoice.Option> options =
                resolvingSpellReplacementOptions(gameData, entry, ownerId, physicalCard);
        if (options.size() == 1) {
            applyResolvingSpellReplacement(gameData, entry.getControllerId(), ownerId, entry.getCard(), physicalCard,
                    options.getFirst());
        } else if (options.size() > 1) {
            playerInputService.beginResolvingSpellReplacementChoice(gameData,
                    new ResolvingSpellReplacementChoice(
                            entry.getControllerId(), ownerId, entry.getCard(), physicalCard, options));
        } else {
            // "When this spell is put into a graveyard during its resolution" (haunt, CR 702.55a) triggers on this
            // move only.
            ZoneChangeCause previousCause = gameData.rulesEvents.setCause(physicalCard.getId(),
                    ZoneChangeCause.RESOLUTION);
            try {
                graveyardService.addCardToGraveyardFromSpell(gameData, ownerId, physicalCard, entry.getControllerId());
            } finally {
                gameData.rulesEvents.restoreCause(physicalCard.getId(), previousCause);
            }
        }
    }

    /**
     * The replacements that would put the resolving spell somewhere other than its owner's graveyard, one per
     * distinct outcome: every plain exile is the same event, and so is every dream-counter exile; a source-tracked
     * exile differs per source still on the battlefield. A replacement whose result flashback would exile again
     * ("instead of putting it anywhere else", CR 616.1f) is left to flashback's plain exile. When the spell has one
     * of its own, the battlefield-wide graveyard exile replacements (Rest in Peace, Dauthi Voidwalker) compete with
     * it in the same choice; a plain one is the same outcome as the spell's plain exile.
     */
    private List<ResolvingSpellReplacementChoice.Option> resolvingSpellReplacementOptions(
            GameData gameData, StackEntry entry, UUID ownerId, Card physicalCard) {
        Map<Object, ResolvingSpellReplacementChoice.Option> outcomes = new LinkedHashMap<>();
        if (entry.isCastWithFlashback() || entry.isExileInsteadOfGraveyard()) {
            outcomes.putIfAbsent(ResolvingSpellReplacementChoice.Kind.EXILE, plainExileOption());
        }
        if (hasReboundOnResolution(gameData, entry)) {
            outcomes.putIfAbsent(ResolvingSpellReplacementChoice.Kind.REBOUND,
                    new ResolvingSpellReplacementChoice.Option("Exile it with rebound",
                            ResolvingSpellReplacementChoice.Kind.REBOUND, null));
        }
        if (entry.isPutOnBottomOfOwnersLibraryInsteadOfGraveyard() && !entry.isCastWithFlashback()) {
            outcomes.putIfAbsent(ResolvingSpellReplacementChoice.Kind.BOTTOM_OF_LIBRARY,
                    new ResolvingSpellReplacementChoice.Option(
                            "Put it on the bottom of its owner's library",
                            ResolvingSpellReplacementChoice.Kind.BOTTOM_OF_LIBRARY, null));
        }
        Map<String, Integer> labelCounts = new HashMap<>();
        for (SpellExileReplacement replacement : entry.getTriggeredExileReplacements()) {
            boolean tracked = replacement.exile() == TriggeringSpellExile.TRACKED_BY_SOURCE;
            if (tracked && gameQueryService.findPermanentById(gameData, replacement.sourcePermanentId()) == null) {
                // Exiled with a permanent that has left the battlefield: nothing can use the card through it.
                outcomes.putIfAbsent(ResolvingSpellReplacementChoice.Kind.EXILE, plainExileOption());
                continue;
            }
            Object outcome = tracked ? replacement.sourcePermanentId()
                    : List.of(replacement.exile(), replacement.suspendTimeCounters());
            if (outcomes.containsKey(outcome)) {
                continue;
            }
            String label = switch (replacement.exile()) {
                case TRACKED_BY_SOURCE -> trackedExileLabel(gameData, entry, replacement);
                case DREAM_COUNTER -> "Exile it with a dream counter";
                case PLOTTED -> "Exile it and it becomes plotted";
                case SUSPENDED -> "Exile it with " + replacement.suspendTimeCounters() + " time counters";
                case RETURN_TO_HAND_AT_NEXT_END_STEP -> "Exile it and return it to hand at the next end step";
            };
            int seenBefore = labelCounts.merge(label, 1, Integer::sum);
            outcomes.put(outcome, new ResolvingSpellReplacementChoice.Option(
                    seenBefore == 1 ? label : label + " (" + seenBefore + ")",
                    ResolvingSpellReplacementChoice.Kind.TRIGGERED, replacement));
        }
        if (!outcomes.isEmpty()) {
            for (GraveyardService.GraveyardExile exile : graveyardService.resolvingSpellGraveyardExiles(
                    gameData, ownerId, physicalCard, entry.getControllerId())) {
                if (exile.plain()) {
                    outcomes.putIfAbsent(ResolvingSpellReplacementChoice.Kind.EXILE, plainExileOption());
                    continue;
                }
                Object outcome = exile.effect().rider() == GraveyardExileReplacementEffect.Rider.EXILED_WITH_SOURCE
                        ? exile.sourcePermanentId() : exile.effect().rider();
                if (outcomes.containsKey(outcome)) {
                    continue;
                }
                String label = GraveyardService.graveyardExileLabel(exile);
                int seenBefore = labelCounts.merge(label, 1, Integer::sum);
                String shown = seenBefore == 1 ? label : label + " (" + seenBefore + ")";
                outcomes.put(outcome, new ResolvingSpellReplacementChoice.Option(shown,
                        ResolvingSpellReplacementChoice.Kind.STATIC_EXILE, null,
                        new ChoiceContext.GraveyardExileReplacementChoice.Option(shown, exile.effect().rider(),
                                exile.sourcePermanentId())));
            }
        }
        return List.copyOf(outcomes.values());
    }

    /** "Exile it with Rod of Absorption", naming the Rod's controller when it isn't the spell's controller. */
    private String trackedExileLabel(GameData gameData, StackEntry entry, SpellExileReplacement replacement) {
        String label = "Exile it with " + replacement.sourceCard().getName();
        UUID sourceControllerId = gameQueryService.findPermanentController(gameData, replacement.sourcePermanentId());
        if (sourceControllerId == null || sourceControllerId.equals(entry.getControllerId())) {
            return label;
        }
        return label + " controlled by " + gameData.playerIdToName.get(sourceControllerId);
    }

    private static ResolvingSpellReplacementChoice.Option plainExileOption() {
        return new ResolvingSpellReplacementChoice.Option("Exile it",
                ResolvingSpellReplacementChoice.Kind.EXILE, null);
    }

    /** Applies the replacement its controller picked for a resolved spell (CR 616.1). */
    public void resolveResolvingSpellReplacementChoice(GameData gameData,
                                                       ResolvingSpellReplacementChoice choice,
                                                       String label) {
        ResolvingSpellReplacementChoice.Option chosen = choice.options().stream()
                .filter(option -> option.label().equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid resolving spell replacement choice"));
        applyResolvingSpellReplacement(gameData, choice.controllerId(), choice.ownerId(), choice.card(),
                choice.physicalCard(), chosen);
    }

    private void applyResolvingSpellReplacement(GameData gameData, UUID controllerId, UUID ownerId, Card card,
                                                Card physicalCard,
                                                ResolvingSpellReplacementChoice.Option option) {
        switch (option.kind()) {
            case EXILE -> {
                if (gameData.findExiledCard(physicalCard.getId()) == null) {
                    gameData.addToExile(ownerId, physicalCard);
                }
                gameLogService.append(gameData, GameLog.isExiled(card));
            }
            case REBOUND -> exileSpellWithRebound(gameData, controllerId, ownerId, card);
            case BOTTOM_OF_LIBRARY -> {
                gameData.playerDecks.get(ownerId).add(physicalCard);
                gameLogService.append(gameData, GameLog.cardThen(card, " is put on the bottom of its owner's library."));
            }
            case TRIGGERED -> applyTriggeredExileReplacement(gameData, controllerId, ownerId, card, physicalCard,
                    option.triggered());
            case STATIC_EXILE -> graveyardService.exileInsteadOfGraveyard(gameData, ownerId, physicalCard,
                    option.staticExile().rider(), option.staticExile().sourcePermanentId());
        }
    }

    private void applyTriggeredExileReplacement(GameData gameData, UUID controllerId, UUID ownerId, Card card,
                                                Card physicalCard, SpellExileReplacement replacement) {
        switch (replacement.exile()) {
            case TRACKED_BY_SOURCE -> {
                gameData.addToExile(ownerId, physicalCard, replacement.sourcePermanentId());
                gameLogService.append(gameData, GameLog.isExiled(card));
            }
            case DREAM_COUNTER -> {
                gameData.addToExile(ownerId, physicalCard);
                if (gameData.findExiledCard(physicalCard.getId()) != null) {
                    gameData.setExiledCardCounters(physicalCard.getId(), CounterType.DREAM, 1);
                }
                gameLogService.append(gameData, GameLog.cardThen(card, " is exiled with a dream counter."));
            }
            case PLOTTED -> plotResolvedSpell(gameData, ownerId, physicalCard);
            case SUSPENDED -> {
                gameData.addToExile(ownerId, physicalCard);
                if (gameData.findExiledCard(physicalCard.getId()) != null) {
                    gameData.setExiledCardCounters(physicalCard.getId(), CounterType.TIME,
                            replacement.suspendTimeCounters());
                }
                gameLogService.append(gameData, GameLog.isExiled(card));
            }
            case RETURN_TO_HAND_AT_NEXT_END_STEP -> {
                gameData.addToExile(ownerId, physicalCard);
                gameData.temporaryGlobalTriggeredAbilities.add(DelayedExiledCardReturns.toHandAtNextEndStep(
                        gameData, controllerId, replacement.sourceCard(), null, List.of(physicalCard.getId()), 0,
                        false));
                gameLogService.append(gameData, GameLog.isExiled(card));
            }
        }
    }

    private boolean hasReboundOnResolution(GameData gameData, StackEntry entry) {
        return entry.wasCastFrom(Zone.HAND)
                && (entry.getCard().getKeywords().contains(Keyword.REBOUND)
                || entry.getGrantedKeywordsOnEntry().contains(Keyword.REBOUND)
                || gameQueryService.hasSpellCastingAbilityGrant(
                gameData, entry.getControllerId(), entry.getCard(), Keyword.REBOUND));
    }

    private void exileSpellWithRebound(GameData gameData, UUID controllerId, UUID ownerId, Card card) {
        gameData.addToExile(ownerId, card);
        gameData.temporaryGlobalTriggeredAbilities.add(
                ReboundCastFromExileEffectHandler.reboundAbility(controllerId, card));
        gameLogService.append(gameData, GameLog.cardThen(card, " is exiled with rebound."));
    }

    private void plotResolvedSpell(GameData gameData, UUID ownerId, Card physicalCard) {
        exileService.exileCard(gameData, ownerId, physicalCard);
        gameData.plottedCardIds.add(physicalCard.getId());
        gameData.grantExilePlayPermission(physicalCard.getId(), ownerId, Duration.PERMANENT);
        gameData.setExilePlayWithoutPayingManaCost(physicalCard.getId(), true);
        ActionEvents.plotted(gameData, ownerId, physicalCard);
        gameLogService.append(gameData, GameLog.cardThen(physicalCard, " becomes plotted."));
    }

    private void logEnterBattlefield(GameData gameData, Card card, UUID controllerId) {
        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.entersBattlefieldUnder(card, playerName));
        log.info("Game {} - {} resolves, enters battlefield for {}", gameData.id, card.getName(), playerName);
    }

    private boolean maybeBeginBasicLandTypeChoice(GameData gameData, UUID controllerId, Card characteristics) {
        ChooseBasicLandTypeOnEnterEffect choose = characteristics.getStaticEffects().stream()
                .filter(e -> e instanceof ChooseBasicLandTypeOnEnterEffect)
                .map(e -> (ChooseBasicLandTypeOnEnterEffect) e)
                .findFirst()
                .orElse(null);
        if (choose == null) {
            return false;
        }
        List<Permanent> bf = gameData.playerBattlefields.get(controllerId);
        Permanent justEntered = bf.get(bf.size() - 1);
        playerInputService.beginBasicLandTypeChoice(
                gameData, controllerId, justEntered.getId(), false, choose.choicesRequired() > 1,
                choose.allowedTypes());
        return true;
    }

    private void checkLegendRuleIfIdle(GameData gameData, UUID controllerId) {
        if (!gameData.interaction.isAwaitingInput()) {
            legendRuleService.checkLegendRule(gameData, controllerId);
        }
    }

    private static void removeCardFromRestartedSourceZone(GameData gameData, StackEntry entry, Card card) {
        if (entry.getSourceZone() == null || card == null) {
            return;
        }
        UUID cardId = card.getId();
        UUID ownerId = entry.getOwnerId();
        switch (entry.getSourceZone()) {
            case HAND -> removeCardFromList(gameData.playerHands.get(ownerId), cardId);
            case LIBRARY -> removeCardFromList(gameData.playerDecks.get(ownerId), cardId);
            case GRAVEYARD -> removeCardFromList(gameData.playerGraveyards.get(ownerId), cardId);
            case EXILE -> gameData.removeFromExile(cardId);
            case OUTSIDE_GAME -> removeCardFromList(com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, ownerId), cardId);
            case COMMAND -> removeCardFromList(gameData.playerCommandZones.get(ownerId), cardId);
            default -> {
            }
        }
    }

    private static void removeCardFromList(List<Card> cards, UUID cardId) {
        if (cards != null) {
            cards.removeIf(card -> card.getId().equals(cardId));
        }
    }

    private static boolean isNonCopySpell(StackEntry entry) {
        return (entry.getEntryType() == StackEntryType.SORCERY_SPELL
                || entry.getEntryType() == StackEntryType.INSTANT_SPELL)
                && !entry.isCopy();
    }
}
