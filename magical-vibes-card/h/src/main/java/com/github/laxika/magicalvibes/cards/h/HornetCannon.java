package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ScheduleCreatedPermanentsEffect;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;

import java.util.List;

@CardRegistration(set = "STH", collectorNumber = "136")
@CardRegistration(set = "DDE", collectorNumber = "28")
public class HornetCannon extends Card {

    public HornetCannon() {
        CreateTokenEffect hornetToken = CreateTokenEffect.colorlessCreature("Hornet", 1, 1, CardSubtype.INSECT)
                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING, Keyword.HASTE);

        addActivatedAbility(new ActivatedAbility(
                true, "{3}", List.of(hornetToken,
                        new ScheduleCreatedPermanentsEffect(DelayedPermanentActionKind.DESTROY_AT_END_STEP)),
                "{3}, {T}: Create a 1/1 colorless Insect artifact creature token with flying and haste named Hornet. Destroy it at the beginning of the next end step."));
    }
}
