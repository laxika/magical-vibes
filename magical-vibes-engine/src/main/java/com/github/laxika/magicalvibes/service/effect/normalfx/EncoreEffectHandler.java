package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.EncoreEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Encore: for each opponent, a token copy of the exiled card that attacks that opponent this turn if able. The copies
 * are one ordered token creation event (CR 616.1); every token it creates, added ones included, gains haste and is
 * sacrificed at the beginning of the next end step.
 */
@Component
@RequiredArgsConstructor
public class EncoreEffectHandler implements NormalEffectHandlerBean {

    private final TokenCopySupport tokenCopySupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EncoreEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        if (entry.getCard() == null) {
            return;
        }
        List<UUID> opponentIds = gameData.orderedPlayerIds.stream()
                .filter(playerId -> gameData.playerIds.contains(playerId)
                        && !playerId.equals(entry.getControllerId()))
                .toList();
        CreateTokenCopyOfTargetPermanentEffect copyEffect =
                CreateTokenCopyOfTargetPermanentEffect.ofTarget().sacrificedAtNextEndStep();
        // "They gain haste" is granted to the tokens, not part of the copy (CR 707.2).
        tokenCopySupport.createTokenCopiesForEachOpponent(gameData, entry, List.of(entry.getCard()),
                entry.getControllerId(), copyEffect, opponentIds,
                token -> gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()),
                        token.getId(), Duration.PERMANENT),
                (opponentId, token) -> gameData.addEffectOnPermanent(entry, MustAttackEffect.target(opponentId),
                        token.getId(), Duration.UNTIL_END_OF_TURN));
    }
}
