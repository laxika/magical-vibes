package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "95")
@CardRegistration(set = "OM1", collectorNumber = "84")
@CardRegistration(set = "MSC", collectorNumber = "810")
public class StegronTheDinosaurMan extends Card {

    public StegronTheDinosaurMan() {
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(
                        BoostEffect.target(3, 1),
                        GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                GrantSubtypeEffect.adds(CardSubtype.DINOSAUR), Subjects.target())
                ),
                "Dinosaur Formula — {1}{R}, Discard this card: Target creature you control gets +3/+1 and becomes a Dinosaur in addition to its other types until end of turn.",
                TargetFilters.creatureYouControl()
        ));
    }
}
