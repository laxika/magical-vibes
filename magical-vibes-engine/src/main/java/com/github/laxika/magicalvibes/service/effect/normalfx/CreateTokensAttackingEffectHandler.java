package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Creates the tokens as one ordered token creation event (CR 616.1), then every creature token of the event,
 * added tokens included, is attacking what its controller chooses (CR 508.4).
 */
@Component
@RequiredArgsConstructor
public class CreateTokensAttackingEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokensAttackingEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokensAttackingEffect create = (CreateTokensAttackingEffect) effect;
        int amount = create.thatMany() ? entry.getEventValue() : create.amount();
        if (amount <= 0) {
            return;
        }

        UUID controllerId = create.useTriggeringPermanentController()
                ? entry.getTriggeringPermanentControllerId() : entry.getControllerId();
        if (controllerId == null) {
            controllerId = entry.getControllerId();
        }
        // Resolved again once a choice of their entry is made: this run creates the ordered tokens.
        PermanentControlSupport.resumedTokenCreator(gameData);
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, controllerId, create.tokenEffect().attacking(), amount, entry.getCard().getSetCode());
        if (PermanentControlSupport.waitForTokenCreationOrder(gameData, entry)) {
            return;
        }
        entry.getCreatedPermanentIds().addAll(createdIds);
        if (create.sacrificeAtEndStep()) {
            for (UUID createdId : createdIds) {
                DelayedPermanentActions.schedule(gameData, controllerId, entry.getCard(), entry.getSourcePermanentId(),
                        new DelayedPermanentAction(createdId, DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                        ActivePlayer.ANY);
            }
        }
    }
}
