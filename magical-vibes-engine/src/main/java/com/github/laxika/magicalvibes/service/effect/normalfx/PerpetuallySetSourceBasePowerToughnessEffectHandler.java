package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallySetSourceBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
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
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallySetSourceBasePowerToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var set = (PerpetuallySetSourceBasePowerToughnessEffect) effect;
        if (set.cards() != null) {
            List<SubjectResolutionService.LocatedCard> located =
                    subjectResolutionService.locatedCards(gameData, entry, effect, set.cards());
            located.forEach(card -> setBasePowerToughness(gameData, card.card(), set));
            PerpetualChangeLog.log(gameLogService, subjectResolutionService, gameData, entry, effect, set.cards(),
                    located, " perpetually has base power and toughness " + set.power() + "/" + set.toughness() + ".");
            return;
        }
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, set.subject())) {
            setBasePowerToughness(gameData,
                    permanent.getOriginalCard() != null ? permanent.getOriginalCard() : permanent.getCard(), set);
        }
    }

    /**
     * A perpetual change is made to the physical card, not to its copiable values (CR 707.2): a copy of the permanent
     * copies the printed values, and the layered pass applies the stored setter in layer 7b.
     */
    private static void setBasePowerToughness(GameData gameData, Card card,
                                              PerpetuallySetSourceBasePowerToughnessEffect set) {
        gameData.perpetualCardBasePowerToughness.put(card.getId(), new GameData.PerpetualBasePowerToughness(
                set.power(), set.toughness(), gameData.nextTimestamp()));
    }
}
