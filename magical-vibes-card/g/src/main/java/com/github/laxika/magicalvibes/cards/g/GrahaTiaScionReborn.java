package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FIC", collectorNumber = "3")
@CardRegistration(set = "FIC", collectorNumber = "172")
@CardRegistration(set = "FIC", collectorNumber = "203")
@CardRegistration(set = "FIC", collectorNumber = "211")
@CardRegistration(set = "FIC", collectorNumber = "222")
public class GrahaTiaScionReborn extends Card {

    public GrahaTiaScionReborn() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.DO_ONLY_ONCE_EACH_TURN),
                UnlessPaysEffect.youMayPayLife(new TargetSpellManaValue(), heroToken())
                        .withPrompt("Pay life equal to that spell's mana value to create a Hero token?"));
    }

    private static SequenceEffect heroToken() {
        return SequenceEffect.of(
                CreateTokenEffect.colorlessCreature("Hero", 1, 1, CardSubtype.HERO),
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE,
                        new TargetSpellManaValue()));
    }
}
