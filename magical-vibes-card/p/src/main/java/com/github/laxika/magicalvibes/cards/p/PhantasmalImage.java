package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "M12", collectorNumber = "72")
@CardRegistration(set = "MM3", collectorNumber = "46")
@CardRegistration(set = "SLD", collectorNumber = "2306")
@CardRegistration(set = "SPG", collectorNumber = "67")
@CardRegistration(set = "AFC", collectorNumber = "89")
public class PhantasmalImage extends Card {

    public PhantasmalImage() {
        // You may have this creature enter as a copy of any creature on the battlefield, except it's
        // an Illusion in addition to its other types and it has "When this creature becomes the
        // target of a spell or ability, sacrifice it."
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withSubtypes(CardSubtype.ILLUSION)
                        .alsoWithAbilities(new TriggeredAbility(Triggers.becomesTargetOfSpellOrAbility(),
                                new SacrificeSelfEffect()))));
    }
}
