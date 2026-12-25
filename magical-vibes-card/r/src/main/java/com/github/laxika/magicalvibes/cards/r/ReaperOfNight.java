package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.h.HarvestFear;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ELD", collectorNumber = "102")
@CardRegistration(set = "ELD", collectorNumber = "289")
public class ReaperOfNight extends Card {

    public ReaperOfNight() {
        setBackFaceCard(new HarvestFear());
        addCastingOption(new AdventureCast("{3}{B}"));
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.defendingPlayer(Conditions.cardsInHandAtMost(2))),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source()));
    }

    @Override
    public String getBackFaceClassName() {
        return "HarvestFear";
    }
}
