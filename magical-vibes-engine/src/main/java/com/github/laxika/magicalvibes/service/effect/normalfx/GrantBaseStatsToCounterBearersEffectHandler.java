package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantBaseStatsToCounterBearersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Installs stats and abilities on the affected creature while its counters remain. */
@Component
@RequiredArgsConstructor
public class GrantBaseStatsToCounterBearersEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantBaseStatsToCounterBearersEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var rule = (GrantBaseStatsToCounterBearersEffect) effect;
        Permanent target = entry.getTargetId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (target == null || target.getCounterCount(rule.counterType()) <= 0
                || gameQueryService.counterReplacements().cantHaveCounters(gameData, target)) return;
        var scope = new PermanentAllOfPredicate(List.of(
                new PermanentIsSpecificPermanentPredicate(target.getId()),
                new PermanentHasCountersPredicate(rule.counterType(),
                        target.getLastCounterRemovalVersions().getOrDefault(rule.counterType(), 0L))));
        String sourceName = entry.getCard().getName();
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), sourceName, null,
                entry.getControllerId(), new SetBasePowerToughnessEffect(rule.power(), rule.toughness(), Subjects.otherCreatures()),
                null, null, scope, Duration.PERMANENT, 0));
        Set<Keyword> gained = GainableAbilities.keywords(gameQueryService, gameData, target, rule.keywords());
        if (!gained.isEmpty()) {
            gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), sourceName, null,
                    entry.getControllerId(), new GrantKeywordEffect(gained, Subjects.otherCreatures()),
                    null, null, scope, Duration.PERMANENT, 0));
        }
    }
}