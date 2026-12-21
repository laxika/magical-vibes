package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.BasicLandSearchQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseCreatureForEachPlayerThenSacrificeNonsharingCreaturesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseLandOfEachBasicTypeThenDestroyEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachOpponentSacrificesArtifactAndNonartifactCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachPlayerSacrificesOneOfEachTypeEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TargetPlayerSacrificesCreatureAndPlaneswalkerEffectHandler;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Permanents chosen to be sacrificed or destroyed, or kept while the rest are:
 * <ul>
 *   <li>a forced sacrifice ("target player sacrifices N", and "each player sacrifices N", whose chosen permanents are
 *       all sacrificed at once after the last chooser), its count or greatest power recorded and its basic land
 *       searches begun after;</li>
 *   <li>the sacrifices where several choosers or kinds are asked in turn, the picks kept in the context until the
 *       batch: the controller's and a target player's creature, Speedbrood Stalker's creature or planeswalker, a
 *       creature and a planeswalker, an artifact and a nonartifact creature, one of each type (Release), the
 *       creatures kept for Winnowing;</li>
 *   <li>the permanents kept while the rest are destroyed, and Sundering Titan's land of each basic type;</li>
 *   <li>a resolving effect's sacrifice ransom (CR 118.12a) — or, for its other costs, the permanents returned or
 *       tapped — after which the asking resolution resumes;</li>
 *   <li>the permanents a player destroys, or sacrifices any number of;</li>
 *   <li>the creatures sacrificed for devour (CR 702.82a), for an "as this enters, sacrifice any number" payoff, or to
 *       let a permanent enter (none declines), after which the paused entry resumes;</li>
 *   <li>"you may sacrifice this; if you do, destroy target creature" and an attack's sacrifice cost.</li>
 * </ul>
 * Each changes nothing before it sacrifices or destroys: it only reads (power, toughness, the chosen cards) or asks
 * the next chooser with the picks so far kept in the immutable context, then removes the whole batch at once, so a
 * creature's competing death replacements are asked about before anything leaves (CR 616.1) and the answer is
 * applied again once they are chosen. Speedbrood Stalker's choice sacrifices one permanent at a time, so only its first
 * sacrifice can still ask; "if you do, destroy" asks again about its destroy, a second event, once the source is
 * sacrificed. A ransom of returned or tapped permanents kills nothing and isn't asked about.
 *
 * <p>Each ends as its branch did: the next chooser's or basic land search's prompt, or the entry going on, ends it
 * ({@link Epilogue#NONE}); otherwise most end with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES}, as they
 * answer in the middle of a resolution, and Release, Winnowing, Sundering Titan, a ransom of returned or tapped
 * permanents and a sacrifice to enter end with {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}. An answer the game state makes
 * illegal (a creature and a planeswalker not both chosen, an attack cost paid with a permanent the attacker no longer
 * controls, a permanent to sacrifice that is gone or no longer eligible, a ransom the cost doesn't accept) is refused
 * and the prompt stays.
 */
@Component
@RequiredArgsConstructor
public class SacrificeOrDestroyChosenContinuation
        implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final DestructionSupport destructionSupport;
    private final BasicLandSearchQueueSupport basicLandSearchQueueSupport;
    private final BattlefieldEntryService battlefieldEntryService;
    private final PreEntryChoiceSupport preEntryChoiceSupport;
    private final ResolutionCostPaymentService resolutionCostPaymentService;
    private final ControllerAndTargetPlayerChooseCreaturesThenSacrificeEffectHandler
            controllerAndTargetPlayerChooseCreaturesThenSacrificeHandler;
    private final TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentEffectHandler
            targetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentHandler;
    private final TargetPlayerSacrificesCreatureAndPlaneswalkerEffectHandler
            targetPlayerSacrificesCreatureAndPlaneswalkerHandler;
    private final EachOpponentSacrificesArtifactAndNonartifactCreatureEffectHandler
            eachOpponentSacrificesArtifactAndNonartifactCreatureHandler;
    private final EachPlayerSacrificesOneOfEachTypeEffectHandler eachPlayerSacrificesOneOfEachTypeHandler;
    private final ChooseCreatureForEachPlayerThenSacrificeNonsharingCreaturesEffectHandler winnowingHandler;
    private final ChooseLandOfEachBasicTypeThenDestroyEffectHandler chooseLandOfEachBasicTypeThenDestroyHandler;
    private final ObjectProvider<PermanentChoiceHandlerService> permanentChoiceHandlerService;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ForcedSacrifice.class,
                MultiPermanentChoiceContext.ControllerAndTargetPlayerChooseCreaturesThenSacrifice.class,
                MultiPermanentChoiceContext.TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosen.class,
                MultiPermanentChoiceContext.TargetPlayerSacrificesCreatureAndPlaneswalker.class,
                MultiPermanentChoiceContext.EachOpponentSacrificesArtifactAndNonartifactCreature.class,
                MultiPermanentChoiceContext.EachPlayerSacrificeOneOfEachTypeChoice.class,
                MultiPermanentChoiceContext.WinnowingChoice.class,
                MultiPermanentChoiceContext.DestroyRestChoice.class,
                MultiPermanentChoiceContext.ChooseLandOfEachBasicTypeThenDestroyChoice.class,
                MultiPermanentChoiceContext.ResolutionCostPayment.class,
                MultiPermanentChoiceContext.ForcedDestroy.class,
                MultiPermanentChoiceContext.SacrificeAnyNumberAndRecordCount.class,
                MultiPermanentChoiceContext.DevourSacrifice.class,
                MultiPermanentChoiceContext.SacrificeAsEntersForCounters.class,
                MultiPermanentChoiceContext.SacrificePermanentsToEnter.class,
                MultiPermanentChoiceContext.SacrificeSelfToDestroy.class,
                MultiPermanentChoiceContext.SacrificeAttackCost.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        UUID playerId = player.getId();
        switch (context) {
            case MultiPermanentChoiceContext.TargetPlayerSacrificesCreatureAndPlaneswalker ctx -> {
                if (ctx.requiredCount() == 2) {
                    boolean hasCreature = permanentIds.stream().anyMatch(ctx.creatureIds()::contains);
                    boolean hasPlaneswalker = permanentIds.stream().anyMatch(ctx.planeswalkerIds()::contains);
                    if (!hasCreature || !hasPlaneswalker) {
                        throw new IllegalStateException("The selection must include a creature and a planeswalker");
                    }
                }
            }
            case MultiPermanentChoiceContext.EachOpponentSacrificesArtifactAndNonartifactCreature ctx -> {
                if (ctx.requiredCount() == 2) {
                    boolean hasArtifactCreature = permanentIds.stream().anyMatch(ctx.artifactCreatureIds()::contains);
                    boolean hasNonartifactCreature =
                            permanentIds.stream().anyMatch(ctx.nonartifactCreatureIds()::contains);
                    if (!hasArtifactCreature || !hasNonartifactCreature) {
                        throw new IllegalStateException(
                                "The selection must include an artifact creature and a nonartifact creature");
                    }
                }
            }
            case MultiPermanentChoiceContext.SacrificeAttackCost ignored -> {
                if (!allControlledBy(gameData, playerId, permanentIds)) {
                    throw new IllegalStateException("A selected permanent is no longer controlled by the attacker");
                }
            }
            case MultiPermanentChoiceContext.SacrificePermanentsToEnter ignored -> {
                if (permanentIds.stream().anyMatch(id -> gameQueryService.findPermanentById(gameData, id) == null)) {
                    throw new IllegalStateException("A selected permanent no longer exists");
                }
            }
            case MultiPermanentChoiceContext.SacrificeAsEntersForCounters ctx -> {
                if (permanentIds.stream().anyMatch(id -> !eligibleToSacrificeAsEnters(gameData, playerId, id, ctx))) {
                    throw new IllegalStateException("A selected permanent is no longer eligible to sacrifice");
                }
            }
            case MultiPermanentChoiceContext.ResolutionCostPayment payment ->
                    resolutionCostPaymentService.validateMultiPermanentChoice(gameData, playerId, permanentIds,
                            payment);
            default -> {
            }
        }
    }

    /**
     * Whether {@code playerId} still controls every permanent in {@code permanentIds}: an attack cost is paid only with
     * the attacker's own permanents, and one that left or changed control since the prompt makes the answer illegal.
     */
    private boolean allControlledBy(GameData gameData, UUID playerId, List<UUID> permanentIds) {
        return permanentIds.stream().allMatch(permanentId ->
                gameQueryService.findPermanentById(gameData, permanentId) != null
                        && playerId.equals(gameQueryService.findPermanentController(gameData, permanentId)));
    }

    /**
     * Whether {@code permanentId} may still be sacrificed as {@code context}'s permanent enters: on the battlefield,
     * not the entering permanent, controlled by {@code playerId} and matching the effect's filter.
     */
    private boolean eligibleToSacrificeAsEnters(GameData gameData, UUID playerId, UUID permanentId,
                                                MultiPermanentChoiceContext.SacrificeAsEntersForCounters context) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(context.entryRequest().permanent().getCard().getId())
                .withSourceControllerId(context.controllerId());
        return permanent != null
                && !permanentId.equals(context.entryRequest().permanent().getId())
                && playerId.equals(gameQueryService.findPermanentController(gameData, permanentId))
                && predicateEvaluationService.matchesPermanentPredicate(permanent, context.effect().filter(),
                filterContext);
    }

    /** Every answer but a ransom of permanents to return or tap sacrifices or destroys before it changes anything. */
    @Override
    public boolean killsBeforeChangingAnything(MultiPermanentChoiceContext context, List<UUID> permanentIds) {
        return !(context instanceof MultiPermanentChoiceContext.ResolutionCostPayment payment)
                || payment.cost() instanceof SacrificePermanentCost
                || payment.cost() instanceof SacrificeCreaturesWithTotalPowerCost;
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        UUID playerId = player.getId();
        return switch (context) {
            case MultiPermanentChoiceContext.SacrificeSelfToDestroy ctx ->
                    sacrificeSelfToDestroy(gameData, player, permanentIds, ctx);
            case MultiPermanentChoiceContext.SacrificeAttackCost ignored ->
                    sacrificeAttackCost(gameData, playerId, permanentIds);
            case MultiPermanentChoiceContext.ForcedSacrifice ctx -> forcedSacrifice(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.ControllerAndTargetPlayerChooseCreaturesThenSacrifice ctx -> {
                controllerAndTargetPlayerChooseCreaturesThenSacrificeHandler.completeChoice(gameData, permanentIds,
                        ctx);
                yield unlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            }
            case MultiPermanentChoiceContext.TargetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosen ctx -> {
                targetPlayerChoosesCreatureOrPlaneswalkerThenSacrificesChosenPermanentHandler.completeChoice(
                        gameData, permanentIds, ctx);
                yield unlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            }
            case MultiPermanentChoiceContext.TargetPlayerSacrificesCreatureAndPlaneswalker ctx -> {
                targetPlayerSacrificesCreatureAndPlaneswalkerHandler.completeChoice(gameData, permanentIds, ctx);
                permanentRemovalService.removeOrphanedAuras(gameData);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.EachOpponentSacrificesArtifactAndNonartifactCreature ctx -> {
                eachOpponentSacrificesArtifactAndNonartifactCreatureHandler.completeChoice(gameData, permanentIds,
                        ctx);
                yield removeOrphanedAurasUnlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            }
            case MultiPermanentChoiceContext.EachPlayerSacrificeOneOfEachTypeChoice ctx -> {
                eachPlayerSacrificesOneOfEachTypeHandler.completeChoice(gameData, permanentIds, ctx);
                yield removeOrphanedAurasUnlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS);
            }
            case MultiPermanentChoiceContext.WinnowingChoice ctx -> {
                winnowingHandler.completeChoice(gameData, permanentIds, ctx);
                yield removeOrphanedAurasUnlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS);
            }
            case MultiPermanentChoiceContext.DestroyRestChoice ctx -> {
                destructionSupport.completeDestroyRestChoice(gameData, permanentIds, ctx);
                yield removeOrphanedAurasUnlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
            }
            case MultiPermanentChoiceContext.ChooseLandOfEachBasicTypeThenDestroyChoice ctx -> {
                chooseLandOfEachBasicTypeThenDestroyHandler.completeChoice(gameData, permanentIds, ctx);
                yield removeOrphanedAurasUnlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS);
            }
            case MultiPermanentChoiceContext.ResolutionCostPayment ctx -> {
                // The payer chose the permanents that pay the cost; the asking resolution resumes with the choice to
                // pay made.
                resolutionCostPaymentService.completeMultiPermanentChoice(gameData, playerId, permanentIds, ctx);
                yield killsBeforeChangingAnything(ctx, permanentIds) ? Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES
                        : Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case MultiPermanentChoiceContext.ForcedDestroy ctx -> forcedDestroy(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.SacrificeAnyNumberAndRecordCount ignored ->
                    sacrificeAnyNumberAndRecordCount(gameData, playerId, permanentIds);
            case MultiPermanentChoiceContext.DevourSacrifice ctx -> {
                preEntryChoiceSupport.completeDevour(gameData, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.SacrificeAsEntersForCounters ctx -> {
                preEntryChoiceSupport.completeSacrifice(gameData, playerId, permanentIds, ctx);
                yield Epilogue.NONE;
            }
            case MultiPermanentChoiceContext.SacrificePermanentsToEnter ctx ->
                    sacrificePermanentsToEnter(gameData, playerId, permanentIds, ctx);
            default -> throw new IllegalStateException("Not a sacrifice or destroy choice: " + context);
        };
    }

    private static Epilogue unlessAwaiting(GameData gameData, Epilogue epilogue) {
        return gameData.interaction.isAwaitingInput() ? Epilogue.NONE : epilogue;
    }

    /**
     * Ends with the next chooser's prompt when one was asked; otherwise removes orphaned Auras and ends with
     * {@code epilogue}.
     */
    private Epilogue removeOrphanedAurasUnlessAwaiting(GameData gameData, Epilogue epilogue) {
        if (gameData.interaction.isAwaitingInput()) {
            return Epilogue.NONE;
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
        return epilogue;
    }

    private Epilogue sacrificeSelfToDestroy(GameData gameData, Player player, List<UUID> permanentIds,
                                            MultiPermanentChoiceContext.SacrificeSelfToDestroy context) {
        UUID playerId = player.getId();
        UUID sourcePermId = context.sourcePermanentId();

        if (permanentIds.isEmpty()) {
            // Nothing leaves, so nothing after this may stop the completion to be redone.
            gameData.deathReplacementsCanRerunEffect = false;
        } else if (context.sourceSacrificed()) {
            destroyChosenAfterSacrifice(gameData, permanentIds.getFirst(), context);
        } else {
            Permanent source = gameQueryService.findPermanentById(gameData, sourcePermId);
            UUID sourceController = source == null ? null
                    : gameQueryService.findPermanentController(gameData, sourcePermId);
            if (source != null && playerId.equals(sourceController)) {
                if (destructionSupport.sacrificeAndLog(gameData, source, playerId).sacrificed()) {
                    // "If you do": the destroy is a second event, asked about once the sacrifice is done; a question
                    // stops only this part, which is then completed again on its own.
                    MultiPermanentChoiceContext.SacrificeSelfToDestroy destroy =
                            new MultiPermanentChoiceContext.SacrificeSelfToDestroy(
                                    sourcePermId, context.cannotBeRegenerated(), true);
                    if (permanentChoiceHandlerService.getObject().runAskingDeathReplacementsFirst(gameData,
                            () -> destroyChosenAfterSacrifice(gameData, permanentIds.getFirst(), destroy),
                            new GameData.ContinuationReplay(player, new PendingInteraction.MultiPermanentChoice(
                                    playerId, List.copyOf(permanentIds), 1, destroy, ""),
                                    List.copyOf(permanentIds)))) {
                        return Epilogue.NONE;
                    }
                }
                permanentRemovalService.removeOrphanedAuras(gameData);
            } else {
                gameData.deathReplacementsCanRerunEffect = false;
                String logEntry = "Source creature no longer exists — sacrifice trigger fizzles.";
                gameLogService.append(gameData, GameLog.text(logEntry));
            }
        }

        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    /** Destroys the creature chosen for {@code context} once its source was sacrificed ("if you do"). */
    private void destroyChosenAfterSacrifice(GameData gameData, UUID chosenPermId,
                                             MultiPermanentChoiceContext.SacrificeSelfToDestroy context) {
        Permanent target = gameQueryService.findPermanentById(gameData, chosenPermId);
        if (target == null) {
            gameData.deathReplacementsCanRerunEffect = false;
            return;
        }
        destructionSupport.tryDestroyAndLog(gameData, target, "sacrifice trigger", context.cannotBeRegenerated(),
                false);
    }

    private Epilogue sacrificeAttackCost(GameData gameData, UUID playerId, List<UUID> permanentIds) {
        List<Permanent> sacrificed = new ArrayList<>();
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null) {
                sacrificed.add(permanent);
            }
        }
        // The cost is paid all at once, so the sacrifices are one event.
        destructionSupport.sacrificeTogether(gameData, sacrificed, playerId);
        permanentRemovalService.removeOrphanedAuras(gameData);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    private Epilogue forcedSacrifice(GameData gameData, List<UUID> permanentIds,
                                     MultiPermanentChoiceContext.ForcedSacrifice context) {
        boolean simultaneousFlow = context.simultaneousFlow()
                || !context.accumulatedSacrificeIds().isEmpty()
                || !context.remainingChoosers().isEmpty();

        if (simultaneousFlow) {
            // "Each player sacrifices" flow — defer actual sacrifice until all players have chosen.
            // Per CR 101.4: all chosen permanents are sacrificed at the same time.
            List<UUID> allIds = new ArrayList<>(context.accumulatedSacrificeIds());
            allIds.addAll(permanentIds);

            if (!context.remainingChoosers().isEmpty()) {
                // More players still need to choose — prompt the next one
                destructionSupport.beginNextForcedSacrificeFromQueue(gameData,
                        context.remainingChoosers(), allIds, true, context.afterSacrifices(),
                        context.recordSacrificedCount(), context.recordSacrificedPower());
                return Epilogue.NONE;
            }

            // All players have chosen — sacrifice all simultaneously
            int sacrificedPower = context.recordSacrificedPower()
                    ? maxEffectivePower(gameData, allIds) : 0;
            performForcedSacrificeWithResolvingController(gameData, allIds);
            if (context.recordSacrificedPower() && gameData.pendingEffectResolutionEntry != null) {
                gameData.pendingEffectResolutionEntry.setEventValue(sacrificedPower);
            }
        } else {
            // Direct forced sacrifice (e.g. Phyrexian Obliterator) — sacrifice immediately
            int sacrificedPower = context.recordSacrificedPower()
                    ? maxEffectivePower(gameData, permanentIds) : 0;
            performForcedSacrificeWithResolvingController(gameData, permanentIds);
            if (context.recordSacrificedPower() && gameData.pendingEffectResolutionEntry != null) {
                gameData.pendingEffectResolutionEntry.setEventValue(sacrificedPower);
            }
        }

        if (context.recordSacrificedCount() && gameData.pendingEffectResolutionEntry != null) {
            int sacrificedCount = simultaneousFlow
                    ? context.accumulatedSacrificeIds().size() + permanentIds.size()
                    : permanentIds.size();
            gameData.pendingEffectResolutionEntry.setEventValue(sacrificedCount);
        }

        permanentRemovalService.removeOrphanedAuras(gameData);

        if (context.afterSacrifices() != null
                && basicLandSearchQueueSupport.advance(gameData, context.afterSacrifices())) {
            return Epilogue.NONE;
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    private int maxEffectivePower(GameData gameData, List<UUID> permanentIds) {
        return permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .mapToInt(permanent -> gameQueryService.getEffectivePower(gameData, permanent))
                .max()
                .orElse(0);
    }

    private void performForcedSacrificeWithResolvingController(GameData gameData, List<UUID> permanentIds) {
        UUID previousControllerId = gameData.currentlyResolvingControllerId;
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        if (pendingEntry != null) {
            gameData.currentlyResolvingControllerId = pendingEntry.getControllerId();
        }
        try {
            destructionSupport.performSimultaneousSacrifice(gameData, permanentIds);
        } finally {
            gameData.currentlyResolvingControllerId = previousControllerId;
        }
    }

    private Epilogue forcedDestroy(GameData gameData, List<UUID> permanentIds,
                                   MultiPermanentChoiceContext.ForcedDestroy context) {
        // Chosen permanents are destroyed simultaneously (regeneration/indestructible apply).
        List<Permanent> permanents = permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .toList();
        destructionSupport.destroyBatch(gameData, permanents, context.sourceName(), false);

        permanentRemovalService.removeOrphanedAuras(gameData);
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    private Epilogue sacrificeAnyNumberAndRecordCount(GameData gameData, UUID playerId, List<UUID> permanentIds) {
        List<Permanent> selected = permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .filter(permanent -> playerId.equals(
                        gameQueryService.findPermanentController(gameData, permanent.getId())))
                .toList();
        // The sacrifices are added to the resolving entry's SACRIFICE step as they happen.
        destructionSupport.sacrificeTogether(gameData, selected, playerId);
        permanentRemovalService.removeOrphanedAuras(gameData);

        if (selected.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.text(gameData.playerIdToName.get(playerId) + " sacrifices no permanents."));
        }
        return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    private Epilogue sacrificePermanentsToEnter(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                                MultiPermanentChoiceContext.SacrificePermanentsToEnter context) {
        if (permanentIds.isEmpty()) {
            // Nothing leaves, so nothing after this may stop the completion to be redone.
            gameData.deathReplacementsCanRerunEffect = false;
        } else {
            List<Permanent> permanents = permanentIds.stream()
                    .map(id -> gameQueryService.findPermanentById(gameData, id))
                    .filter(Objects::nonNull)
                    .toList();
            destructionSupport.sacrificeTogether(gameData, permanents, playerId);
            permanentRemovalService.removeOrphanedAuras(gameData);
        }

        battlefieldEntryService.completeSacrificePermanentsToEnter(
                gameData, context.controllerId(), context.enteringPermanent(), !permanentIds.isEmpty());

        return unlessAwaiting(gameData, Epilogue.SBA_MAY_THEN_AUTO_PASS);
    }
}
