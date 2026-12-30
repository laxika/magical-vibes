package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Pays {@link ExilePermanentCost}: exile a matching permanent the payer controls ("exile a creature you control"), not
 * the ability's source when the cost says "another". A spell's exile is linked to the spell's card, so a permanent
 * spell's "until this leaves the battlefield" or "cards exiled with it" finds it (Fear of Abduction); an activation's is
 * linked to its source when the cost tracks it. The payment's card is the exiled permanent as it last existed, for the
 * spell's effects to read (Soul Exchange, CR 608.2h), and its mana value is the X when the cost tracks it.
 */
@Component
public class ExilePermanentCostHandler implements ChosenPermanentsCostHandler<ExilePermanentCost> {

    private final PermanentMovePaymentSupport support;
    private final GameQueryService gameQueryService;

    public ExilePermanentCostHandler(PermanentMovePaymentSupport support, @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<ExilePermanentCost> costType() {
        return ExilePermanentCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.MOVES;
    }

    @Override
    public int count(CostContext context, ExilePermanentCost cost, int xValue) {
        return 1;
    }

    private Predicate<Permanent> fits(CostContext context, ExilePermanentCost cost) {
        return support.choosable(context, cost.filter(), cost.excludeSource());
    }

    @Override
    public boolean canPay(CostContext context, ExilePermanentCost cost, int xValue) {
        return !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, ExilePermanentCost cost, int xValue) {
        return CostObjects.permanents(support.candidateIds(context, cost.filter(), cost.excludeSource(), false));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ExilePermanentCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue), cost.description(), "to exile"));
    }

    @Override
    public Optional<GameText> check(CostContext context, ExilePermanentCost cost, int xValue, CostObjects objects) {
        if (objects.permanentIds().size() != 1) {
            return Optional.of(GameText.plain("Must exile " + cost.description()
                    + PermanentTapPaymentSupport.forWhat(context)));
        }
        return support.check(context, objects.permanentIds(), false, fits(context, cost),
                "Must exile a permanent matching: " + cost.description());
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, ExilePermanentCost cost, int xValue, List<UUID> chosenSoFar,
                                        Permanent chosen) {
        if (chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Permanent was already chosen for this cost"));
        }
        return support.checkOne(context, chosen.getId(), false, fits(context, cost),
                "Must exile a permanent matching: " + cost.description());
    }

    @Override
    public PaidCost pay(CostContext context, ExilePermanentCost cost, int xValue, CostObjects objects) {
        List<Permanent> permanents = support.permanents(context.gameData(), objects.permanentIds());
        Integer manaValue = cost.trackExiledManaValue() && !permanents.isEmpty()
                ? gameQueryService.getPermanentManaValue(context.gameData(), permanents.getFirst()) : null;
        return support.move(context, permanents, PermanentMovePaymentSupport.MoveTo.EXILE,
                exiledWithId(context, cost)).withXValue(manaValue);
    }

    /** What the exiled card is linked to: the spell's card, or the activation's source when the cost tracks it. */
    private static UUID exiledWithId(CostContext context, ExilePermanentCost cost) {
        return switch (context.purpose()) {
            case SPELL_CAST -> context.source() == null ? null : context.source().getId();
            case ACTIVATION, SPECIAL_ACTION -> cost.trackWithSource() ? context.sourcePermanentId() : null;
            case RESOLUTION -> null;
        };
    }

    @Override
    public String cannotPayMessage(CostContext context, ExilePermanentCost cost, int xValue) {
        return "No permanent to exile matching: " + cost.description();
    }

    @Override
    public String prompt(ExilePermanentCost cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose a permanent to exile (" + cost.description() + ").";
    }
}
