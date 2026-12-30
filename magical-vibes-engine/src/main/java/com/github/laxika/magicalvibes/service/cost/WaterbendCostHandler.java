package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.BendingType;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * Pays {@link WaterbendCost}: its payer taps any number of their untapped artifacts and creatures, each paying for one
 * generic mana of it (CR 701.67a), and has waterbent however the cost was paid (CR 701.67c). The generic mana the taps
 * don't pay is part of the mana cost of what is paid for, so its caller pays it, with the rest of that mana and the
 * mana it may spend on it; {@link #taps} says how many taps leave mana that can be paid. The source of an ability that
 * has {T} in its cost can't be tapped for its waterbend too.
 */
@Component
public class WaterbendCostHandler implements CostHandler<WaterbendCost> {

    private static final PermanentAnyOfPredicate ARTIFACT_OR_CREATURE = new PermanentAnyOfPredicate(List.of(
            new PermanentIsArtifactPredicate(), new PermanentIsCreaturePredicate()));

    private static final PermanentTapPaymentSupport.TapStep TAP = new PermanentTapPaymentSupport.TapStep() {
        @Override
        public GameLog.Builder endLogLine(CostContext context, Permanent tapped, GameLog.Builder line) {
            return context.purpose() != CostPurpose.ACTIVATION && context.source() != null
                    ? line.text(" as a waterbend cost for ").card(context.source()).text(".")
                    : line.text(" as a waterbend cost.");
        }
    };

    private final PermanentTapPaymentSupport support;

    public WaterbendCostHandler(PermanentTapPaymentSupport support) {
        this.support = support;
    }

    /**
     * How many of {@code candidates}, the permanents that could be tapped, a payer may tap: from {@code least}, below
     * which their mana can't pay the rest, to {@code most}, above which a tap would have no generic mana to pay.
     */
    public record Taps(List<UUID> candidates, int least, int most) {

        /** Whether the payer has no choice which to tap: none may be, or every one must. */
        public boolean forced() {
            return most == 0 || least == candidates.size();
        }

        /** An answer with as few permanents as pay the cost. */
        public List<UUID> fewest() {
            return List.copyOf(candidates.subList(0, least));
        }
    }

    @Override
    public Class<WaterbendCost> costType() {
        return WaterbendCost.class;
    }

    private Predicate<Permanent> fits(CostContext context) {
        return permanent -> support.matches(context.gameData(), permanent, ARTIFACT_OR_CREATURE);
    }

    /** Taps are never needed as far as this cost knows; whether the mana can be paid is its caller's to ask. */
    @Override
    public boolean canPay(CostContext context, WaterbendCost cost, int xValue) {
        return true;
    }

    @Override
    public CostObjects candidates(CostContext context, WaterbendCost cost, int xValue) {
        return CostObjects.permanents(support.candidateIds(context, fits(context), context.sourceTapsToo()));
    }

    /** The most permanents that could be tapped for {@code cost}, whatever mana is left to pay. */
    public int mostTaps(CostContext context, WaterbendCost cost, int xValue) {
        return Math.min(cost.effectiveAmount(xValue), candidates(context, cost, xValue).permanentIds().size());
    }

    /**
     * The numbers of permanents the payer may tap for {@code cost}, {@code restPayable} saying whether the mana cost
     * can be paid with that many of its generic mana paid by taps; empty when no number does.
     */
    public Optional<Taps> taps(CostContext context, WaterbendCost cost, int xValue, IntPredicate restPayable) {
        List<UUID> candidates = candidates(context, cost, xValue).permanentIds();
        int limit = Math.min(cost.effectiveAmount(xValue), candidates.size());
        int least = 0;
        while (least <= limit && !restPayable.test(least)) {
            least++;
        }
        if (least > limit) {
            return Optional.empty();
        }
        int most = limit;
        while (!restPayable.test(most)) {
            most--;
        }
        return Optional.of(new Taps(candidates, least, most));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, WaterbendCost cost, int xValue) {
        int amount = cost.effectiveAmount(xValue);
        return Optional.of(CostQuestion.between(0, mostTaps(context, cost, xValue), candidates(context, cost, xValue),
                "untapped artifacts and creatures", "to tap, each paying for {1} of waterbend {" + amount + "},"));
    }

    @Override
    public Optional<GameText> check(CostContext context, WaterbendCost cost, int xValue, CostObjects objects) {
        int amount = cost.effectiveAmount(xValue);
        if (objects.permanentIds().size() > amount) {
            return Optional.of(GameText.plain("Cannot tap more than " + amount
                    + " permanents for the waterbend cost" + PermanentTapPaymentSupport.forWhat(context)));
        }
        return support.check(context, objects.permanentIds(), fits(context), context.sourceTapsToo(),
                "Waterbend can tap only artifacts or creatures");
    }

    @Override
    public PaidCost pay(CostContext context, WaterbendCost cost, int xValue, CostObjects objects) {
        PaidCost paid = support.tap(context, support.permanents(context.gameData(), objects.permanentIds()), TAP);
        ActionEvents.bent(context.gameData(), context.payerId(), BendingType.WATERBEND);
        return paid;
    }
}
