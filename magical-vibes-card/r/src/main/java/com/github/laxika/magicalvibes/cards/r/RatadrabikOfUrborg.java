package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DMU", collectorNumber = "213")
public class RatadrabikOfUrborg extends Card {

    private static final CreateTokenCopyOfTargetPermanentEffect LEGENDARY_DEATH_COPY =
            CreateTokenCopyOfTargetPermanentEffect.ofTriggeringPermanent().except(CopyExceptions.withSubtypes(CardSubtype.ZOMBIE)
                    .alsoNotLegendary().alsoWithBasePowerToughness(2, 2).alsoColored(CardColor.BLACK));

    public RatadrabikOfUrborg() {
        // Ward {2}.
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));

        addStaticEffect(new GrantKeywordEffect(
                Keyword.VIGILANCE,
                Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE)));
        addTrigger(Triggers.creatureDies(
                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY),
                        ObjectRelation.ANOTHER_YOU_CONTROL),
                LEGENDARY_DEATH_COPY);
    }
}
