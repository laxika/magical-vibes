package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "195")
public class NarsetOfTheAncientWay extends Card {

    public NarsetOfTheAncientWay() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(
                        new GainLifeEffect(2),
                        new AwardRestrictedManaOfColorsEffect(
                                List.of(ManaColor.BLUE, ManaColor.RED, ManaColor.WHITE),
                                new ManaRestriction.NoncreatureSpells())
                ),
                "+1: You gain 2 life. Add {U}, {R}, or {W}. Spend this mana only to cast a noncreature spell."
        ));

        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(
                        new DrawCardEffect(1),
                        new MayEffect(
                                SequenceEffect.of(
                                        new DiscardEffect(1, Subjects.you()),
                                        new ConditionalEffect(
                                                HappenedThisWay.toACard(StepKind.DISCARD,
                                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                                                QueueReflexiveAbilityEffect.withEventValue(
                                                        DealDamageEffect.toTargetCreatureOrPlaneswalker(new EventValue()),
                                                        AmountThisWay.discardedManaValue()))),
                                "Discard a card?")
                ),
                "−2: Draw a card, then you may discard a card. When you discard a nonland card this way, Narset deals damage equal to that card's mana value to target creature or planeswalker."
        ));

        addActivatedAbility(new ActivatedAbility(
                -6,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.youCastSpell()
                                .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                                DealDamageEffect.toAnyTarget(2)),
                        "Whenever you cast a noncreature spell, this emblem deals 2 damage to any target.")),
                "−6: You get an emblem with \"Whenever you cast a noncreature spell, this emblem deals 2 damage to any target.\""
        ));
    }
}
