package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDSK", collectorNumber = "7")
public class FearOfRidicule extends Card {

    public FearOfRidicule() {
        PermanentPredicate enchantmentCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsEnchantmentPredicate(),
                new PermanentIsCreaturePredicate()
        ));

        addStaticEffect(new GrantKeywordEffect(
                Keyword.MENACE, Subjects.creaturesYouControl(), enchantmentCreature));

        CreateTokenCopyOfTargetPermanentEffect tokenCopy = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(CopyExceptions.onlyA(CardType.ENCHANTMENT, CardType.CREATURE).alsoWithBasePowerToughness(1, 1));
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer().withFilter(enchantmentCreature),
                SequenceEffect.of(
                        ExileCardAtRandomEffect.fromLibrary(Subjects.triggeringPlayer(),
                                new CardTypePredicate(CardType.CREATURE)),
                        CreateTokenCopyOfCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE), tokenCopy)));
    }
}
