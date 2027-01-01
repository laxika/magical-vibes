package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks for a subtype of the kind the step offers (a creature type, a land type, a nonbasic land type, a planeswalker
 * type), which the answer keeps on the entry by its chooser for the steps after it. Of several choosers each is asked by
 * a step of their own, in APNAP order (CR 101.4).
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
        List<UUID> asked = choose.choosers() == null ? List.of(entry.getControllerId())
                : subjectResolutionService.players(gameData, entry, effect, choose.choosers());
        if (asked.size() != 1 || !Subjects.player(asked.getFirst()).equals(choose.choosers())) {
            // A choice of its own, not the next of several players': an earlier one's answer is no longer "that type".
            entry.getChosenSubtypes().clear();
        }
        if (asked.size() == 1) {
            beginChoice(gameData, asked.getFirst(), choose);
            return;
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), asked.stream()
                .<CardEffect>map(chooser -> choose.chosenBy(Subjects.player(chooser))).toList(), false);
    }

    /** Asks {@code chooser} for a subtype of the kind the step offers. */
    private void beginChoice(GameData gameData, UUID chooser, ChooseSubtypeAtResolutionEffect choose) {
        switch (choose.offered()) {
            case CREATURE_TYPES -> playerInputService.beginSpellCreatureTypeChoice(gameData, chooser, choose.excluded());
            case LAND_TYPES -> playerInputService.beginSpellLandTypeChoice(gameData, chooser);
            case NONBASIC_LAND_TYPES -> playerInputService.beginSpellNonbasicLandTypeChoice(gameData, chooser);
            case PLANESWALKER_TYPES -> playerInputService.beginSpellPlaneswalkerTypeChoice(gameData, chooser);
        }
    }
}
