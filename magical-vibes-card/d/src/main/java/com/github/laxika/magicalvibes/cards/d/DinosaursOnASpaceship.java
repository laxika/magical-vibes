package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WHO", collectorNumber = "122")
@CardRegistration(set = "WHO", collectorNumber = "727")
@CardRegistration(set = "WHO", collectorNumber = "408")
@CardRegistration(set = "WHO", collectorNumber = "999")
public class DinosaursOnASpaceship extends Card {

    public DinosaursOnASpaceship() {
        // Other Dinosaurs you control get +1/+1 and have vigilance and trample.
        addStaticEffect(new StaticBoostEffect(1, 1,
                Set.of(Keyword.VIGILANCE, Keyword.TRAMPLE), Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR)));

        // Whenever a time counter is removed from this card while it's exiled, create a 2/2 red
        // and white Dinosaur creature token with flying and haste.
        addTrigger(Triggers.timeCounterRemovedFromThisInExile(),
                CreateTokenEffect.creature("Dinosaur", 2, 2, List.of(CardColor.RED, CardColor.WHITE),
                        CardSubtype.DINOSAUR)
                        .withKeywords(Keyword.FLYING, Keyword.HASTE));

        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{3}{R}{W}",
                List.of(),
                "Suspend 4—{3}{R}{W}",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withSuspendsSourceFromHand(4));
    }
}
