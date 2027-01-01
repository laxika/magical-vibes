package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCappedCountersOnSourceEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.stream.IntStream;

/**
 * Resolves {@link PutCappedCountersOnSourceEffect}: asks how many counters to put on the source permanent, at most the
 * evaluated amount and never so many that the total of that counter type would exceed the cap; the answer puts them.
 * E.g. Clockwork Beast's "{X}, {T}: Put up to X +1/+0 counters on this creature. This ability can't cause the total
 * number of +1/+0 counters on this creature to be greater than seven."
 */
@Component
@RequiredArgsConstructor
public class PutCappedCountersOnSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCappedCountersOnSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PutCappedCountersOnSourceEffect) effect;
        if (entry.getSourcePermanentId() == null) {
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null || gameQueryService.counterReplacements().cantHaveCounters(gameData, source)) {
            return;
        }

        int requested = amountEvaluationService.evaluate(gameData, e.amount(),
                AmountContext.forStackEntry(entry, source));
        int current = source.getCounterCount(e.counterType());
        int maximum = Math.min(requested, e.cap() - current);
        if (maximum <= 0) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                entry.getControllerId(), null, null,
                new ChoiceContext.CappedCounterAmountChoice(source.getId(), e.counterType()),
                ChoiceOption.plain(IntStream.rangeClosed(0, maximum).mapToObj(Integer::toString).toList()),
                GameText.builder().text("Choose how many counters to put on ")
                        .ref(FaceDownVisibility.ref(gameData, source)).text(".").build()));
    }
}
