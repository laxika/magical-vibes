package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetSelfKeywordIndefinitelyEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SetSelfKeywordIndefinitelyEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SetSelfKeywordIndefinitelyEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var change = (SetSelfKeywordIndefinitelyEffect) effect;
        if (entry.getSourcePermanentId() == null) {
            return;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null || change.gained() && GainableAbilities.keywords(gameQueryService, gameData, source,
                Set.of(change.keyword())).isEmpty()) {
            return;
        }

        // The gain and lose abilities are opposites of each other, so a new activation supersedes
        // whatever the previous one established for this keyword instead of stacking behind it.
        gameData.expireFloatingEffects(floating ->
                Duration.PERMANENT.equals(floating.duration())
                        && source.getId().equals(floating.affectedPermanentId())
                        && source.getId().equals(floating.sourcePermanentId())
                        && (floating.effect() instanceof GrantKeywordEffect grant
                                && grant.keywords().equals(Set.of(change.keyword()))
                        || floating.effect() instanceof RemoveKeywordEffect remove
                                && remove.keyword() == change.keyword()));

        // CR 611.2a: no stated duration means the continuous effect lasts indefinitely. It is a
        // layer-6 effect with its own timestamp (CR 613.7), so a later grant or removal by another
        // source (Soar) wins over it and an earlier one loses to it.
        CardEffect layerEffect = change.gained()
                ? new GrantKeywordEffect(change.keyword(), Subjects.target())
                : new RemoveKeywordEffect(change.keyword(), Subjects.target(), Duration.PERMANENT);
        gameData.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                entry.getCard().getName(), source.getId(), entry.getControllerId(), layerEffect,
                source.getId(), null, null, Duration.PERMANENT, 0));

        gameLogService.append(gameData, GameLog.builder()
                .card(source.getCard())
                .text(String.format(" %s %s indefinitely.", change.gained() ? "gains" : "loses",
                        change.keyword().name().toLowerCase().replace('_', ' ')))
                .build());
        log.info("Game {} - {} {} {} indefinitely", gameData.id, source.getCard().getName(),
                change.gained() ? "gains" : "loses", change.keyword());
    }
}
