package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "201")
@CardRegistration(set = "TSR", collectorNumber = "210")
public class Hypergenesis extends Card {

    public Hypergenesis() {
        addSpellEffect(RepeatEffect.untilNoOne(StepKind.RETURN,
                RepeatEffect.forEachPlayerStartingWithYou(PutCardsOntoBattlefieldEffect.fromHandsOf(
                        Subjects.triggeringPlayer(), new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.ARTIFACT),
                                new CardTypePredicate(CardType.CREATURE),
                                new CardTypePredicate(CardType.ENCHANTMENT),
                                new CardTypePredicate(CardType.LAND))),
                        "an artifact, creature, enchantment, or land card"))));
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{1}{G}{G}",
                List.of(),
                "Suspend 3—{1}{G}{G}",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withSuspendsSourceFromHand(3));
    }
}
