package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LinkCreatedTokensToSourceEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves {@link LinkCreatedTokensToSourceEffect}: adds the permanents its subject names to the ones created with the
 * entry's source permanent ({@code GameData.sourceCreatedTokens}), keyed by that permanent's id whether or not it is
 * still on the battlefield.
 */
@Component
@RequiredArgsConstructor
public class LinkCreatedTokensToSourceEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LinkCreatedTokensToSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var link = (LinkCreatedTokensToSourceEffect) effect;
        UUID sourceId = entry.getSourcePermanentId();
        if (sourceId == null) {
            return;
        }
        List<UUID> tokenIds = subjectResolutionService.permanentIds(gameData, entry, effect, link.tokens());
        if (tokenIds.isEmpty()) {
            return;
        }
        gameData.sourceCreatedTokens.computeIfAbsent(sourceId, ignored -> ConcurrentHashMap.newKeySet())
                .addAll(tokenIds);
    }
}
