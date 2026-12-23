package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MAT", collectorNumber = "1")
@CardRegistration(set = "MAT", collectorNumber = "51")
@CardRegistration(set = "MAT", collectorNumber = "101")
@CardRegistration(set = "MAT", collectorNumber = "186")
public class CoppercoatVanguard extends Card {

    public CoppercoatVanguard() {
        var humanFilter = new PermanentHasSubtypePredicate(CardSubtype.HUMAN);

        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.otherCreaturesYouControl(), humanFilter));
        addStaticEffect(new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPays(1)),
                Subjects.otherPermanentsYouControl(),
                humanFilter));
    }
}
