package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseNumberAtResolutionEffect;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Asks for a number, which the answer makes the entry's X for the steps after it. */
@Component
@RequiredArgsConstructor
public class ChooseNumberAtResolutionEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseNumberAtResolutionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChooseNumberAtResolutionEffect) effect;
        if (choose.maxNumber() == Integer.MAX_VALUE) {
            interactionHandlerRegistry.begin(gameData, PendingInteraction.XValueChoice.becomingX(entry.getControllerId(),
                    choose.minNumber(), choose.maxNumber(), "Choose a number.", entry.getCard().getName()));
            return;
        }
        playerInputService.beginSpellNumberChoice(
                gameData, entry.getControllerId(), choose.minNumber(), choose.maxNumber());
    }
}
