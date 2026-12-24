package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.effect.RevealChosenPlayerCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link RevealChosenPlayerCost}: its payer reveals the player its source's linked ability secretly chose as it
 * entered (CR 607.2d), read from the choices of the ability whose cost it is ({@link CostContext#ability}). Only the
 * player who made the choice can reveal it, and with no player chosen there is nothing to reveal (Guardian Archon's
 * ruling).
 */
@Component
public class RevealChosenPlayerCostHandler implements CostHandler<RevealChosenPlayerCost> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    public RevealChosenPlayerCostHandler(@Lazy GameQueryService gameQueryService,
                                         @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<RevealChosenPlayerCost> costType() {
        return RevealChosenPlayerCost.class;
    }

    @Override
    public boolean canPay(CostContext context, RevealChosenPlayerCost cost, int xValue) {
        return check(context, cost, xValue, CostObjects.NONE).isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, RevealChosenPlayerCost cost, int xValue) {
        return CostObjects.NONE;
    }

    @Override
    public Optional<GameText> check(CostContext context, RevealChosenPlayerCost cost, int xValue, CostObjects objects) {
        ScopedChoices choices = choices(context);
        if (choices.players().isEmpty()) {
            return Optional.of(GameText.plain("No player was chosen as this permanent entered"));
        }
        if (choices.playerChooser() != null && !choices.playerChooser().equals(context.payerId())) {
            return Optional.of(GameText.plain("You didn't choose a player as this permanent entered"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, RevealChosenPlayerCost cost, int xValue, CostObjects objects) {
        UUID chosenPlayerId = choices(context).players().stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No player was chosen as this permanent entered"));
        GameData gameData = context.gameData();
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.getOrDefault(context.payerId(), context.payer().getUsername())
                        + " reveals " + gameData.playerIdToName.get(chosenPlayerId) + " as an activation cost.")
                .build());
        return PaidCost.NOTHING;
    }


    /** What the linked abilities of the cost's ability chose on its source. */
    private ScopedChoices choices(CostContext context) {
        Permanent source = context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        if (source == null) {
            return ScopedChoices.NONE;
        }
        return source.choicesFor(context.ability() == null ? null : context.ability().getGainLink());
    }
}
