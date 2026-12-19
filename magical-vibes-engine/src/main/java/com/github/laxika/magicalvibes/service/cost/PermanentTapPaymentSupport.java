package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The payment action of the costs paid by tapping permanents, shared by their {@link CostHandler}s and by the tap part
 * of a waterbend or an escalate cost: which permanents the payer could tap, the checks on the permanents named to pay,
 * and tapping the permanents of one payment.
 *
 * <p>A permanent can be tapped for a cost when it is untapped, under the payer's control, allowed to become tapped (not
 * "can't become tapped unless it is attacking") and allowed to be chosen. Tapping another permanent is not a {T} cost
 * of that permanent, so summoning sickness never keeps a creature from paying one (CR 302.6 restricts only a
 * creature's own {T} and {Q} abilities). The permanents of one payment become tapped as one batch
 * ({@link GameData#beginPermanentTapTriggerBatch}), so a "whenever one or more permanents become tapped" ability
 * triggers once for them; each is tapped by the payer.
 */
@Component
public class PermanentTapPaymentSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;

    public PermanentTapPaymentSupport(@Lazy GameQueryService gameQueryService,
                                      @Lazy PredicateEvaluationService predicateEvaluationService,
                                      @Lazy GameLogService gameLogService,
                                      @Lazy AmountEvaluationService amountEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameLogService = gameLogService;
        this.amountEvaluationService = amountEvaluationService;
    }

    /**
     * What a payment does to each permanent it taps beyond tapping it, and how its log line ends: the events a crew,
     * saddle, station or teamwork cost raises, and the reason its line gives.
     */
    public interface TapStep {

        /** The step of a cost that only taps, its line ending as {@link CostContext#endLogLine} ends it. */
        TapStep PLAIN = new TapStep() { };

        /** The step of a waterbend's taps, each paying for one generic mana (CR 701.67a). */
        TapStep WATERBEND = new TapStep() {
            @Override
            public GameLog.Builder endLogLine(CostContext context, Permanent tapped, GameLog.Builder line) {
                return context.purpose() != CostPurpose.ACTIVATION && context.source() != null
                        ? line.text(" as a waterbend cost for ").card(context.source()).text(".")
                        : line.text(" as a waterbend cost.");
            }
        };

        /** Raised for {@code tapped} after it became tapped, before its "becomes tapped" event. */
        default void beforeBecameTapped(Permanent tapped) {
        }

        /** Raised for {@code tapped} after its "becomes tapped" event. */
        default void afterBecameTapped(Permanent tapped) {
        }

        /** Ends the log line "[payer] taps [permanent]". */
        default GameLog.Builder endLogLine(CostContext context, Permanent tapped, GameLog.Builder line) {
            return context.endLogLine(line);
        }
    }

    /**
     * Whether {@code permanent} could become tapped to pay a cost: untapped, able to become tapped now and allowed to
     * be chosen.
     */
    public boolean tappable(GameData gameData, Permanent permanent) {
        return !permanent.isTapped() && !permanent.isTapRestrictedUnlessAttacking()
                && !gameQueryService.cantBeChosen(gameData, permanent);
    }

    /** Whether {@code permanent} matches {@code filter} ({@code null}: any permanent). */
    public boolean matches(GameData gameData, Permanent permanent, PermanentPredicate filter) {
        return filter == null || predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, filter);
    }

    /**
     * The payer's permanents they could tap for the cost, in battlefield order, that {@code fits} accepts, without the
     * cost's source permanent when {@code excludeSource} ("another", or a source that taps for its own {T}).
     */
    public List<Permanent> candidates(CostContext context, Predicate<Permanent> fits, boolean excludeSource) {
        GameData gameData = context.gameData();
        List<Permanent> battlefield = gameData.playerBattlefields.get(context.payerId());
        if (battlefield == null) {
            return List.of();
        }
        UUID sourceId = context.sourcePermanentId();
        return battlefield.stream()
                .filter(permanent -> !excludeSource || sourceId == null || !permanent.getId().equals(sourceId))
                .filter(permanent -> tappable(gameData, permanent))
                .filter(fits)
                .toList();
    }

    /** The ids of {@link #candidates}. */
    public List<UUID> candidateIds(CostContext context, Predicate<Permanent> fits, boolean excludeSource) {
        return candidates(context, fits, excludeSource).stream().map(Permanent::getId).toList();
    }

    /**
     * The permanents {@code permanentIds} named to pay a tap cost, checked before anything is paid (CR 601.2h): each
     * named once, on the battlefield under the payer's control, untapped, able to become tapped, not the source when
     * {@code excludeSource}, accepted by {@code fits} ({@code mismatch} says why not) and allowed to be chosen.
     *
     * @throws IllegalStateException naming what is wrong
     */
    public List<Permanent> chosen(CostContext context, List<UUID> permanentIds, Predicate<Permanent> fits,
                                  boolean excludeSource, String mismatch) {
        GameData gameData = context.gameData();
        Set<UUID> seen = new HashSet<>();
        List<Permanent> chosen = new ArrayList<>();
        for (UUID id : permanentIds) {
            if (!seen.add(id)) {
                throw new IllegalStateException("Duplicate permanents chosen to tap" + forWhat(context));
            }
            chosen.add(checkOne(context, gameData, id, fits, excludeSource, mismatch));
        }
        return chosen;
    }

    /** Checks the one permanent {@code permanentId} as {@link #chosen} checks each. */
    public Permanent checkOne(CostContext context, UUID permanentId, Predicate<Permanent> fits,
                              boolean excludeSource, String mismatch) {
        return checkOne(context, context.gameData(), permanentId, fits, excludeSource, mismatch);
    }

    private Permanent checkOne(CostContext context, GameData gameData, UUID id, Predicate<Permanent> fits,
                               boolean excludeSource, String mismatch) {
        Permanent permanent = id == null ? null : gameQueryService.findPermanentById(gameData, id);
        if (permanent == null) {
            throw new IllegalStateException("Permanent to tap not found on battlefield");
        }
        if (!context.payerId().equals(gameQueryService.findPermanentController(gameData, id))) {
            throw new IllegalStateException(context.purpose() == CostPurpose.SPELL_CAST
                    ? "Can only tap permanents you control" + forWhat(context)
                    : "Must choose a permanent you control");
        }
        if (permanent.isTapped()) {
            throw new IllegalStateException(context.purpose() == CostPurpose.SPELL_CAST
                    ? "Cannot tap an already tapped permanent" + forWhat(context)
                    : "Permanent is already tapped");
        }
        if (permanent.isTapRestrictedUnlessAttacking()) {
            if (context.purpose() == CostPurpose.SPELL_CAST && context.source() != null) {
                throw new GameActionException(GameText.builder().text("Cannot tap ")
                        .ref(FaceDownVisibility.ref(gameData, permanent))
                        .text(" for " + context.source().getName() + " unless it is attacking").build());
            }
            throw new IllegalStateException("Permanent can't become tapped unless it is attacking");
        }
        if (excludeSource && id.equals(context.sourcePermanentId())) {
            throw new IllegalStateException("Cannot tap the source permanent for this cost");
        }
        if (!fits.test(permanent)) {
            throw new IllegalStateException(mismatch);
        }
        if (gameQueryService.cantBeChosen(gameData, permanent)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, permanent), " can't be chosen"));
        }
        return permanent;
    }

    /** The permanents {@code permanentIds} still on the battlefield, in order. */
    public List<Permanent> permanents(GameData gameData, List<UUID> permanentIds) {
        return permanentIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .toList();
    }

    /** " to cast [spell]" for a spell's cost, else nothing: the end of a message about the cost. */
    public static String forWhat(CostContext context) {
        Card source = context.source();
        return context.purpose() == CostPurpose.SPELL_CAST && source != null ? " to cast " + source.getName() : "";
    }

    /**
     * The payer taps {@code permanents} together to pay a cost, each as one batch of taps, each logged; {@code step}
     * adds what the cost does to each beyond tapping it. Returns the permanents tapped, in order.
     */
    public PaidCost tap(CostContext context, List<Permanent> permanents, TapStep step) {
        if (permanents.isEmpty()) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        List<UUID> tapped = new ArrayList<>();
        gameData.beginPermanentTapTriggerBatch();
        try {
            for (Permanent permanent : permanents) {
                if (permanent.isTapped() || !permanent.tap()) {
                    continue;
                }
                step.beforeBecameTapped(permanent);
                gameData.rulesEvents.occur(new TapEvent.BecameTapped(permanent, context.payerId(), false));
                step.afterBecameTapped(permanent);
                tapped.add(permanent.getId());
                if (gameLogService != null) {
                    gameLogService.append(gameData, step.endLogLine(context, permanent, GameLog.builder()
                            .text(context.payer().getUsername() + " taps ").card(permanent.getCard())).build());
                }
            }
        } finally {
            gameData.endPermanentTapTriggerBatch();
        }
        return new PaidCost(List.of(), tapped, null);
    }

    /**
     * How many permanents a tap cost of {@code count} taps: a fixed number, or the X announced ("tap X untapped
     * Knights you control"); another amount is read from the source permanent and its controller.
     */
    public int count(CostContext context, DynamicAmount count, int xValue) {
        if (count instanceof Fixed fixed) {
            return fixed.value();
        }
        if (count instanceof XValue) {
            return xValue;
        }
        GameData gameData = context.gameData();
        UUID sourceId = context.sourcePermanentId();
        Permanent source = sourceId == null ? null : gameQueryService.findPermanentById(gameData, sourceId);
        UUID controllerId = sourceId == null ? null : gameQueryService.findPermanentController(gameData, sourceId);
        return amountEvaluationService.evaluate(gameData, count, new AmountContext(controllerId, source, null, xValue,
                0));
    }
}
