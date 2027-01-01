package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BecomeChosenCreatureTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "LGN", collectorNumber = "46")
public class MistformSliver extends Card {

    public MistformSliver() {
        ActivatedAbility becomeCreatureType = new ActivatedAbility(
                false,
                "{1}",
                List.of(ChooseSubtypeAtResolutionEffect.creatureType(),
                        new BecomeChosenCreatureTypeEffect(Subjects.source(), true, Duration.UNTIL_END_OF_TURN)),
                "{1}: This permanent becomes the creature type of your choice in addition to its other types until end of turn."
        );
        addStaticEffect(new GrantActivatedAbilityEffect(
                becomeCreatureType,
                Subjects.otherPermanents(),
                new PermanentHasSubtypePredicate(CardSubtype.SLIVER)
        ));
        addStaticEffect(new GrantActivatedAbilityEffect(
                becomeCreatureType,
                Subjects.source(),
                new PermanentHasSubtypePredicate(CardSubtype.SLIVER)
        ));
    }
}
