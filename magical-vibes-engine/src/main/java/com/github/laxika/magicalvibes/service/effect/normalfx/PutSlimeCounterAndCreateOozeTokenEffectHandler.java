package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountersOnLinkedPermanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutSlimeCounterAndCreateOozeTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PutSlimeCounterAndCreateOozeTokenEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutSlimeCounterAndCreateOozeTokenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermId = entry.getSourcePermanentId();
        if (sourcePermId == null) {
            log.warn("Game {} - PutSlimeCounterAndCreateOozeTokenEffect has no sourcePermanentId", gameData.id);
            return;
        }

        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermId);
        if (source == null) {
            log.info("Game {} - Gutter Grime no longer on battlefield, no slime counter is placed", gameData.id);
        } else {
            simultaneousCounterSupport.putOn(gameData, entry, source, CounterType.SLIME, 1);
        }

        // Create a 0/0 green Ooze token with a CDA linking to this Gutter Grime
        CountersOnLinkedPermanent slimeOnGrime = new CountersOnLinkedPermanent(CounterType.SLIME, sourcePermId);
        CreateTokenEffect tokenEffect = new CreateTokenEffect(
                1, "Ooze", 0, 0,
                CardColor.GREEN, List.of(CardSubtype.OOZE),
                Set.of(), Set.of(),
                List.of(StaticAbility.of(new SetPowerToughnessToAmountEffect(slimeOnGrime, slimeOnGrime)))
        );
        // The token comes after the counter, whose replacements the source's controller may order first (CR 616.1).
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(tokenEffect));
    }
}
