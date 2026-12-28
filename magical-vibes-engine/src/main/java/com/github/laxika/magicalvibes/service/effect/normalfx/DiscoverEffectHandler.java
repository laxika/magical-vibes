package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves {@link DiscoverEffect}: the exile, then the cast and the rest as steps of their own. */
@Component
@RequiredArgsConstructor
public class DiscoverEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;
    private final ExileCardsFromTopUntilEffectHandler exileCardsFromTopUntilEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscoverEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        DiscoverEffect discover = (DiscoverEffect) effect;
        Permanent source = entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int n = Math.max(0, amountEvaluationService.evaluate(gameData,
                discover.discoverValue(), AmountContext.forStackEntry(entry, source)));
        exileCardsFromTopUntilEffectHandler.resolve(gameData, entry, DiscoverEffect.exile(n));
        entry.setEventValue(discoveredManaValue(gameData, entry, n));
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), DiscoverEffect.stepsAfterTheExile(n), false);
    }

    /** The mana value in exile of the discovered card, the last one exiled (CR 701.57c); {@code n} without one. */
    private int discoveredManaValue(GameData gameData, StackEntry entry, int n) {
        List<UUID> exiled = entry.getResolutionResults().outcome(StepKind.EXILE).objectIds();
        Card last = exiled.isEmpty() ? null : gameQueryService.findCardById(gameData, exiled.getLast());
        return last == null || last.hasType(CardType.LAND) || gameData.manaValueOf(last) > n ? n
                : gameData.manaValueOf(last);
    }
}
