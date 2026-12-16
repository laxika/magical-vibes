package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks for a subtype of the kind the step offers (a creature type, a land type, a nonbasic land type) and resolves again
 * with the answer, which it keeps on the entry. With several choosers it asks each in APNAP order (CR 101.4), one answer
 * at a time, and keeps each answer by its chooser.
 */
@Component
@RequiredArgsConstructor
public class ChooseSubtypeAtResolutionEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseSubtypeAtResolutionEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var choose = (ChooseSubtypeAtResolutionEffect) effect;
        if (choose.choosers() != null) {
            resolveEach(gameData, entry, effect, choose);
            return;
        }
        if (gameData.chosenSpellSubtype == null) {
            gameData.rerunCurrentEffectAfterInteraction = true;
            beginChoice(gameData, entry.getControllerId(), choose);
            return;
        }
        gameData.rerunCurrentEffectAfterInteraction = false;
        entry.setChosenSubtype(gameData.chosenSpellSubtype);
        gameData.chosenSpellSubtype = null;
    }

    private void resolveEach(GameData gameData, StackEntry entry, CardEffect effect,
                             ChooseSubtypeAtResolutionEffect choose) {
        List<UUID> choosers = subjectResolutionService.players(gameData, entry, effect, choose.choosers());
        Map<UUID, ?> answered = entry.getChosenSubtypes();
        if (!gameData.rerunCurrentEffectAfterInteraction) {
            entry.getChosenSubtypes().clear();
        } else if (gameData.chosenSpellSubtype != null) {
            nextChooser(choosers, answered).ifPresent(chooser ->
                    entry.getChosenSubtypes().put(chooser, gameData.chosenSpellSubtype));
        }
        gameData.chosenSpellSubtype = null;
        var next = nextChooser(choosers, answered);
        gameData.rerunCurrentEffectAfterInteraction = next.isPresent();
        next.ifPresent(chooser -> beginChoice(gameData, chooser, choose));
    }

    /** Asks {@code chooser} for a subtype of the kind the step offers. */
    private void beginChoice(GameData gameData, UUID chooser, ChooseSubtypeAtResolutionEffect choose) {
        switch (choose.offered()) {
            case CREATURE_TYPES -> playerInputService.beginSpellCreatureTypeChoice(gameData, chooser);
            case LAND_TYPES -> playerInputService.beginSpellLandTypeChoice(gameData, chooser);
            case NONBASIC_LAND_TYPES -> playerInputService.beginSpellNonbasicLandTypeChoice(gameData, chooser);
        }
    }

    /** The first of {@code choosers}, in APNAP order, who has not answered yet. */
    static Optional<UUID> nextChooser(List<UUID> choosers, Map<UUID, ?> answered) {
        return choosers.stream().filter(chooser -> !answered.containsKey(chooser)).findFirst();
    }
}
