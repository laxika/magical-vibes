package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "203")
public class SaheeliConsulOfOversight extends Card {

    public SaheeliConsulOfOversight() {
        // Whenever you scry or surveil, create a 1/1 colorless Thopter artifact creature token with flying.
        // This ability triggers only once each turn.
        addTrigger(List.of(Triggers.youScry(), Triggers.youSurveil()),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER).withTypes(CardType.ARTIFACT)
                        .withKeywords(Keyword.FLYING));
    }
}
