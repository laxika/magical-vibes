package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "NEO", collectorNumber = "270")
public class MechHangar extends Card {

    public MechHangar() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(AwardAnyColorManaEffect.forSpellSubtypes(
                        1, Set.of(CardSubtype.PILOT, CardSubtype.VEHICLE))),
                "{T}: Add one mana of any color. Spend this mana only to cast a Pilot or Vehicle spell."
        ));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(new AnimatePermanentsEffect(
                        null, null, List.of(), Set.of(), null, Set.of(),
                        Subjects.target(), Duration.UNTIL_END_OF_TURN, null).asArtifactCreature()),
                "{3}, {T}: Target Vehicle becomes an artifact creature until end of turn.",
                new PermanentPredicateTargetFilter(
                        new PermanentHasSubtypePredicate(CardSubtype.VEHICLE),
                        "Target must be a Vehicle")
        ));
    }
}
