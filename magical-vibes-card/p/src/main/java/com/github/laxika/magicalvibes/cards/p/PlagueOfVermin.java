package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerPaysAnyManaEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "SHM", collectorNumber = "73")
@CardRegistration(set = "PZA", collectorNumber = "7")
public class PlagueOfVermin extends Card {

    public PlagueOfVermin() {
        addSpellEffect(RepeatEffect.untilNoOne(StepKind.PAY_LIFE, new EachPlayerPaysAnyManaEffect(true,
                Subjects.eachPlayer(), EachPlayerPaysAnyManaEffect.Resource.LIFE)));
        addSpellEffect(new CreateTokenEffect("Rat", 1, 1, CardColor.BLACK, List.of(CardSubtype.RAT), Set.of(), Set.of())
                .withAmount(AmountThisWay.lifePaid().controlledByYou())
                .forController(Subjects.eachPlayer()));
    }
}
