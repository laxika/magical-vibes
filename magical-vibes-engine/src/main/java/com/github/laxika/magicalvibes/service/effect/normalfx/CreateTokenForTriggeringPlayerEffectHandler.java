package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenForTriggeringPlayerEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Creates attacking tokens for the player whose attack caused the trigger, attacking the player that attack was aimed at. */
@Component
@RequiredArgsConstructor
public class CreateTokenForTriggeringPlayerEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final ChooseAttackTargetsForCreatedTokensEffectHandler attackTargetsHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenForTriggeringPlayerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenForTriggeringPlayerEffect) effect;
        UUID playerId = entry.getTriggeringPermanentControllerId() != null
                ? entry.getTriggeringPermanentControllerId()
                : entry.getTargetId() != null ? entry.getTargetId() : entry.getControllerId();
        if (playerId == null || !gameData.playerIds.contains(playerId)) {
            return;
        }

        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }

        AmountContext context = AmountContext.forStackEntry(entry, source);
        int amount = amountEvaluationService.evaluate(gameData, e.token().amount(), context);
        if (amount <= 0) {
            return;
        }
        int power = amountEvaluationService.evaluate(gameData, e.token().power(), context);
        int toughness = amountEvaluationService.evaluate(gameData, e.token().toughness(), context);
        int createdFromIndex = entry.getCreatedPermanentIds().size();
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, playerId, e.token(), amount, entry.getCard().getSetCode(), power, toughness);
        entry.getCreatedPermanentIds().addAll(createdIds);
        if (e.token().tappedAndAttacking() && entry.getAttackedTargetId() != null) {
            // Each one attacks the opponent the triggering attack was aimed at, with no choice (CR 508.4).
            attackTargetsHandler.createdTokensAttack(gameData, entry, playerId, createdFromIndex, false,
                    entry.getAttackedTargetId());
        }
    }
}
