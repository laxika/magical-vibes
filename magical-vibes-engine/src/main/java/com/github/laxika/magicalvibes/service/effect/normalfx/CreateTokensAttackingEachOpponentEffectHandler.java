package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEachOpponentEffect;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreateTokensAttackingEachOpponentEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokensAttackingEachOpponentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokensAttackingEachOpponentEffect create = (CreateTokensAttackingEachOpponentEffect) effect;
        // Resolved again once a choice of a creation is made: this run goes on with the opponent it was for.
        TokenCreationEvent ordered = gameData.orderedTokenCreation;
        UUID resumedOpponentId = PermanentControlSupport.resumedTokenCreator(gameData) == null
                || ordered.attackSide() == null ? null : ordered.attackSide().playerId();
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext context = AmountContext.forStackEntry(entry, source);
        CreateTokenEffect token = create.token();
        int amount = amountEvaluationService.evaluate(gameData, token.amount(), context);
        if (amount <= 0) {
            return;
        }
        int power = amountEvaluationService.evaluate(gameData, token.profile().power(), context);
        int toughness = amountEvaluationService.evaluate(gameData, token.profile().toughness(), context);

        for (UUID opponentId : gameData.orderedPlayerIds) {
            if (!gameData.playerIds.contains(opponentId) || opponentId.equals(entry.getControllerId())) {
                continue;
            }
            if (resumedOpponentId != null && !opponentId.equals(resumedOpponentId)) {
                continue;
            }
            resumedOpponentId = null;
            var createdIds = permanentControlSupport.applyCreateTokenAttacking(gameData, entry.getControllerId(),
                    token.attacking(), amount, entry.getCard() == null ? null : entry.getCard().getSetCode(), power,
                    toughness, new AttackTargetRestriction.Side(opponentId, create.orTheirPlaneswalkers()));
            if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
                return;
            }
            entry.getCreatedPermanentIds().addAll(createdIds);
        }
    }
}
