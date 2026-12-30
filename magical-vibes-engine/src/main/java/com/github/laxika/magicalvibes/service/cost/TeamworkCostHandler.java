package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link TeamworkCost}, a spell's optional cost of tapping untapped creatures with total power N or more, each
 * creature counting its power and reported as tapped for teamwork ("whenever this creature becomes tapped to pay a
 * teamwork cost").
 */
@Component
public class TeamworkCostHandler extends PowerBasedTapCostHandler<TeamworkCost> {

    public TeamworkCostHandler(PermanentTapPaymentSupport support, @Lazy GameQueryService gameQueryService) {
        super(support, gameQueryService);
    }

    @Override
    public Class<TeamworkCost> costType() {
        return TeamworkCost.class;
    }

    /** As every power-based tap cost, naming teamwork when a spell names a creature its caster doesn't control. */
    @Override
    public Optional<GameText> check(CostContext context, TeamworkCost cost, int xValue, CostObjects objects) {
        if (context.purpose() == CostPurpose.SPELL_CAST) {
            for (UUID id : objects.permanentIds()) {
                UUID controller = gameQueryService.findPermanentController(context.gameData(), id);
                if (controller != null && !controller.equals(context.payerId())) {
                    return Optional.of(GameText.plain("Can only tap creatures you control for teamwork on "
                            + context.source().getName()));
                }
            }
        }
        return super.check(context, cost, xValue, objects);
    }

    @Override
    protected int power(CostContext context, TeamworkCost cost, Permanent creature) {
        return gameQueryService.getEffectivePower(context.gameData(), creature);
    }

    @Override
    protected PermanentTapPaymentSupport.TapStep step(CostContext context, TeamworkCost cost) {
        GameData gameData = context.gameData();
        return new PermanentTapPaymentSupport.TapStep() {
            @Override
            public void afterBecameTapped(Permanent tapped) {
                gameData.rulesEvents.occur(new TapEvent.TappedForTeamwork(tapped));
            }

            @Override
            public GameLog.Builder endLogLine(CostContext ignored, Permanent tapped, GameLog.Builder line) {
                return context.purpose() == CostPurpose.SPELL_CAST
                        ? line.text(" to cast ").card(context.source()).text(" using teamwork.")
                        : poweredLine(context, cost, tapped, line);
            }
        };
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, TeamworkCost cost, int xValue) {
        return Optional.of(new CostQuestion(candidates(context, cost, xValue), 0, Integer.MAX_VALUE,
                cost.requiredPower(), null, 0,
                "untapped creatures with total power " + cost.requiredPower() + " or greater", "to tap for teamwork"));
    }
}
