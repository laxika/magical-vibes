package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCI", collectorNumber = "96")
public class CanonizedInBlood extends Card {

    public CanonizedInBlood() {
        target(TargetFilters.creatureYouControl()).addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.descendedThisTurn()),
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{B}{B}",
                List.of(
                        new SacrificeSelfCost(),
                        CreateTokenEffect.creature("Vampire Demon", 4, 3, List.of(CardColor.WHITE, CardColor.BLACK),
                                CardSubtype.VAMPIRE, CardSubtype.DEMON)
                                .withKeywords(Keyword.FLYING)
                ),
                "{5}{B}{B}, Sacrifice this enchantment: Create a 4/3 white and black Vampire Demon creature token with flying."
        ));
    }
}
