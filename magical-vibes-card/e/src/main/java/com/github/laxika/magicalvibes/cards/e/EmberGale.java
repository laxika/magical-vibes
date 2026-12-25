package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SHM", collectorNumber = "91")
public class EmberGale extends Card {

    private static final PermanentPredicate WHITE_OR_BLUE_CREATURE = new PermanentAllOfPredicate(List.of(
            new PermanentIsCreaturePredicate(),
            new PermanentColorInPredicate(Set.of(CardColor.WHITE, CardColor.BLUE))
    ));

    public EmberGale() {
        // Creatures target player controls can't block this turn.
        addSpellEffect(
                new GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN));

        // Ember Gale deals 1 damage to each white and/or blue creature that player controls.
        // Rides the shared player target from the can't-block effect above.
        addSpellEffect(DealDamageEffect.toEach(
                Subjects.controlledBy(Subjects.targetPlayer(), WHITE_OR_BLUE_CREATURE),
                1));
    }
}
