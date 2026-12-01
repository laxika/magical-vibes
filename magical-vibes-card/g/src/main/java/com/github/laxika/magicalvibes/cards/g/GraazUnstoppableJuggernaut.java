package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;


@CardRegistration(set = "ONE", collectorNumber = "229")
@CardRegistration(set = "FDC", collectorNumber = "260")
public class GraazUnstoppableJuggernaut extends Card {

    public GraazUnstoppableJuggernaut() {
        addStaticEffect(new MustAttackEffect(
                Subjects.creaturesYouControl(), new PermanentHasSubtypePredicate(CardSubtype.JUGGERNAUT)));
        addStaticEffect(new GrantNonAbilityEffectEffect(
                new CantBeBlockedByCreaturesMatchingPredicateEffect(
                        new PermanentHasSubtypePredicate(CardSubtype.WALL)),
                Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.JUGGERNAUT)));
        GrantSubtypeEffect becomeJuggernauts = new GrantSubtypeEffect(CardSubtype.JUGGERNAUT, Subjects.otherCreaturesYouControl());
        addStaticEffect(new SetBasePowerToughnessEffect(5, 3, Subjects.otherCreaturesYouControl())
                .partOfSameAbilityAs(becomeJuggernauts));
        addStaticEffect(becomeJuggernauts);
    }
}
