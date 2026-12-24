package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "BOT", collectorNumber = "11")
@CardRegistration(set = "BOT", collectorNumber = "25")
public class GoldbugHumanitysAlly extends Card {

    public GoldbugHumanitysAlly() {
        setBackFaceCard(new GoldbugScrappyScout());
        addCastingOption(AlternateHandCast.moreThanMeetsTheEye("{W}{U}"));

        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.controlledBy(Subjects.you(),
                new PermanentAllOfPredicate(List.of(new PermanentHasSubtypePredicate(CardSubtype.HUMAN),
                        new PermanentIsAttackingPredicate())))).combatOnly());
        addTrigger(Triggers.youCastSpell().nthThisTurn(2), new TransformSelfEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "GoldbugScrappyScout";
    }
}
