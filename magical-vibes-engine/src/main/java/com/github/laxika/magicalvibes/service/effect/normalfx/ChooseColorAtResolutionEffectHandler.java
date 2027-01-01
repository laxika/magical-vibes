package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Asks for a color, which the answer keeps on the entry by its chooser for the steps after it. Of several choosers each
 * is asked by a step of their own, in APNAP order (CR 101.4).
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
        PlayerSubject choosers = ((ChooseColorAtResolutionEffect) effect).choosers();
        List<UUID> asked = choosers == null ? List.of(entry.getControllerId())
                : subjectResolutionService.players(gameData, entry, effect, choosers);
        if (asked.size() != 1 || !Subjects.player(asked.getFirst()).equals(choosers)) {
            // A choice of its own, not the next of several players': what an earlier one chose is no longer "that color".
            entry.getChosenColors().clear();
        }
        if (asked.size() == 1) {
            playerInputService.beginSpellColorChoice(gameData, asked.getFirst());
            return;
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), asked.stream()
                .<CardEffect>map(chooser -> ChooseColorAtResolutionEffect.each(Subjects.player(chooser))).toList(), false);
    }
}
