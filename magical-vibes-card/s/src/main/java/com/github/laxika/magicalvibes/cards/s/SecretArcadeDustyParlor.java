package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.condition.SourceRoomDoorUnlocked;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DSC", collectorNumber = "10")
public class SecretArcadeDustyParlor extends Card {

    public SecretArcadeDustyParlor() {
        setRoomDoorManaCosts(List.of("{4}{W}", "{2}{W}"));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Secret Arcade", List.of())
                        .withManaCost("{4}{W}"),
                new ChooseOneEffect.ChooseOneOption("Dusty Parlor", List.of())
                        .withManaCost("{2}{W}")
        )));

        addStaticEffect(new ConditionalEffect(
                new SourceRoomDoorUnlocked(0),
                new GrantCardTypeEffect(CardType.ENCHANTMENT, Subjects.permanentsYouControl(),
                        new PermanentNotPredicate(new PermanentIsLandPredicate()),
                        Subjects.cardsOutsideTheBattlefield(null, Subjects.you(), new CardIsPermanentPredicate()))));

        target(TargetFilters.creature(), 0, 1).addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardTypePredicate(CardType.ENCHANTMENT)),
                TriggerOptions.DEFAULT.withEventCondition(new SourceRoomDoorUnlocked(1)),
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new TargetSpellManaValue()));
    }
}
