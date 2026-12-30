package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The payment action of the costs that move permanents off the battlefield other than by sacrificing them (to their
 * owner's hand, to exile, to the bottom of their owner's library) or unattach an Equipment, shared by their {@link CostHandler}s and by the
 * casting costs that return permanents: which permanents the payer could choose, the checks on the permanents named to
 * pay, and moving the permanents of one payment.
 *
 * <p>The permanents of one payment leave the battlefield as one event (a {@link DepartureBatch}):
 * each one's leave abilities see the others leave, and a "whenever one or more ... leave the battlefield" ability
 * triggers once (CR 603.2c, 603.10a). The departure applies its own
 * replacements (an exile instead of the move); none of these moves asks a question before it is made.
 */
@Component
public class PermanentMovePaymentSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final GameLogService gameLogService;
    @Autowired
    @Lazy
    private EquipSupport equipSupport;
    @Autowired
    @Lazy
    private DurationClock durationClock;

    public PermanentMovePaymentSupport(@Lazy GameQueryService gameQueryService,
                                       @Lazy PredicateEvaluationService predicateEvaluationService,
                                       @Lazy PermanentRemovalService permanentRemovalService,
                                       @Lazy DepartureService departureService,
                                       @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.permanentRemovalService = permanentRemovalService;
        this.departureService = departureService;
        this.gameLogService = gameLogService;
    }

    /** Where a payment moves its permanents. */
    public enum MoveTo {

        /** To their owner's hand ("return ... to its owner's hand"). */
        HAND(" returns ", " to its owner's hand"),

        /** To exile. */
        EXILE(" exiles ", ""),

        /** To the bottom of their owner's library. */
        LIBRARY_BOTTOM(" puts ", " on the bottom of its owner's library");

        private final String verb;
        private final String where;

        MoveTo(String verb, String where) {
            this.verb = verb;
            this.where = where;
        }

        private Destination destination(UUID exiledWithId) {
            return switch (this) {
                case HAND -> Destination.hand();
                case EXILE -> Destination.exiledWith(exiledWithId);
                case LIBRARY_BOTTOM -> Destination.libraryBottom();
            };
        }
    }

    /**
     * The permanents the payer could choose for a cost, in battlefield order: their own, or any player's when
     * {@code anyController}; matching {@code filter} ({@code null}: any) as {@link #matches} reads it; not the cost's
     * source permanent when {@code excludeSource}; never one that can't be chosen, nor one another cost of the
     * same payment takes ({@link CostContext#taken}).
     */
    public List<Permanent> candidates(CostContext context, PermanentPredicate filter, boolean excludeSource,
                                      boolean anyController) {
        GameData gameData = context.gameData();
        List<Permanent> permanents = new ArrayList<>();
        if (anyController) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                permanents.addAll(gameData.playerBattlefields.getOrDefault(playerId, List.of()));
            }
            gameData.playerBattlefields.forEach((playerId, battlefield) -> {
                if (!gameData.orderedPlayerIds.contains(playerId)) {
                    permanents.addAll(battlefield);
                }
            });
        } else {
            permanents.addAll(gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()));
        }
        return permanents.stream().filter(choosable(context, filter, excludeSource)).toList();
    }

    /**
     * Whether a permanent could be chosen for a cost, wherever it is: matching {@code filter} ({@code null}: any) as
     * {@link #matches} reads it, not the cost's source permanent when {@code excludeSource}, and allowed to be chosen.
     */
    public Predicate<Permanent> choosable(CostContext context, PermanentPredicate filter, boolean excludeSource) {
        GameData gameData = context.gameData();
        UUID sourceId = excludedSourceId(context);
        return permanent -> (!excludeSource || sourceId == null || !permanent.getId().equals(sourceId))
                && !context.taken().contains(permanent.getId())
                && (filter == null || matches(context, permanent, filter))
                && !gameQueryService.cantBeChosen(gameData, permanent);
    }

    /** The ids of {@link #candidates}. */
    public List<UUID> candidateIds(CostContext context, PermanentPredicate filter, boolean excludeSource,
                                   boolean anyController) {
        return candidates(context, filter, excludeSource, anyController).stream().map(Permanent::getId).toList();
    }

    /**
     * Whether {@code permanent} matches {@code filter} as the cost reads it: from the resolving entry for a resolution
     * cost ("another" than its source or target), from the ability's source for an activation, from the permanent
     * turned face up for a special action, and from no source for a spell's cost.
     */
    public boolean matches(CostContext context, Permanent permanent, PermanentPredicate filter) {
        GameData gameData = context.gameData();
        FilterContext filterContext = filterContext(context);
        return filterContext == null
                ? predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter)
                : predicateEvaluationService.matchesPermanentPredicate(permanent, filter, filterContext);
    }

    /**
     * Why the permanents {@code permanentIds} named to pay a cost can't, asked before anything is paid (CR 601.2h),
     * empty when they can: each is named once, on the battlefield, under the payer's control unless
     * {@code anyController}, allowed to be chosen, and accepted by {@code fits} ({@code mismatch} says why not).
     */
    public Optional<GameText> check(CostContext context, List<UUID> permanentIds, boolean anyController,
                                               Predicate<Permanent> fits, String mismatch) {
        if (new LinkedHashSet<>(permanentIds).size() != permanentIds.size()) {
            return Optional.of(GameText.plain("Duplicate permanents chosen" + PermanentTapPaymentSupport.forWhat(context)));
        }
        for (UUID permanentId : permanentIds) {
            Optional<GameText> refusal = checkOne(context, permanentId, anyController, fits, mismatch);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    /**
     * Why the one permanent {@code permanentId} can't be chosen to pay a cost, as {@link #check} asks of each.
     */
    public Optional<GameText> checkOne(CostContext context, UUID permanentId, boolean anyController,
                                            Predicate<Permanent> fits, String mismatch) {
        GameData gameData = context.gameData();
        Permanent permanent = permanentId == null ? null : gameQueryService.findPermanentById(gameData, permanentId);
        if (permanent == null) {
            return Optional.of(GameText.plain("Chosen permanent not found on battlefield"));
        }
        if (!anyController && !context.payerId().equals(
                gameQueryService.findPermanentController(gameData, permanentId))) {
            return Optional.of(GameText.plain("Can only choose permanents you control"
                    + PermanentTapPaymentSupport.forWhat(context)));
        }
        if (gameQueryService.cantBeChosen(gameData, permanent)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, permanent), " can't be chosen"));
        }
        if (!fits.test(permanent)) {
            return Optional.of(GameText.plain(mismatch));
        }
        return Optional.empty();
    }

    /** The permanents {@code permanentIds} names that are on the battlefield, in that order. */
    public List<Permanent> permanents(GameData gameData, List<UUID> permanentIds) {
        return permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    /**
     * The payer moves {@code permanents} to {@code moveTo} together, an exile linked to {@code exiledWithId}
     * ("cards exiled with [it]", "until [it] leaves"; {@code null}: none), and each that leaves is logged unless
     * {@code unlogged} names it (an activated ability's own source, which its activation's line names). Returns the
     * cards that left, each as it last existed on the battlefield (CR 608.2h), and their permanents' ids.
     */
    public PaidCost move(CostContext context, List<Permanent> permanents, MoveTo moveTo,
                         UUID exiledWithId, Set<UUID> unlogged) {
        return context.purpose() == CostPurpose.RESOLUTION
                ? moveTogether(context, permanents, moveTo, exiledWithId, unlogged)
                : context.gameData().payWithPermanents(
                        () -> moveTogether(context, permanents, moveTo, exiledWithId, unlogged));
    }

    private PaidCost moveTogether(CostContext context, List<Permanent> permanents, MoveTo moveTo,
                                  UUID exiledWithId, Set<UUID> unlogged) {
        List<Permanent> distinct = List.copyOf(new LinkedHashSet<>(permanents));
        if (distinct.isEmpty()) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        List<Card> before = distinct.stream()
                .map(permanent -> permanentRemovalService.snapshotEffectivePermanentCard(gameData, permanent))
                .toList();
        List<Card> cards = new ArrayList<>();
        List<UUID> moved = new ArrayList<>();
        // Wherever a replacement sends one of them, it left, so it was paid with.
        departureService.departNow(gameData, DepartureBatch.moving(distinct, moveTo.destination(exiledWithId)),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor == null) {
                        return;
                    }
                    cards.add(before.get(distinct.indexOf(permanent)));
                    moved.add(permanent.getId());
                    if (!unlogged.contains(permanent.getId())) {
                        log(context, permanent, moveTo);
                    }
                }));
        if (!moved.isEmpty() && context.purpose() == CostPurpose.RESOLUTION) {
            // An Aura left attached to nothing by a resolution's payment goes before the resolution goes on.
            permanentRemovalService.removeOrphanedAuras(gameData);
        }
        return new PaidCost(cards, moved, null);
    }

    /**
     * The payer unattaches {@code equipment} from what it is attached to, logged unless {@code logged} is false (an
     * activation's line names its granting Equipment): its "for as long as it remains attached" effects end, and its
     * "when this becomes unattached" abilities trigger. Returns the Equipment's card and id, and its mana value as the X
     * (Sunforger's "with mana value X or less").
     */
    public PaidCost unattach(CostContext context, Permanent equipment, boolean logged) {
        GameData gameData = context.gameData();
        UUID oldAttachedTo = equipment.getAttachedTo();
        if (oldAttachedTo == null) {
            return PaidCost.NOTHING;
        }
        int manaValue = gameQueryService.getPermanentManaValue(gameData, equipment);
        equipment.setAttachedTo(null);
        durationClock.sourceUnattached(gameData, equipment.getId());
        equipSupport.applySacrificeOnUnattachIfNeeded(gameData, equipment, oldAttachedTo, null);
        if (logged && gameLogService != null) {
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(payerName(context) + " unattaches ").card(equipment.getCard())).build());
        }
        return new PaidCost(List.of(equipment.getCard()), List.of(equipment.getId()), manaValue);
    }

    /** {@link #move} that logs every permanent. */
    public PaidCost move(CostContext context, List<Permanent> permanents, MoveTo moveTo,
                         UUID exiledWithId) {
        return move(context, permanents, moveTo, exiledWithId, Set.of());
    }

    /** "P returns X to its owner's hand to cast S.", "P exiles X as an activation cost.", and so on. */
    private void log(CostContext context, Permanent permanent, MoveTo moveTo) {
        if (gameLogService == null) {
            return;
        }
        GameLog.Builder line = GameLog.builder().text(payerName(context) + moveTo.verb).card(permanent.getCard())
                .text(moveTo.where);
        gameLogService.append(context.gameData(), context.endLogLine(line).build());
    }

    /** The paying player's name, for a payment's log line. */
    public static String payerName(CostContext context) {
        return context.payer().getUsername() != null ? context.payer().getUsername()
                : context.gameData().playerIdToName.get(context.payerId());
    }

    /** The permanent "another" leaves out: the resolving entry's source, or the activated ability's. */
    private static UUID excludedSourceId(CostContext context) {
        StackEntry entry = context.entry();
        return entry != null ? entry.getSourcePermanentId() : context.sourcePermanentId();
    }

    /**
     * The context a cost's filter is read in: the resolving entry's, naming the permanent it targets and its source as
     * it last existed (CR 608.2h); the activated ability's source; or {@code null} for a plain reading.
     */
    private FilterContext filterContext(CostContext context) {
        GameData gameData = context.gameData();
        StackEntry entry = context.entry();
        if (entry != null) {
            Permanent target = entry.getTargetId() == null ? null
                    : gameQueryService.findPermanentById(gameData, entry.getTargetId());
            return FilterContext.of(gameData)
                    .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId())
                    .withSourceControllerId(entry.getControllerId())
                    .withSourcePermanentId(entry.getSourcePermanentId())
                    .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot())
                    .withTargetCardId(target == null ? null : target.getOriginalCard().getId());
        }
        if (context.judgedFromSourcePermanent()) {
            Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
            FilterContext filterContext = FilterContext.of(gameData)
                    .withSourcePermanentId(context.sourcePermanentId())
                    .withSourceControllerId(context.payerId());
            return source == null ? filterContext : filterContext.withSourceCardId(source.getOriginalCard().getId());
        }
        return null;
    }
}
