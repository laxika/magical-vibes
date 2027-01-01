package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.List;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEachOpponentEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreateTokensAttackingEachOpponentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokensAttackingEachOpponentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokensAttackingEachOpponentEffect create = (CreateTokensAttackingEachOpponentEffect) effect;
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

        CreateTokenEffect measured = token.withAmount(amount).withPowerToughness(power, toughness);
        List<CardEffect> creations = new ArrayList<>();
        for (UUID opponentId : gameData.orderedPlayerIds) {
            if (gameData.playerIds.contains(opponentId) && !opponentId.equals(entry.getControllerId())) {
                creations.add(measured.withInstructions(token.instructions().attacking(new AttackTargetRestriction(
                        Subjects.player(opponentId), create.orTheirPlaneswalkers()))));
            }
        }
        CreateTokenEffectHandler.spliceTogether(entry, creations);
    }
}
