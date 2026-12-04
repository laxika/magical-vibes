package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.condition.TwoOrMoreSpellsCastLastTurn;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Nightfall Predator — back face of Daybreak Ranger.
 * 4/4 Werewolf.
 * {R}, {T}: Nightfall Predator fights target creature.
 * At the beginning of each upkeep, if a player cast two or more spells last turn, transform Nightfall Predator.
 */
public class NightfallPredator extends Card {

    public NightfallPredator() {
        // {R}, {T}: Nightfall Predator fights target creature.
        addActivatedAbility(new ActivatedAbility(
                true, "{R}",
                List.of(FightEffect.fightsTarget(Subjects.source())),
                "{R}, {T}: Nightfall Predator fights target creature.",
                TargetFilters.creature()
        ));

        // At the beginning of each upkeep, if a player cast two or more spells last turn, transform Nightfall Predator.
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(new TwoOrMoreSpellsCastLastTurn()),
                new TransformSelfEffect());
    }
}
