package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerCreatesTokenEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EachPlayerCreatesTokenEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerCreatesTokenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (EachPlayerCreatesTokenEffect) effect;

        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (e.recordAsCreatedWithSource() && source == null) {
            return;
        }
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext base = AmountContext.forStackEntry(entry, source);

        List<UUID> players = subjectResolutionService.players(gameData, entry, effect, e.players());
        // Resolved again once a player has ordered their replacements: it goes on with that player, whose ordered
        // tokens are created now, so those before them don't create again.
        UUID orderingPlayer = PermanentControlSupport.resumedTokenCreator(gameData);
        int first = orderingPlayer == null ? 0 : Math.max(0, players.indexOf(orderingPlayer));
        for (UUID playerId : players.subList(first, players.size())) {
            // Re-evaluate the token count relative to each creating player so CONTROLLER-scoped
            // counts read that player's own board (Waiting in the Weeds: untapped Forests they control).
            AmountContext playerContext = base.withControllerId(playerId);
            int amount = amountEvaluationService.evaluate(gameData, e.token().amount(), playerContext);
            if (amount <= 0 && !playerId.equals(orderingPlayer)) {
                continue;
            }
            List<UUID> createdIds = permanentControlSupport.applyCreateToken(gameData, playerId, e.token(),
                    amount, entry.getCard().getSetCode());
            if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
                return;
            }
            entry.getCreatedPermanentIds().addAll(createdIds);
            if (e.recordAsCreatedWithSource() && entry.getSourcePermanentId() != null) {
                gameData.sourceCreatedTokens
                        .computeIfAbsent(entry.getSourcePermanentId(), key -> ConcurrentHashMap.newKeySet())
                        .addAll(createdIds);
            }
        }
    }
}
