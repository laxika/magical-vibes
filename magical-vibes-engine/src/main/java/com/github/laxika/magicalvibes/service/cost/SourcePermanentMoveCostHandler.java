package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A {@link CostHandler} of an activated ability's cost that moves the ability's own source permanent off the
 * battlefield ({@link CostContext#sourcePermanentId}): it can be paid while the source is still that object on the
 * battlefield (CR 400.7), and the move goes through {@link PermanentMovePaymentSupport#move}, unlogged since the
 * activation's line names the source.
 *
 * @param <C> the cost record this handler pays
 */
public abstract class SourcePermanentMoveCostHandler<C extends CostEffect> implements CostHandler<C> {

    private final PermanentMovePaymentSupport support;
    private final GameQueryService gameQueryService;
    private final PermanentMovePaymentSupport.MoveTo destination;

    protected SourcePermanentMoveCostHandler(PermanentMovePaymentSupport support, GameQueryService gameQueryService,
                                             PermanentMovePaymentSupport.MoveTo destination) {
        this.support = support;
        this.gameQueryService = gameQueryService;
        this.destination = destination;
    }

    /** What the exiled source is linked to, or {@code null}; only an exile reads it. */
    protected UUID exiledWithId(CostContext context, C cost) {
        return null;
    }

    @Override
    public boolean canPay(CostContext context, C cost, int xValue) {
        return source(context) != null;
    }

    @Override
    public CostObjects candidates(CostContext context, C cost, int xValue) {
        Permanent source = source(context);
        return source == null ? CostObjects.NONE : CostObjects.permanents(List.of(source.getId()));
    }

    @Override
    public Optional<GameText> check(CostContext context, C cost, int xValue, CostObjects objects) {
        Permanent source = source(context);
        if (source == null) {
            return Optional.of(GameText.plain("This permanent is no longer on the battlefield"));
        }
        if (!objects.permanentIds().isEmpty() && !objects.permanentIds().equals(List.of(source.getId()))) {
            return Optional.of(GameText.plain("Only this permanent pays its own cost"));
        }
        return Optional.empty();
    }

    @Override
    public List<UUID> taken(CostContext context, C cost, CostObjects objects) {
        return candidates(context, cost, 0).permanentIds();
    }

    /** Moves the source; ignores {@code objects}. */
    @Override
    public PaidCost pay(CostContext context, C cost, int xValue, CostObjects objects) {
        Permanent source = source(context);
        if (source == null) {
            return PaidCost.NOTHING;
        }
        return support.move(context, List.of(source), destination, exiledWithId(context, cost),
                Set.of(source.getId()));
    }

    private Permanent source(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }
}
