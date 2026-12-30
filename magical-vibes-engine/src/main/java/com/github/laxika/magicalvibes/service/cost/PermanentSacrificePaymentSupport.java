package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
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
import java.util.function.Supplier;

/**
 * The payment action of the costs paid by sacrificing permanents, shared by their {@link CostHandler}s: which
 * permanents the payer could sacrifice, the checks on a permanent a spell names for its cost, and sacrificing the
 * permanents of one payment.
 *
 * <p>The permanents of one payment are sacrificed together, as one departure batch through {@link DepartureService}
 * (CR 701.21a): one "sacrifices one or more permanents" event, each one's dies triggers seeing the others leave too
 * (CR 603.2c, 603.10a), and a death replacement asked before the payment applied as it leaves (CR 616.1; asking first
 * is the caller's). {@link #together} makes the separate sacrifice costs of one spell one such event. A sacrifice paid
 * for a spell or an activated ability is the player's own action, never caused by a spell or ability that happens to
 * be resolving meanwhile (a mana ability activated while an opponent's "unless" cost is paid: Sacred Ground); one a
 * resolving effect asks for is caused by that effect, and is recorded on its sacrifice step (CR 608.2h).
 */
@Component
public class PermanentSacrificePaymentSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final DepartureService departureService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;
    @Autowired
    @Lazy
    private SubjectResolutionService subjectResolutionService;

    public PermanentSacrificePaymentSupport(@Lazy GameQueryService gameQueryService,
                                            @Lazy PredicateEvaluationService predicateEvaluationService,
                                            @Lazy DepartureService departureService,
                                            @Lazy PermanentRemovalService permanentRemovalService,
                                            @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.departureService = departureService;
        this.permanentRemovalService = permanentRemovalService;
        this.gameLogService = gameLogService;
    }

    /**
     * The payer's permanents matching {@code filter} ({@code null}: any) that they could choose to sacrifice for the
     * cost, in battlefield order, without the cost's source permanent when {@code excludeSource} ("another"). For a
     * spell or an activated ability that leaves out every permanent that a cost prohibition or "can't be sacrificed"
     * keeps or that can't be chosen; for a special action the prohibitions don't count, as they name only spells and
     * abilities; for a resolving effect's cost it is the payer's permanents its controller's effects could make them
     * sacrifice (Sigarda, Host of Herons), the filter judged from the resolving entry (CR 608.2d, 701.21a).
     *
     * <p>A permanent another cost of the same payment takes ({@link CostContext#taken}) isn't among them.
     */
    public List<Permanent> candidates(CostContext context, PermanentPredicate filter, boolean excludeSource) {
        GameData gameData = context.gameData();
        List<Permanent> battlefield = gameData.playerBattlefields.get(context.payerId());
        if (battlefield == null) {
            return List.of();
        }
        if (context.purpose() == CostPurpose.RESOLUTION) {
            return resolutionCandidates(context, battlefield, filter, excludeSource);
        }
        UUID sourceId = context.sourcePermanentId();
        return battlefield.stream()
                .filter(permanent -> !context.taken().contains(permanent.getId()))
                .filter(permanent -> !excludeSource || sourceId == null || !permanent.getId().equals(sourceId))
                .filter(permanent -> filter == null || matches(context, permanent, filter))
                .filter(permanent -> context.purpose() == CostPurpose.SPECIAL_ACTION
                        ? canSacrifice(context, permanent) && !gameQueryService.cantBeChosen(gameData, permanent)
                        : gameQueryService.canChooseToSacrificeForCosts(gameData, permanent, filter))
                .toList();
    }

    /**
     * Whether {@code permanent} could be sacrificed for the cost: for a special action whenever it isn't one that can't
     * be sacrificed, as "players can't sacrifice creatures to cast spells or activate abilities" doesn't name it.
     */
    public boolean canSacrifice(CostContext context, Permanent permanent) {
        return context.purpose() == CostPurpose.SPECIAL_ACTION
                ? !gameQueryService.cantBeSacrificed(context.gameData(), permanent)
                : gameQueryService.canSacrificePermanentForCosts(context.gameData(), permanent);
    }

    /**
     * Whether {@code permanent} matches {@code filter} as the cost reads it: from the activated ability's source
     * or the permanent turned face up ("another", "this creature"), plainly for a spell's cost.
     */
    public boolean matches(CostContext context, Permanent permanent, PermanentPredicate filter) {
        GameData gameData = context.gameData();
        if (!context.judgedFromSourcePermanent()) {
            return predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter);
        }
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        FilterContext filterContext = FilterContext.of(gameData).withSourcePermanentId(context.sourcePermanentId());
        if (source != null) {
            filterContext = filterContext.withSourceCardId(source.getOriginalCard().getId());
        }
        return predicateEvaluationService.matchesPermanentPredicate(permanent, filter, filterContext);
    }

    /**
     * Why the permanent {@code permanentId} a spell names can't be sacrificed for one of its costs, asked before
     * anything is paid (CR 601.2h), empty when it can: on the battlefield under the caster's control, of the kind
     * {@code typeCheck} accepts ({@code description} names it), allowed to be sacrificed to cast it and allowed to be
     * chosen.
     */
    public static Optional<GameText> checkChosenForSpell(GameData gameData, GameQueryService gameQueryService, Player player,
                                                              Card spell, UUID permanentId, String description,
                                                              Predicate<Permanent> typeCheck) {
        if (permanentId == null) {
            return Optional.of(GameText.plain("Must sacrifice " + description + " to cast " + spell.getName()));
        }
        Permanent toSacrifice = gameQueryService.findPermanentById(gameData, permanentId);
        if (toSacrifice == null) {
            return Optional.of(GameText.plain("Sacrifice target not found on battlefield"));
        }
        if (!player.getId().equals(gameQueryService.findPermanentController(gameData, permanentId))) {
            return Optional.of(GameText.plain("Can only sacrifice permanents you control"));
        }
        if (!typeCheck.test(toSacrifice)) {
            return Optional.of(GameText.plain("Sacrifice target must be " + description));
        }
        if (!gameQueryService.canSacrificePermanentForCosts(gameData, toSacrifice)) {
            if (gameQueryService.isCreature(gameData, toSacrifice)
                    && !gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
                return Optional.of(GameText.plain("Players can't sacrifice creatures to cast " + spell.getName()));
            }
            return Optional.of(GameText.plain("Players can't sacrifice nonland permanents to cast " + spell.getName()));
        }
        if (gameQueryService.cantBeChosen(gameData, toSacrifice)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, toSacrifice), " can't be chosen"));
        }
        return Optional.empty();
    }

    /** {@code permanent} as it is now, for the payment to remember once it is gone (CR 608.2h). */
    public SacrificedPermanent snapshot(GameData gameData, Permanent permanent) {
        Permanent permanentSnapshot = new Permanent(permanent);
        // Its subtypes as they were when it was sacrificed, including ones a permanent that may leave first granted.
        permanentSnapshot.setLastKnownSubtypes(Set.copyOf(gameQueryService.getEffectiveSubtypes(gameData, permanent)));
        return new SacrificedPermanent(permanentRemovalService.snapshotEffectivePermanentCard(gameData, permanent), permanentSnapshot,
                gameQueryService.getPermanentManaValue(gameData, permanent),
                gameQueryService.getEffectivePower(gameData, permanent),
                gameQueryService.getEffectiveToughness(gameData, permanent));
    }

    /**
     * The payer sacrifices {@code permanents} together to pay a cost, and each that leaves is logged. Returns what
     * left ({@link PaidCost#cards} and {@link PaidCost#permanentIds}) and every permanent as it was before
     * ({@link PaidCost#sacrificed}).
     */
    public PaidCost sacrifice(CostContext context, List<Permanent> permanents) {
        return sacrifice(context, permanents, Set.of());
    }

    /**
     * As {@link #sacrifice(CostContext, List)}, without logging the permanents {@code unlogged} names (an activated
     * ability's own source, which its activation's line names).
     */
    public PaidCost sacrifice(CostContext context, List<Permanent> permanents, Set<UUID> unlogged) {
        List<Permanent> distinct = List.copyOf(new LinkedHashSet<>(permanents));
        if (distinct.isEmpty()) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        List<SacrificedPermanent> before = distinct.stream().map(permanent -> snapshot(gameData, permanent)).toList();
        List<Card> cards = new ArrayList<>();
        List<UUID> left = new ArrayList<>();
        boolean asCost = context.purpose() != CostPurpose.RESOLUTION;
        boolean previousAsCost = gameData.movingPermanentsAsCost;
        UUID previousResolvingController = gameData.currentlyResolvingControllerId;
        Card previousSpell = context.purpose() == CostPurpose.SPELL_CAST
                // "When you sacrifice this while casting a spell with emerge" (Foul Emissary) reads the spell.
                ? gameData.rulesEvents.setCastingSpell(context.source()) : null;
        if (asCost) {
            gameData.movingPermanentsAsCost = true;
            gameData.currentlyResolvingControllerId = null;
        }
        permanentRemovalService.beginPermanentLeaveBatch(gameData);
        gameData.simultaneousSacrificeDepth++;
        try {
            DepartureService.Outcome.Done done = departureService.departNow(gameData,
                    DepartureBatch.of(distinct.stream().map(p -> DepartureIntent.sacrifice(p.getId())).toList()),
                    DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                        if (leftFor == null) {
                            return;
                        }
                        Card card = before.get(indexOf(distinct, permanent)).card();
                        cards.add(card);
                        left.add(permanent.getId());
                        if (!unlogged.contains(permanent.getId())) {
                            log(context, permanent);
                        }
                        ActionEvents.sacrificed(gameData, context.payerId(), card);
                    }));
            if (context.purpose() == CostPurpose.RESOLUTION) {
                DestructionSupport.recordOnSacrificeStep(gameData, done.results());
            }
        } finally {
            if (--gameData.simultaneousSacrificeDepth == 0) {
                gameData.sacrificeBoonBatchPlayerIds.clear();
            }
            permanentRemovalService.endPermanentLeaveBatch(gameData);
            if (asCost) {
                gameData.movingPermanentsAsCost = previousAsCost;
                gameData.currentlyResolvingControllerId = previousResolvingController;
            }
            if (context.purpose() == CostPurpose.SPELL_CAST) {
                gameData.rulesEvents.restoreCastingSpell(previousSpell);
            }
        }
        return new PaidCost(cards, left, null, before);
    }

    /**
     * Runs {@code payments}, the separate sacrifice costs of one spell, as one event: the player sacrifices one or more
     * permanents once, and the permanents leave the battlefield as one batch (CR 603.2c, 603.10a).
     */
    public <T> T together(GameData gameData, Supplier<T> payments) {
        permanentRemovalService.beginPermanentLeaveBatch(gameData);
        gameData.simultaneousSacrificeDepth++;
        try {
            return payments.get();
        } finally {
            if (--gameData.simultaneousSacrificeDepth == 0) {
                gameData.sacrificeBoonBatchPlayerIds.clear();
            }
            permanentRemovalService.endPermanentLeaveBatch(gameData);
        }
    }

    private static int indexOf(List<Permanent> permanents, Permanent permanent) {
        for (int i = 0; i < permanents.size(); i++) {
            if (permanents.get(i).getId().equals(permanent.getId())) {
                return i;
            }
        }
        throw new IllegalStateException("A permanent left that wasn't sacrificed for the cost");
    }

    /** "P sacrifices X for S." for a spell's cost, "P sacrifices X." otherwise. */
    private void log(CostContext context, Permanent permanent) {
        GameData gameData = context.gameData();
        String name = context.payer().getUsername() != null ? context.payer().getUsername()
                : gameData.playerIdToName.get(context.payerId());
        if (context.purpose() == CostPurpose.SPELL_CAST && context.source() != null) {
            gameLogService.append(gameData, GameLog.builder()
                    .text(name + " sacrifices ")
                    .card(permanent.getCard())
                    .text(" for ")
                    .card(context.source())
                    .text(".")
                    .build());
        } else {
            gameLogService.append(gameData, GameLog.playerSacrifices(name, permanent.getCard()));
        }
    }

    private List<Permanent> resolutionCandidates(CostContext context, List<Permanent> battlefield,
                                                 PermanentPredicate filter, boolean excludeSource) {
        GameData gameData = context.gameData();
        StackEntry entry = context.entry();
        if (entry != null && !gameQueryService.canEffectCauseSacrifice(gameData, context.payerId(),
                entry.getControllerId())) {
            return List.of();
        }
        FilterContext filterContext = resolutionFilterContext(gameData, entry);
        UUID sourceId = entry == null ? null : entry.getSourcePermanentId();
        // "A permanent that shares a card type with it": the subjects a filter names are read as the cost is paid.
        PermanentPredicate bound = entry == null || subjectResolutionService == null || filter == null ? filter
                : subjectResolutionService.bindPermanentSubjects(gameData, entry, null, filter);
        return battlefield.stream()
                .filter(permanent -> !excludeSource || sourceId == null || !permanent.getId().equals(sourceId))
                .filter(permanent -> bound == null || (filterContext == null
                        ? predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, bound)
                        : predicateEvaluationService.matchesPermanentPredicate(permanent, bound, filterContext)))
                .filter(permanent -> !gameQueryService.cantBeChosenToSacrifice(gameData, permanent, bound))
                .filter(permanent -> !gameQueryService.isProtectedFromSacrificeBy(gameData, permanent, entry))
                .toList();
    }

    /**
     * The filter context of a resolving entry's source, or {@code null} without an entry; it names the card of the
     * permanent the entry targets, so "another" than that one can be judged, and carries the source as it last
     * existed, so an Aura that left still names the creature it enchanted (CR 608.2h).
     */
    private FilterContext resolutionFilterContext(GameData gameData, StackEntry entry) {
        if (entry == null) {
            return null;
        }
        Permanent target = entry.getTargetId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getTargetId());
        return FilterContext.of(gameData)
                .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId())
                .withSourceControllerId(entry.getControllerId())
                .withSourcePermanentId(entry.getSourcePermanentId())
                .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot())
                .withTargetCardId(target == null ? null : target.getOriginalCard().getId());
    }
}
