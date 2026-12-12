package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MultiplyDamageFromSourcesEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Floats a {@link MultiplyDamageFromSourcesEffect} for its duration: on each target permanent its sources name, else on
 * every player, its sources then judged as the damage is dealt (CR 611.2c). {@code GameQueryService} reads the floats
 * with the source multipliers of combat and noncombat damage.
 */
@Component
@RequiredArgsConstructor
public class MultiplyDamageFromSourcesEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MultiplyDamageFromSourcesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var multiplying = (MultiplyDamageFromSourcesEffect) effect;
        String change = (multiplying.multiplier() == 2 ? "doubled" : multiplied(multiplying.multiplier()))
                + (Duration.UNTIL_YOUR_NEXT_TURN.equals(multiplying.duration()) ? " until its controller's next turn."
                : " this turn.");
        if (!multiplying.sources().needsStackEntry()) {
            gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(entry.getCard().getName(),
                    entry.getSourcePermanentId(), entry.getControllerId(), multiplying, null,
                    multiplying.duration()));
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), ": damage is " + change));
            return;
        }
        for (Permanent source : subjectResolutionService.permanents(gameData, entry, effect, multiplying.sources())) {
            gameData.addFloatingEffect(FloatingContinuousEffect.onPermanent(entry.getCard().getName(),
                    entry.getSourcePermanentId(), entry.getControllerId(), multiplying, source.getId(),
                    multiplying.duration()));
            gameLogService.append(gameData, GameLog.builder()
                    .card(source.getCard())
                    .text("'s damage is " + change)
                    .build());
        }
    }

    private static String multiplied(int multiplier) {
        return multiplier == 3 ? "tripled" : "multiplied by " + multiplier;
    }
}
