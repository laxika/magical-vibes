package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves a color choice that belongs to the current spell or ability resolution. With several choosers it asks each
 * in APNAP order (CR 101.4), one answer at a time, and keeps each answer on the entry by its chooser.
 */
@Component
@RequiredArgsConstructor
public class ChooseColorAtResolutionEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseColorAtResolutionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChooseColorAtResolutionEffect) effect;
        if (choose.choosers() != null) {
            resolveEach(gameData, entry, effect, choose);
            return;
        }
        if (gameData.chosenSpellColor != null) {
            gameData.rerunCurrentEffectAfterInteraction = false;
            return;
        }

        gameData.rerunCurrentEffectAfterInteraction = true;
        playerInputService.beginSpellColorChoice(gameData, entry.getControllerId());
    }

    private void resolveEach(GameData gameData, StackEntry entry, CardEffect effect,
                             ChooseColorAtResolutionEffect choose) {
        List<UUID> choosers = subjectResolutionService.players(gameData, entry, effect, choose.choosers());
        if (!gameData.rerunCurrentEffectAfterInteraction) {
            entry.getChosenColors().clear();
        } else if (gameData.chosenSpellColor != null) {
            ChooseCreatureTypeAtResolutionEffectHandler.nextChooser(choosers, entry.getChosenColors())
                    .ifPresent(chooser -> entry.getChosenColors().put(chooser, gameData.chosenSpellColor));
        }
        // Each answer is its chooser's, not the resolution's one color.
        gameData.chosenSpellColor = null;
        var next = ChooseCreatureTypeAtResolutionEffectHandler.nextChooser(choosers, entry.getChosenColors());
        gameData.rerunCurrentEffectAfterInteraction = next.isPresent();
        next.ifPresent(chooser -> playerInputService.beginSpellColorChoice(gameData, chooser));
    }
}
