package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * One way the AI can activate an ability: a "choose one" ability whose mode is chosen as it is activated (CR 602.2b) is
 * one play per mode, each targeted, timed and valued as the ability its mode makes it.
 *
 * @param ability the ability with only the chosen mode's effects, or as it is without such a mode
 * @param mode    the encoded mode to announce, or {@code null}
 */
public record AbilityPlay(ActivatedAbility ability, Integer mode) {

    /** The plays of {@code ability} of {@code source}; for "choose one that hasn't been chosen", only of its unused modes. */
    public static List<AbilityPlay> of(Permanent source, ActivatedAbility ability) {
        if (!ability.isModalChoiceAtActivation()) {
            return List.of(new AbilityPlay(ability, null));
        }
        ChooseOneEffect modal = ability.modalEffectAtActivation();
        List<AbilityPlay> plays = new ArrayList<>();
        for (int i = 0; i < modal.options().size(); i++) {
            if (ability.isModalModesMustBeUnused()
                    && source.getChosenModeLabels().contains(modal.options().get(i).label())) {
                continue;
            }
            OptionalInt mode = modal.encodingOf(List.of(i));
            if (mode.isPresent()) {
                plays.add(withMode(ability, mode.getAsInt()));
            }
        }
        return plays;
    }

    /** The play of {@code ability} that announces {@code mode}, {@code null} for an ability without one. */
    public static AbilityPlay withMode(ActivatedAbility ability, Integer mode) {
        return new AbilityPlay(mode == null ? ability : ability.withModeChosen(mode), mode);
    }
}
