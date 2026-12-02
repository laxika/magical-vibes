package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerGainsControlOfSourceCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SCG", collectorNumber = "138")
@CardRegistration(set = "SLD", collectorNumber = "1624")
public class KaronaFalseGod extends Card {

    public KaronaFalseGod() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY), SequenceEffect.of(
                new UntapPermanentsEffect(Subjects.source()),
                TargetPlayerGainsControlOfSourceCreatureEffect.triggeringPlayer()));
        addTrigger(Triggers.attacks(), new ChooseCreatureTypeAtResolutionEffect(),
                BoostEffect.allCreatures(3, 3, new PermanentHasTypeChosenThisResolutionPredicate()));
    }
}
