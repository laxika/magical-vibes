package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks for a creature type and resolves again with the answer, which it keeps on the entry. With several choosers it
 * asks each in APNAP order (CR 101.4), one answer at a time, and keeps each answer by its chooser.
 */
@Component
@RequiredArgsConstructor
public class ChooseCreatureTypeAtResolutionEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCreatureTypeAtResolutionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChooseCreatureTypeAtResolutionEffect) effect;
        if (choose.choosers() != null) {
            resolveEach(gameData, entry, effect, choose);
            return;
        }
        if (gameData.chosenSpellSubtype == null) {
            gameData.rerunCurrentEffectAfterInteraction = true;
            playerInputService.beginSpellCreatureTypeChoice(gameData, entry.getControllerId());
            return;
        }
        gameData.rerunCurrentEffectAfterInteraction = false;
        entry.setChosenCreatureType(gameData.chosenSpellSubtype);
        gameData.chosenSpellSubtype = null;
    }

    private void resolveEach(GameData gameData, StackEntry entry, CardEffect effect,
                             ChooseCreatureTypeAtResolutionEffect choose) {
        List<UUID> choosers = subjectResolutionService.players(gameData, entry, effect, choose.choosers());
        Map<UUID, ?> answered = entry.getChosenCreatureTypes();
        if (!gameData.rerunCurrentEffectAfterInteraction) {
            entry.getChosenCreatureTypes().clear();
        } else if (gameData.chosenSpellSubtype != null) {
            nextChooser(choosers, answered).ifPresent(chooser ->
                    entry.getChosenCreatureTypes().put(chooser, gameData.chosenSpellSubtype));
        }
        gameData.chosenSpellSubtype = null;
        var next = nextChooser(choosers, answered);
        gameData.rerunCurrentEffectAfterInteraction = next.isPresent();
        next.ifPresent(chooser -> playerInputService.beginSpellCreatureTypeChoice(gameData, chooser));
    }

    /** The first of {@code choosers}, in APNAP order, who has not answered yet. */
    static Optional<UUID> nextChooser(List<UUID> choosers, Map<UUID, ?> answered) {
        return choosers.stream().filter(chooser -> !answered.containsKey(chooser)).findFirst();
    }
}
