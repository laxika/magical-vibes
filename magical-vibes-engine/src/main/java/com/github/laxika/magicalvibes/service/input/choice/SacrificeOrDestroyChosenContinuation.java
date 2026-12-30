package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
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
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseCreatureForEachPlayerThenSacrificeNonsharingCreaturesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Permanents chosen to be sacrificed, or kept while the rest are:
 * <ul>
 *   <li>a forced sacrifice ("target player sacrifices N", and "each player sacrifices N", whose chosen permanents are
 *       all sacrificed at once after the last chooser), its count or greatest power recorded;</li>
 *   <li>the creatures kept for Winnowing, each player asked in turn, the picks kept in the context until the rest are
 *       sacrificed;</li>
 *   <li>a resolving effect's sacrifice ransom (CR 118.12a) — or, for its other costs, the permanents returned or
 *       tapped — after which the asking resolution resumes;</li>
 *   <li>the permanents a player sacrifices any number of;</li>
 *   <li>the creatures sacrificed for devour (CR 702.82a), for an "as this enters, sacrifice any number" payoff, or to
 *       let a permanent enter (none declines), after which the paused entry resumes;</li>
 *   <li>an attack's sacrifice cost.</li>
 * </ul>
 * Each changes nothing before it sacrifices: it only reads (power, toughness, the chosen cards) or asks
 * the next chooser with the picks so far kept in the immutable context, then removes the whole batch at once, so a
 * creature's competing death replacements are asked about before anything leaves (CR 616.1) and the answer is
 * applied again once they are chosen. A ransom of returned or tapped permanents kills nothing and isn't asked about.
 *
 * <p>The next chooser's prompt, or the entry going on, ends the answer itself
 * ({@link Epilogue#NONE}); every other one ends with {@link Epilogue#FINISH}. An answer the game state makes illegal
 * (an attack cost paid with a permanent the attacker no longer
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
    private final BattlefieldEntryService battlefieldEntryService;
    private final PreEntryChoiceSupport preEntryChoiceSupport;
    private final ResolutionCostPaymentService resolutionCostPaymentService;
    private final ChooseCreatureForEachPlayerThenSacrificeNonsharingCreaturesEffectHandler winnowingHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ForcedSacrifice.class,
                MultiPermanentChoiceContext.WinnowingChoice.class,
                MultiPermanentChoiceContext.ResolutionCostPayment.class,
                MultiPermanentChoiceContext.SacrificeAnyNumberAndRecordCount.class,
                MultiPermanentChoiceContext.DevourSacrifice.class,
                MultiPermanentChoiceContext.SacrificeAsEntersForCounters.class,
                MultiPermanentChoiceContext.SacrificePermanentsToEnter.class,
                MultiPermanentChoiceContext.SacrificeAttackCost.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        UUID playerId = player.getId();
        switch (context) {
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
            case MultiPermanentChoiceContext.SacrificeAttackCost ignored ->
                    sacrificeAttackCost(gameData, playerId, permanentIds);
            case MultiPermanentChoiceContext.ForcedSacrifice ctx -> forcedSacrifice(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.WinnowingChoice ctx -> {
                winnowingHandler.completeChoice(gameData, permanentIds, ctx);
                yield removeOrphanedAurasUnlessAwaiting(gameData, Epilogue.FINISH);
            }
            case MultiPermanentChoiceContext.ResolutionCostPayment ctx -> {
                // The payer chose the permanents that pay the cost; the asking resolution resumes with the choice to
                // pay made.
                resolutionCostPaymentService.completeMultiPermanentChoice(gameData, playerId, permanentIds, ctx);
                yield Epilogue.FINISH;
            }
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
        return Epilogue.FINISH;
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
                        context.remainingChoosers(), allIds, true,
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

        return Epilogue.FINISH;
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
        return Epilogue.FINISH;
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

        battlefieldEntryService.completeEntryCost(gameData, context.entryRequest(), !permanentIds.isEmpty());

        return unlessAwaiting(gameData, Epilogue.FINISH);
    }
}
