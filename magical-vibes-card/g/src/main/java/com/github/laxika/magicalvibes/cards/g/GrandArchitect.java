package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SOM", collectorNumber = "33")
@CardRegistration(set = "TD2", collectorNumber = "10")
@CardRegistration(set = "2XM", collectorNumber = "53")
public class GrandArchitect extends Card {

    public GrandArchitect() {
        // Ability 1: Other blue creatures you control get +1/+1
        addStaticEffect(new StaticBoostEffect(1, 1, Set.of(),
                Subjects.otherCreaturesYouControl(),
                new PermanentColorInPredicate(Set.of(CardColor.BLUE))));

        // Ability 2: {U}: Target artifact creature becomes blue until end of turn
        addActivatedAbility(new ActivatedAbility(
                false, "{U}",
                List.of(BecomeColorsEffect.of(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN)),
                "{U}: Target artifact creature becomes blue until end of turn.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate())),
                        "Target must be an artifact creature")
        ));

        // Ability 3: Tap an untapped blue creature you control: Add {C}{C}
        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentColorInPredicate(Set.of(CardColor.BLUE)))))
                                .withDescription("blue creature"),
                        new AwardRestrictedManaEffect(ManaColor.COLORLESS, 2, new ManaRestriction.ArtifactSpells())),
                "Tap an untapped blue creature you control: Add {C}{C}. Spend this mana only to cast artifact spells or activate abilities of artifacts."
        ));
    }
}
