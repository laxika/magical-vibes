package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.SourceToughness;
import com.github.laxika.magicalvibes.model.effect.BolsterEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import static com.github.laxika.magicalvibes.model.filter.TargetFilters.creatureAnOpponentControls;
import static com.github.laxika.magicalvibes.model.filter.TargetFilters.creatureYouControl;

@CardRegistration(set = "MOC", collectorNumber = "53")
public class TheGreatAerie extends Card {

    public TheGreatAerie() {
        addTrigger(Triggers.planeswalkToThis(), new BolsterEffect(3));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new BolsterEffect(3));

        target(creatureYouControl(), 0, 1);
        target(creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.chaosEnsues(),
                        SequenceEffect.simultaneous(
                                DealDamageEffect.toTargetOfGroup(1, new SourceToughness()).dealtBy(Subjects.target(0)),
                                DealDamageEffect.toTargetOfGroup(0, new SourceToughness()).dealtBy(Subjects.target(1))));
    }
}
