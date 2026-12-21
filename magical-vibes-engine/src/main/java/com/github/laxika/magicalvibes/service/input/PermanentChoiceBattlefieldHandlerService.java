package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.WarpWorldEnchantmentPlacement;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentPower;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.WarpWorldService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.AsEntersPlayerChoiceSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.LandEquilibriumSupport;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Handles permanent choice contexts related to battlefield manipulation.
 *
 * <p>Covers clone copies, aura grafting, legend rule, sacrificing creatures,
 * activated ability cost choices, bouncing, damage prevention source choices,
 * sacrifice-for-divided-damage, and aura ETB placement.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermanentChoiceBattlefieldHandlerService {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService
            triggeredAbilityStackService;

    private final InputCompletionService inputCompletionService;

    private final GameQueryService gameQueryService;

    private final AuraAttachmentService auraAttachmentService;

    private final EquipSupport equipSupport;

    private final BattlefieldEntryService battlefieldEntryService;

    private final WarpWorldService warpWorldService;

    private final GameLogService gameLogService;

    private final PermanentRemovalService permanentRemovalService;

    private final CreatureControlService creatureControlService;

    private final DestructionSupport destructionSupport;

    private final DepartureService departureService;

    private final LandEquilibriumSupport landEquilibriumSupport;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.ExileSupport exileSupport;

    private final com.github.laxika.magicalvibes.service.effect.normalfx.MaySacrificeForCounterSupport maySacrificeForCounterSupport;

    private final InteractionHandlerRegistry interactionHandlerRegistry;

    /**
     * Valleymaker's mana ability: the activating player has chosen {@code chosenPlayerId} as the
     * recipient; add the produced mana to that player's pool. The activating player retains priority
     * (mana abilities don't change priority), so we simply resume the auto-pass loop afterward.
     */
    public void handleManaAbilityAddToChosenPlayer(GameData gameData, UUID chosenPlayerId,
                                                   PermanentChoiceContext.ManaAbilityAddToChosenPlayer context) {
        if (context.anyColor()) {
            ChoiceContext.ChosenPlayerManaColorChoice colorChoice =
                    new ChoiceContext.ChosenPlayerManaColorChoice(
                            chosenPlayerId, context.controllerId(), chosenPlayerId,
                            context.provenance(), context.amount());
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    chosenPlayerId, null, null, colorChoice,
                    ManaColor.COLORS.stream().map(Enum::name).toList(),
                    "Choose a color of mana to add."));
            return;
        }

        com.github.laxika.magicalvibes.model.ManaPool pool = gameData.playerManaPools.get(chosenPlayerId);
        if (pool != null && context.amount() > 0) {
            pool.add(context.color(), context.amount(), context.provenance());
        }
        String playerName = gameData.playerIdToName.get(chosenPlayerId);
        gameLogService.append(gameData, GameLog.text(playerName + " adds " + context.amount() + " "
                + context.color().getCode() + " from " + context.sourceCardName() + "."));

        inputCompletionService.sbaThenAutoPassWithoutResumingParkedResolution(gameData);
    }

    public void handleLegendRule(GameData gameData, UUID playerId, UUID permanentId, PermanentChoiceContext.LegendRule legendRule) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        List<Permanent> toRemove = new ArrayList<>();
        for (Permanent perm : battlefield) {
            // Legends exempt from the rule (e.g. Cadric's tokens) were never candidates and stay
            if (legendRule.candidateIds().contains(perm.getId()) && !perm.getId().equals(permanentId)) {
                toRemove.add(perm);
            }
        }
        // CR 704.5j: the others are put into their owners' graveyards at the same time, one event.
        departureService.departNow(gameData, DepartureBatch.of(toRemove.stream()
                        .map(perm -> new DepartureIntent(perm.getId(), DepartureCause.OTHER))
                        .toList()),
                DepartureService.Hooks.afterEach((intent, perm, snapshot, removed) -> {
                    if (!removed) {
                        return;
                    }
                    gameLogService.append(gameData,
                            GameLog.cardThen(perm.getCard(), " is put into the graveyard (legend rule)."));
                    log.info("Game {} - {} sent to graveyard by legend rule", gameData.id, perm.getCard().getName());
                }));

        permanentRemovalService.removeOrphanedAuras(gameData);

        // The removals can cascade (a lost anthem making marked damage lethal) and another legend
        // violation may still exist — the epilogue re-runs the CR 704.3 check, which repeats until
        // settled, and resumes any resolution parked by a mid-effect legend check (many normalfx
        // handlers that put legendaries onto the battlefield call checkLegendRule directly).
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    public void handleSacrificeCreature(GameData gameData, UUID permanentId, PermanentChoiceContext.SacrificeCreature sacrificeCreature) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (target == null) {
            throw new IllegalStateException("Target creature no longer exists");
        }

        UUID sacrificingPlayerId = sacrificeCreature.sacrificingPlayerId();
        destructionSupport.sacrificeAndLog(gameData, target, sacrificingPlayerId);

        // The choice was begun mid-resolution (e.g. Fleshbag Marauder's "each player sacrifices"),
        // so the standard epilogue must run: it resumes the parked resolution entry — otherwise
        // the spell's remaining effects are silently dropped and the park dangles forever.
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }
    public void handleDestroyChosenCreature(GameData gameData, UUID permanentId,
                                            PermanentChoiceContext.DestroyChosenCreature context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (target == null) {
            throw new IllegalStateException("Target creature no longer exists");
        }

        if (context.exile()) {
            Card exiledCard = target.getCard();
            if (context.sourcePermanentId() != null && context.sourceCard() != null) {
                exileSupport.exilePermanentAndTrackWithSource(
                        gameData, target, context.sourcePermanentId(), context.sourceCard());
            } else {
                permanentRemovalService.removePermanentToExile(gameData, target);
                gameLogService.append(gameData, GameLog.cardThen(exiledCard, " is exiled."));
                log.info("Game {} - {} exiles {}", gameData.id, context.sourceCardName(), exiledCard.getName());
                permanentRemovalService.removeOrphanedAuras(gameData);
            }
        } else {
            destructionSupport.tryDestroyAndLog(gameData, target, context.sourceCardName(),
                    context.cannotBeRegenerated());
        }

        // Begun mid-resolution (opponent/target-player-chooses-creature-to-destroy effects) —
        // same parked-resolution resume requirement as handleSacrificeCreature above.
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    public void handleLandEquilibriumSacrifice(
            GameData gameData, UUID permanentId, PermanentChoiceContext.LandEquilibriumSacrifice context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (target == null
                || !gameData.playerBattlefields.getOrDefault(context.sacrificingPlayerId(), List.of())
                .contains(target)
                || !gameQueryService.isLand(gameData, target)) {
            throw new IllegalStateException("Chosen land no longer exists");
        }

        destructionSupport.sacrificeAndLog(gameData, target, context.sacrificingPlayerId());
        if (landEquilibriumSupport.beginNext(gameData, context.sacrificingPlayerId(),
                context.enteringCard(), context.landPlayZone(), context.remainingReplacements() - 1)) {
            return;
        }

        if (context.landPlayZone() != null) {
            battlefieldEntryService.processLandETBEffects(
                    gameData, context.sacrificingPlayerId(), context.enteringCard());
            ActionEvents.landPlayed(
                    gameData, context.sacrificingPlayerId(), context.enteringCard(), context.landPlayZone());
        }
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
        }
    }

    public void handleMaySacrificeForCounterOnSource(GameData gameData, UUID permanentId,
                                                     PermanentChoiceContext.MaySacrificeForCounterOnSource context) {
        if (context.counterAmount() instanceof SacrificedPermanentPower) {
            maySacrificeForCounterSupport.sacrificeThenAddCountersEqualToPower(
                    gameData, context.controllerId(), permanentId, context.sourcePermanentId(),
                    context.counterType());
        } else if (context.counterAmount() instanceof Fixed fixed) {
            maySacrificeForCounterSupport.sacrificeThenAddCounters(
                    gameData, context.controllerId(), permanentId, context.sourcePermanentId(),
                    context.counterType(), fixed.value());
        } else {
            throw new IllegalArgumentException("Unsupported counter amount for may-sacrifice choice: "
                    + context.counterAmount().getClass().getSimpleName());
        }

        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    public void handleChampionDeclined(GameData gameData, PermanentChoiceContext.ChampionCreature context) {
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (source != null) {
            destructionSupport.sacrificeAndLog(gameData, source, context.controllerId());
            gameLogService.append(gameData, GameLog.cardThen(source.getCard(),
                    ": its controller did not champion a creature."));
        } else {
            // Nothing is sacrificed, so nothing after this may stop the completion to be redone.
            gameData.deathReplacementsCanRerunEffect = false;
        }
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    public void handleExploitSacrifice(GameData gameData, UUID permanentId,
                                       PermanentChoiceContext.ExploitSacrifice ctx) {
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        if (toSacrifice == null) {
            throw new IllegalStateException("Chosen creature no longer exists");
        }

        Card exploitedCard = permanentRemovalService.snapshotEffectivePermanentCard(gameData, toSacrifice);
        Permanent sacrificedSnapshot = new Permanent(toSacrifice);
        int sacrificedPower = gameQueryService.getEffectivePower(gameData, toSacrifice);
        int sacrificedColorCount = gameQueryService.getEffectiveColors(gameData, toSacrifice).size();
        int sacrificedToughness = gameQueryService.getEffectiveToughness(gameData, toSacrifice);
        StackEntry originalEntry = gameData.pendingEffectResolutionEntry;
        if (originalEntry != null) {
            originalEntry.setSacrificedPermanentSnapshot(sacrificedSnapshot);
            originalEntry.setSacrificedPower(sacrificedPower);
            originalEntry.setSacrificedColorCount(sacrificedColorCount);
            originalEntry.setSacrificedToughness(sacrificedToughness);
        }

        destructionSupport.sacrificeAndLog(gameData, toSacrifice, ctx.controllerId());

        // CR 702.110: "exploits a creature" only if the exploit permanent was on the battlefield
        // as the ability started resolving (sacrificing itself still counts).
        if (ctx.sourceStillOnBattlefield()) {
            gameData.exploitedPermanentIdsBySource
                    .computeIfAbsent(ctx.sourcePermanentId(), ignored -> java.util.concurrent.ConcurrentHashMap.newKeySet())
                    .add(toSacrifice.getId());
            // The exploit ability belongs to the exploiting permanent's controller when the exploit happens,
            // which can differ from the player who chose the sacrifice (Profaner of the Dead under Illusory Gains).
            UUID exploitController = gameQueryService.findPermanentController(gameData, ctx.sourcePermanentId());
            ActionEvents.exploited(gameData, ctx.sourceCard(),
                    exploitController != null ? exploitController : ctx.controllerId(), ctx.sourcePermanentId(),
                    ctx.controllerId(), ctx.sourcePermanent(), exploitedCard, sacrificedPower);
            if (gameData.interaction.isAwaitingInput()) {
                return;
            }
        }

        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    public void handleSacrificePermanentThen(GameData gameData, UUID permanentId,
                                              PermanentChoiceContext.SacrificePermanentThen ctx) {
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        if (toSacrifice == null) {
            throw new IllegalStateException("Chosen permanent no longer exists");
        }

        UUID sourcePermanentId = ctx.sourcePermanentId();
        if (sourcePermanentId == null) {
            sourcePermanentId = gameData.playerBattlefields.get(ctx.controllerId()).stream()
                    .filter(permanent -> permanent.getOriginalCard().getId().equals(ctx.sourceCard().getId()))
                    .map(Permanent::getId)
                    .findFirst()
                    .orElse(null);
        }
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        StackEntry originalEntry = gameData.pendingEffectResolutionEntry;
        Permanent sourcePermanentSnapshot = sourcePermanent == null
                ? originalEntry == null ? null : originalEntry.getSourcePermanentSnapshot()
                : new Permanent(sourcePermanent);

        int sacrificedPower = gameQueryService.getEffectivePower(gameData, toSacrifice);
        int sacrificedColorCount = gameQueryService.getEffectiveColors(gameData, toSacrifice).size();
        int sacrificedToughness = gameQueryService.getEffectiveToughness(gameData, toSacrifice);
        Permanent sacrificedSnapshot = new Permanent(toSacrifice);
        Set<CardType> sacrificedTypes = gameQueryService.getEffectiveCardTypes(gameData, toSacrifice);
        Card sacrificedCharacteristics = toSacrifice.getCard().createRuntimeCopy();
        sacrificedCharacteristics.setType(sacrificedTypes.stream().findFirst().orElse(null));
        sacrificedCharacteristics.setAdditionalTypes(Set.copyOf(sacrificedTypes));
        sacrificedCharacteristics.setSubtypes(
                permanentRemovalService.snapshotEffectivePermanentCard(gameData, toSacrifice).getSubtypes());
        sacrificedCharacteristics.freeze();
        sacrificedSnapshot.setCard(sacrificedCharacteristics);
        if (originalEntry != null) {
            originalEntry.setSacrificedPermanentSnapshot(sacrificedSnapshot);
            originalEntry.setSacrificedPower(sacrificedPower);
            originalEntry.setSacrificedColorCount(sacrificedColorCount);
            originalEntry.setSacrificedToughness(sacrificedToughness);
        }

        destructionSupport.sacrificeAndLog(gameData, toSacrifice, ctx.controllerId());

        if (!ctx.reflexive()) {
            if (ctx.thenEffect() != null) {
                if (originalEntry == null) {
                    throw new IllegalStateException("No pending effect resolution for synchronous sacrifice follow-up");
                }
                int followUpIndex = originalEntry.getResolvingEffectIndex() >= 0
                        ? originalEntry.getResolvingEffectIndex() + 1
                        : gameData.pendingEffectResolutionIndex;
                originalEntry.insertEffectsToResolve(followUpIndex, List.of(ctx.thenEffect()));
                gameData.pendingEffectResolutionIndex = followUpIndex;
            }
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
            return;
        }

        // Execute the "if/when you do" effect by pushing it onto the stack as a triggered ability.
        // A null thenEffect means a bare "sacrifice a permanent" with no follow-up.
        // When the rider needs a target (Sorin, Imperious Bloodlord: "When you do, … deals 3 damage
        // to any target"), choose the target as the reflexive trigger goes on the stack.
        if (ctx.thenEffect() == null) {
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // "When you do" is an ability of its own (CR 603.12): it records what the resolving entry was about and the
        // permanent sacrificed, and the stack door announces its mode and chooses its targets as it goes on the stack
        // (CR 603.3c, 603.3d).
        List<CardEffect> recordEffects = List.of(ctx.thenEffect());
        StackEntry record = originalEntry != null
                ? ReflexiveAbilitySupport.record(gameData, originalEntry, recordEffects,
                        ctx.sourceCard().getName() + "'s effect", sourcePermanentId)
                : TriggeredAbilityStackService.madeAbility(ctx.sourceCard(), ctx.controllerId(),
                        ctx.sourceCard().getName() + "'s effect", recordEffects, 0, sourcePermanentId);
        if (originalEntry != null && originalEntry.getTargetCardIds() != null
                && !originalEntry.getTargetCardIds().isEmpty()
                && ctx.thenEffect().targetSpec().declaredTarget() == null
                && ctx.sourceCard().getEffectTargetIndex(ctx.thenEffect()) < 0) {
            // "Those cards": the cards the resolving entry targeted, which an ability that chooses no target of its
            // own acts on.
            record.setTargetCardIds(new ArrayList<>(originalEntry.getTargetCardIds()));
        }
        record.setSacrificedPermanentSnapshot(sacrificedSnapshot);
        record.setSacrificedPower(sacrificedPower);
        record.setSacrificedColorCount(sacrificedColorCount);
        record.setSacrificedToughness(sacrificedToughness);
        record.setSourcePermanentSnapshot(sourcePermanentSnapshot);
        triggeredAbilityStackService.putMade(gameData, record);
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Torment of Hailfire: {@code ctx.playerId()} sacrifices the nonland permanent they chose, then the
     * paused spell resumes ({@code TormentOfHailfireEffectHandler} re-runs to advance to the next opponent).
     */
    public void handleTormentSacrifice(GameData gameData, UUID permanentId,
                                       PermanentChoiceContext.TormentSacrifice ctx) {
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        if (toSacrifice != null && gameData.torment.active && gameData.torment.deferred
                && ctx.playerId().equals(gameData.torment.currentOpponentId)) {
            gameData.torment.chosenSacrifices.add(permanentId);
        } else if (toSacrifice != null) {
            destructionSupport.sacrificeAndLog(gameData, toSacrifice, ctx.playerId());
        }

        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Checks an answer to an as-enters player choice ({@code ChoosePlayerOnEnterEffect}) without changing anything:
     * exactly as many different players as the effect names, each one it may choose. A multi-player prompt is
     * checked with this before its input is cleared, so a wrong answer leaves the choice awaited.
     *
     * @return the entering permanent's player-choice effect
     * @throws IllegalStateException when the entering permanent is gone or the answer is not a legal choice
     */
    public ChoosePlayerOnEnterEffect validateChosenPlayersAsEnter(GameData gameData, List<UUID> chosenPlayerIds,
                                                                  PermanentChoiceContext.ChoosePlayerAsEnter context) {
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());
        if (entering == null) {
            throw new IllegalStateException("Entering permanent no longer exists");
        }
        ChoosePlayerOnEnterEffect choice = AsEntersPlayerChoiceSupport.find(entering);
        if (choice == null) {
            throw new IllegalStateException("Entering permanent has no player to choose");
        }
        List<UUID> candidates = AsEntersPlayerChoiceSupport.candidates(gameData, context.controllerId(), choice);
        if (chosenPlayerIds == null || chosenPlayerIds.size() != choice.playerCount()
                || chosenPlayerIds.stream().distinct().count() != chosenPlayerIds.size()
                || !candidates.containsAll(chosenPlayerIds)) {
            throw new IllegalStateException(choice.opponentsOnly()
                    ? "Choose " + choice.playerCount() + " different opponent(s)"
                    : "Choose " + choice.playerCount() + " different player(s)");
        }
        return choice;
    }

    /**
     * The answer to an as-enters player choice ({@code ChoosePlayerOnEnterEffect}) made by choosing several players:
     * {@link #recordChosenPlayersAsEnter}, then the answer ends with state-based actions unless the entry asked
     * something more.
     */
    public void handleChoosePlayersAsEnter(GameData gameData, List<UUID> chosenPlayerIds,
                                           PermanentChoiceContext.ChoosePlayerAsEnter context) {
        recordChosenPlayersAsEnter(gameData, chosenPlayerIds, context);
        if (!gameData.interaction.isAwaitingInput()) {
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
        }
    }

    /**
     * Records the chosen players of an as-enters player choice ({@code ChoosePlayerOnEnterEffect}) on the entering
     * permanent, announces a choice that isn't secret, and goes on with its entry abilities. The caller ends the
     * answer.
     */
    public void recordChosenPlayersAsEnter(GameData gameData, List<UUID> chosenPlayerIds,
                                           PermanentChoiceContext.ChoosePlayerAsEnter context) {
        ChoosePlayerOnEnterEffect choice = validateChosenPlayersAsEnter(gameData, chosenPlayerIds, context);
        Permanent entering = gameQueryService.findPermanentById(gameData, context.enteringPermanentId());

        entering.recordAsEntersPlayerChoice(context.controllerId(), chosenPlayerIds);
        List<String> chosenNames = chosenPlayerIds.stream().map(gameData.playerIdToName::get).toList();
        if (!choice.secret()) {
            gameLogService.append(gameData, GameLog.cardThen(entering.getCard(),
                    " chooses " + String.join(" and ", chosenNames) + "."));
        }
        log.info("Game {} - {} chooses {}", gameData.id, entering.getCard().getName(), chosenNames);
        // What the entering permanent notes from the chosen opponent (Favored Enemy) is noted now.
        battlefieldEntryService.beginPlayerChoiceAsEnters(gameData, context.controllerId(), context.card(),
                entering, context.targetId(), context.wasCastFromHand(), context.etbMode(), context.xValue(),
                context.kicked(), context.targetIds(), context.repeatedAdditionalCosts(),
                context.convokeCreatureIds());

        battlefieldEntryService.processCreatureETBEffects(
                gameData, context.controllerId(), context.card(), context.targetId(), context.wasCastFromHand(),
                context.etbMode(), context.xValue(), context.kicked(), context.targetIds(),
                context.repeatedAdditionalCosts(), context.convokeCreatureIds());
    }

    public void handlePendingAuraPlacement(GameData gameData, UUID playerId, UUID permanentId) {
        Card auraCard = gameData.interaction.consumePendingAuraCard();
        Card auraOriginalCard = gameData.interaction.consumePendingAuraOriginalCard();
        UUID auraOwnerId = gameData.interaction.consumePendingAuraOwnerId();
        // If an explicit aura owner was set (e.g. Necrotic Plague), use it instead of the chooser
        UUID auraControllerId = auraOwnerId != null ? auraOwnerId : playerId;
        EnterWithCountersEffect auraEntryReplacement = gameData.interaction.consumePendingAuraEntryReplacement();
        ReturnCardFromGraveyardEffect auraGraveyardReturn = gameData.interaction.consumePendingAuraGraveyardReturn();

        Permanent enchantTarget = gameQueryService.findPermanentById(gameData, permanentId);
        boolean playerTarget = gameData.playerIds.contains(permanentId);
        if (enchantTarget == null && !playerTarget) {
            throw new IllegalStateException("Target permanent no longer exists");
        }
        if (playerTarget) {
            if (!auraAttachmentService.canEnchantPlayer(gameData, auraCard, auraControllerId, permanentId)) {
                throw new IllegalStateException("Aura cannot enchant that player");
            }
        } else if (auraCard.isAura()
                && !auraAttachmentService.canEnchant(gameData, auraCard, auraControllerId, enchantTarget)) {
            throw new IllegalStateException("Aura cannot enchant that permanent");
        } else if (auraCard.getSubtypes().contains(CardSubtype.EQUIPMENT)
                && !equipSupport.canAttachEquipment(gameData, new Permanent(auraCard), enchantTarget)) {
            throw new IllegalStateException("Equipment cannot attach to that permanent");
        }

        if (gameData.warpWorldOperation.sourceName != null) {
            gameData.warpWorldOperation.pendingEnchantmentPlacements.add(
                    new WarpWorldEnchantmentPlacement(auraControllerId, auraCard, permanentId)
            );

            if (!gameData.warpWorldOperation.pendingAuraChoices.isEmpty()) {
                warpWorldService.beginNextPendingWarpWorldAuraChoice(gameData);
                return;
            }
            warpWorldService.placePendingWarpWorldEnchantments(gameData);
            if (!gameData.pendingLibraryBottomReorders.isEmpty()) {
                warpWorldService.beginNextPendingLibraryBottomReorder(gameData);
                return;
            }
            warpWorldService.finalizePendingWarpWorld(gameData);
            if (gameData.interaction.isAwaitingInput()) {
                return;
            }
        } else {
            Permanent auraPerm = new Permanent(auraOriginalCard != null ? auraOriginalCard : auraCard);
            auraPerm.setCard(auraCard);
            auraPerm.setAttachedTo(permanentId);
            if (auraGraveyardReturn != null && auraGraveyardReturn.enterTapped()) {
                auraPerm.tap();
            }
            if (auraGraveyardReturn != null) {
                // The return's counters are put on it as it enters, with its other entry counters (CR 122.6).
                if (auraGraveyardReturn.enterWithCounters() != null) {
                    for (com.github.laxika.magicalvibes.model.CounterType counterType
                            : auraGraveyardReturn.enterWithCounters()) {
                        auraPerm.enterWithCounters(counterType, 1);
                    }
                }
                if (auraGraveyardReturn.enterWithCounter() != null && auraGraveyardReturn.enterWithCounterCount() > 0) {
                    auraPerm.enterWithCounters(auraGraveyardReturn.enterWithCounter(),
                            auraGraveyardReturn.enterWithCounterCount());
                }
            }
            if (auraEntryReplacement != null) {
                battlefieldEntryService.putPermanentOntoBattlefield(gameData, auraControllerId, auraPerm,
                        battlefieldEntryService.snapshotEnterTappedTypes(gameData), List.of(), auraEntryReplacement);
            } else {
                battlefieldEntryService.putPermanentOntoBattlefield(gameData, auraControllerId, auraPerm);
            }
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, auraControllerId, auraCard, null, false);
            if (auraGraveyardReturn != null) {
                if (auraGraveyardReturn.grantHaste()) {
                    gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, auraPerm).renderPublic(),
                            auraPerm.getId(), auraControllerId,
                            new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), auraPerm.getId(), Duration.PERMANENT);
                }
                if (auraGraveyardReturn.exileIfLeavesBattlefield()) {
                    auraPerm.setExileIfLeavesBattlefield(true);
                }
                // What the returned permanent gains ("It gains 'If this permanent would leave the battlefield,
                // exile it instead …'", Spirit-Sister's Call), as for any other returned permanent.
                if (auraGraveyardReturn.battlefieldEffectGrants() != null) {
                    Duration grantDuration = auraGraveyardReturn.battlefieldEffectGrantDuration() == null
                            ? Duration.PERMANENT : auraGraveyardReturn.battlefieldEffectGrantDuration();
                    for (CardEffect grant : auraGraveyardReturn.battlefieldEffectGrants()) {
                        gameData.addEffectOnPermanent(auraCard.getName(), null, auraControllerId, grant,
                                auraPerm.getId(), grantDuration);
                    }
                }
                if (auraGraveyardReturn.exileAtEndStep()) {
                    DelayedPermanentActions.scheduleForResolution(gameData, auraControllerId, auraPerm,
                            new DelayedPermanentAction(auraPerm.getId(), DelayedPermanentActionKind.EXILE_AT_END_STEP),
                            ActivePlayer.ANY);
                }
            }

            boolean hasControlEffect = enchantTarget != null && auraCard.getStaticEffects().stream()
                    .anyMatch(e -> e instanceof ControlEnchantedCreatureEffect);
            if (hasControlEffect) {
                boolean monarchBound = auraCard.getStaticEffects().stream()
                        .anyMatch(e -> e instanceof ControlEnchantedCreatureEffect control
                                && control.controlledByMonarch());
                if (!monarchBound) {
                    creatureControlService.applyControlEffect(gameData, auraControllerId, enchantTarget,
                            new ControlEnchantedCreatureEffect(), Duration.WHILE_ATTACHED,
                            auraPerm.getId(), auraCard.getName());
                } else if (gameData.monarchPlayerId != null) {
                    creatureControlService.applyControlEffect(gameData, gameData.monarchPlayerId, enchantTarget,
                            new ControlEnchantedCreatureEffect(true), Duration.WHILE_ATTACHED,
                            auraPerm.getId(), auraCard.getName());
                }
            }

            String playerName = gameData.playerIdToName.get(auraControllerId);
            
            GameLog.Builder logBuilder = GameLog.builder().card(auraCard)
                    .text(" enters the battlefield attached to ");
            if (enchantTarget != null) {
                logBuilder.card(enchantTarget.getCard());
            } else {
                logBuilder.text(gameData.playerIdToName.get(permanentId));
            }
            gameLogService.append(gameData, logBuilder.text(" under " + playerName + "'s control.").build());
            log.info("Game {} - {} puts {} onto battlefield attached to {}",
                    gameData.id, playerName, auraCard.getName(),
                    enchantTarget != null ? enchantTarget.getCard().getName() : gameData.playerIdToName.get(permanentId));
        }

        // Aura placements are begun by normalfx handlers mid-resolution (including Warp World,
        // whose own entry is parked while the choices run) — the epilogue resumes the parked entry.
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }
}
