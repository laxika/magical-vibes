package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.effect.RevealSourceChosenSubtypeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Pays {@link RevealSourceChosenSubtypeCost}: its payer reveals the creature type its source's linked ability had them
 * secretly choose (logged for every player), read from the choices of the ability whose cost it is
 * ({@link CostContext#ability}). Only the player who chose the type can reveal it (A Killer Among Us's ruling), and with
 * no type chosen there is nothing to reveal, so the cost can't be paid (CR 118.3).
 */
@Component
public class RevealSourceChosenSubtypeCostHandler implements CostHandler<RevealSourceChosenSubtypeCost> {

    private static final String NO_TYPE_CHOSEN = "No creature type was chosen for this permanent";

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    public RevealSourceChosenSubtypeCostHandler(@Lazy GameQueryService gameQueryService,
                                                @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<RevealSourceChosenSubtypeCost> costType() {
        return RevealSourceChosenSubtypeCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue) {
        return check(context, cost, xValue, CostObjects.NONE).isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue,
                                    CostObjects objects) {
        ScopedChoices choices = choices(context, source(context));
        if (choices.subtype() == null) {
            return Optional.of(GameText.plain(NO_TYPE_CHOSEN));
        }
        return context.payerId().equals(choices.subtypeChooser()) ? Optional.empty()
                : Optional.of(GameText.plain("You didn't choose this creature type"));
    }

    @Override
    public PaidCost pay(CostContext context, RevealSourceChosenSubtypeCost cost, int xValue, CostObjects objects) {
        Permanent source = source(context);
        CardSubtype chosen = choices(context, source).subtype();
        if (chosen == null) {
            throw new IllegalStateException(NO_TYPE_CHOSEN);
        }
        gameLogService.append(context.gameData(), GameLog.cardThen(source.getCard(),
                " reveals the chosen creature type: " + chosen.getDisplayName() + "."));
        return PaidCost.NOTHING;
    }


    private Permanent source(CostContext context) {
        return context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
    }

    /** What the linked abilities of the cost's ability chose on its source. */
    private static ScopedChoices choices(CostContext context, Permanent source) {
        return source == null ? ScopedChoices.NONE
                : source.choicesFor(context.ability() == null ? null : context.ability().getGainLink());
    }
}
