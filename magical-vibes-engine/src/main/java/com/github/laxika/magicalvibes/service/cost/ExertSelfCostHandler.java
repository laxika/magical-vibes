package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ExertSelfCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ExertSelfCost}: the cost's source permanent ({@link CostContext#sourcePermanentId}) is exerted, so it
 * doesn't untap during its payer's next untap step, even if another player controls it by then (CR 701.43a). It may
 * be exerted while tapped or already exerted (CR 701.43b), but only while it is on the battlefield under the payer's
 * control (CR 701.43c).
 */
@Component
public class ExertSelfCostHandler implements CostHandler<ExertSelfCost> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    public ExertSelfCostHandler(@Lazy GameQueryService gameQueryService, @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<ExertSelfCost> costType() {
        return ExertSelfCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExertSelfCost cost, int xValue) {
        return source(context) != null;
    }

    @Override
    public CostObjects candidates(CostContext context, ExertSelfCost cost, int xValue) {
        Permanent source = source(context);
        return source == null ? CostObjects.NONE : CostObjects.permanents(List.of(source.getId()));
    }

    @Override
    public Optional<GameText> check(CostContext context, ExertSelfCost cost, int xValue, CostObjects objects) {
        if (source(context) == null) {
            return Optional.of(GameText.plain("Only a permanent on the battlefield can be exerted"));
        }
        return Optional.empty();
    }

    /** Exerts the source; ignores {@code objects}. */
    @Override
    public PaidCost pay(CostContext context, ExertSelfCost cost, int xValue, CostObjects objects) {
        Permanent source = source(context);
        if (source == null) {
            return PaidCost.NOTHING;
        }
        GameData gameData = context.gameData();
        gameData.skipNextUntapSteps(FaceDownVisibility.ref(gameData, source).renderPublic(), source.getId(),
                context.payerId(), source.getId(), 1, context.payerId());
        ActionEvents.exerted(gameData, context.payerId(), source.getId());
        if (gameLogService != null) {
            gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                    .text(context.payer().getUsername() + " exerts ").card(source.getCard())).build());
        }
        return new PaidCost(List.of(), List.of(source.getId()), null);
    }

    private Permanent source(CostContext context) {
        if (context.sourcePermanentId() == null) {
            return null;
        }
        GameData gameData = context.gameData();
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        return source != null && context.payerId().equals(
                gameQueryService.findPermanentController(gameData, source.getId())) ? source : null;
    }
}
