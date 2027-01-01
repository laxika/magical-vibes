package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.ControllerExperienceCounters;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExperienceCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "C15", collectorNumber = "43")
public class DaxosTheReturned extends Card {

    public DaxosTheReturned() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.ENCHANTMENT)),
                new ExperienceCountersEffect(1));

        CreateTokenEffect spirit =
                CreateTokenEffect.creature("Spirit", 0, 0, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.SPIRIT)
                        .withTypes(CardType.ENCHANTMENT)
                        .withAbilities(List.of(
                        StaticAbility.of(new SetPowerToughnessToAmountEffect(
                        new ControllerExperienceCounters(), new ControllerExperienceCounters()))));
        addActivatedAbility(new ActivatedAbility(false, "{1}{W}{B}", List.of(spirit),
                "{1}{W}{B}: Create a white and black Spirit enchantment creature token. It has \"This creature's power and toughness are each equal to the number of experience counters you have.\""));
    }
}
