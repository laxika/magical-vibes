package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CanAttackAsThoughNoDefenderEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "5ED", collectorNumber = "80")
@CardRegistration(set = "HML", collectorNumber = "25a")
@CardRegistration(set = "HML", collectorNumber = "25b")
public class DarkMaze extends Card {

    public DarkMaze() {
        // Defender is auto-loaded from Scryfall keywords.
        addActivatedAbility(new ActivatedAbility(false, "{0}",
                List.of(new CanAttackAsThoughNoDefenderEffect(),
                        RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endStep(ActivePlayer.ANY),
                                new ExileTargetPermanentEffect(Subjects.triggering()))),
                "{0}: This creature can attack this turn as though it didn't have defender. Exile it at the beginning of the next end step."));
    }
}
