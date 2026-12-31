package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PerpetualChanges;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallySetSourceBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Records a perpetual base-power and base-toughness setter on the physical card of each permanent the subject names, or
 * on each card the card subject names (logged as {@link PerpetualChangeLog} says).
 */
@Component
@RequiredArgsConstructor
public class PerpetuallySetSourceBasePowerToughnessEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallySetSourceBasePowerToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var set = (PerpetuallySetSourceBasePowerToughnessEffect) effect;
        AmountContext context = AmountContext.forStackEntry(entry, entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
        int power = amountEvaluationService.evaluate(gameData, set.power(), context);
        Integer toughness = set.toughness() == null ? null
                : (Integer) amountEvaluationService.evaluate(gameData, set.toughness(), context);
        if (set.cards() != null) {
            List<SubjectResolutionService.LocatedCard> located =
                    subjectResolutionService.locatedCards(gameData, entry, effect, set.cards());
            located.forEach(card -> setBasePowerToughness(gameData, card.card(), power, toughness));
            PerpetualChangeLog.log(gameLogService, subjectResolutionService, gameData, entry, effect, set.cards(),
                    located, toughness == null ? " perpetually has base power " + power + "."
                            : " perpetually has base power and toughness " + power + "/" + toughness + ".");
            return;
        }
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, set.subject())) {
            setBasePowerToughness(gameData,
                    permanent.getOriginalCard() != null ? permanent.getOriginalCard() : permanent.getCard(), power,
                    toughness);
        }
    }

    /**
     * A perpetual change is made to the physical card, not to its copiable values (CR 707.2): a copy of the permanent
     * copies the printed values, and the layered pass applies the stored setter in layer 7b.
     */
    private static void setBasePowerToughness(GameData gameData, Card card, int power, Integer toughness) {
        long timestamp = gameData.nextTimestamp();
        gameData.changePerpetually(card.getId(), changes -> {
            var existing = changes.basePowerToughness();
            return changes.withBasePowerToughness(new PerpetualChanges.BasePowerToughness(power,
                    toughness == null && existing != null ? existing.toughness() : toughness, timestamp));
        });
    }
}
