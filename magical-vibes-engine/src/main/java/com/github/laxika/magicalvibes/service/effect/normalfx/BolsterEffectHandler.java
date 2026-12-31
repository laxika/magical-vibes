package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.BolsterEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves the keyword action "bolster N" (CR 701.39a): finds the controller's creatures with the least toughness; the
 * choice among them and the counters are the resolution's next steps ({@link BolsterEffect#followingSteps}).
 */
@Component
@RequiredArgsConstructor
public class BolsterEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BolsterEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        BolsterEffect bolster = (BolsterEffect) effect;
        entry.recordStep(StepKind.CHOOSE, StepOutcome.NONE);
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int amount = amountEvaluationService.evaluate(gameData, bolster.amount(),
                AmountContext.forStackEntry(entry, source));
        if (amount <= 0) {
            return;
        }

        List<Permanent> creatures = gameData.playerBattlefields
                .getOrDefault(entry.getControllerId(), List.of()).stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .toList();
        if (creatures.isEmpty()) {
            return;
        }
        int leastToughness = creatures.stream()
                .mapToInt(permanent -> gameQueryService.getEffectiveToughness(gameData, permanent))
                .min()
                .orElseThrow();
        List<UUID> leastTough = creatures.stream()
                .filter(permanent -> gameQueryService.getEffectiveToughness(gameData, permanent) == leastToughness)
                .map(Permanent::getId)
                .toList();
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(),
                BolsterEffect.followingSteps(Subjects.anyOf(leastTough), amount), false);
    }
}
