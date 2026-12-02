package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;

/**
 * Seeds of Innocence — "Destroy all artifacts. They can't be regenerated. The controller of each of those artifacts
 * gains life equal to its mana value."
 *
 * <p>"Those artifacts" are every artifact the destruction applied to, an indestructible one that stayed included
 * ({@code includingUnremoved()}), each read with its controller and mana value as it last existed on the battlefield.
 * Each player gains the total for their artifacts as one life-gain event.
 */
@CardRegistration(set = "MIR", collectorNumber = "241")
public class SeedsOfInnocence extends Card {

    public SeedsOfInnocence() {
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsArtifactPredicate(), true));
        addSpellEffect(new GainLifeEffect(
                new AmountThisWay(StepKind.DESTROY, AmountThisWay.Stat.MANA_VALUE).includingUnremoved().controlledByYou(),
                Subjects.eachPlayer()));
    }
}
