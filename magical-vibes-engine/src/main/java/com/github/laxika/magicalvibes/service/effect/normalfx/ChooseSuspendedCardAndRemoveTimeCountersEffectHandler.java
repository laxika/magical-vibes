package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSuspendedCardAndRemoveTimeCountersEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChooseSuspendedCardAndRemoveTimeCountersEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseSuspendedCardAndRemoveTimeCountersEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ChooseSuspendedCardAndRemoveTimeCountersEffect choiceEffect =
                (ChooseSuspendedCardAndRemoveTimeCountersEffect) effect;
        int amount = amountEvaluationService.evaluate(gameData, choiceEffect.amount(),
                AmountContext.forStackEntry(entry, null));
        if (amount <= 0) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        List<Card> suspended;
        synchronized (gameData.exiledCards) {
            suspended = gameData.exiledCards.stream()
                    .filter(exiled -> isChoosable(gameData, exiled, controllerId))
                    .map(ExiledCardEntry::card)
                    .toList();
        }
        if (suspended.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.one(controllerId, suspended,
                        GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                                .text(" — choose a suspended card you own to remove " + amount + " time counter"
                                        + (amount == 1 ? "" : "s") + " from.").build(),
                        new CardChoiceContext.RemoveTimeCounters(amount)));
    }

    /** Whether {@code exiled} is a suspended card {@code ownerId} owns. */
    public static boolean isChoosable(GameData gameData, ExiledCardEntry exiled, UUID ownerId) {
        return ownerId.equals(exiled.ownerId()) && !exiled.faceDown()
                && RemoveTimeCounterFromExiledCardEffectHandler.isSuspended(gameData, exiled);
    }
}
