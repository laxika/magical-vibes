package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayRansomEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MB1", collectorNumber = "29")
public class Squidnapper extends Card {

    public Squidnapper() {
        // "That player pays the ransom": the ransom is bound to the player the creature is taken from, named before
        // control changes, and ends Squidnapper's own control effect.
        ActivatedAbility ransom = new ActivatedAbility(
                false,
                "{6}",
                List.of(new PayLifeCost(2), new PayRansomEffect()),
                "{6} and 2 life: Pay this creature's ransom."
        ).withActivatableOnlyByGrantingPlayer();

        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new GrantActivatedAbilityEffect(ransom, Subjects.target(), null,
                                Duration.UNTIL_SOURCE_LEAVES)
                                .grantedFor(Subjects.controllerOf(Subjects.target())),
                        new GainControlOfTargetEffect(Duration.UNTIL_SOURCE_LEAVES));
    }
}
