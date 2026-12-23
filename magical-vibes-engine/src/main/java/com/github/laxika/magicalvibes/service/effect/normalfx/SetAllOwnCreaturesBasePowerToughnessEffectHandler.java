package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.SetAllOwnCreaturesBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;


@Slf4j
@Component
@RequiredArgsConstructor
public class SetAllOwnCreaturesBasePowerToughnessEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SetAllOwnCreaturesBasePowerToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (SetAllOwnCreaturesBasePowerToughnessEffect) effect;
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        AmountContext ctx = AmountContext.forStackEntry(entry, source);
        int power = amountEvaluationService.evaluate(gameData, e.power(), ctx);
        int toughness = amountEvaluationService.evaluate(gameData, e.toughness(), ctx);
        FilterContext filterContext = new FilterContext(
                gameData,
                entry.getCard() != null ? entry.getCard().getId() : null,
                entry.getControllerId(),
                null,
                source,
                entry.getSourcePermanentId());

        int count = 0;
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, e.subject())) {
            if (e.filter() != null && !predicateEvaluationService.matchesPermanentPredicate(
                    permanent, e.filter(), filterContext)) {
                continue;
            }
            // CR 613 layer engine: one floating layer-7b effect per affected permanent locks the
            // set at resolution time (CR 611.2c) and carries the resolution timestamp.
            gameData.addFloatingEffect(new FloatingContinuousEffect(java.util.UUID.randomUUID(),
                    entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId(),
                    new SetBasePowerToughnessEffect(power, toughness), permanent.getId(), null, null,
                    Duration.UNTIL_END_OF_TURN, 0));
            count++;
        }

        gameLogService.append(gameData, GameLog.builder().card(entry.getCard()).text(" sets base power and toughness of " + count + " permanent(s) you control to " + power + "/" + toughness + " until end of turn.").build());

        log.info("Game {} - {} sets base P/T of {} own permanent(s) to {}/{}",
                gameData.id, entry.getCard().getName(), count, power, toughness);
    }
}
