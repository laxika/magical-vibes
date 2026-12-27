package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.SourceCardInGraveyard;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceCardFromExileToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YSOS", collectorNumber = "24")
public class PhoenixOfIteration extends Card {

    private static final CardAnyOfPredicate INSTANT_OR_SORCERY = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.INSTANT),
            new CardTypePredicate(CardType.SORCERY)));

    public PhoenixOfIteration() {
        addTrigger(Triggers.youCastSpell().withFilter(INSTANT_OR_SORCERY), opusEffects().toArray(CardEffect[]::new));
        addTrigger(new TriggerCondition(Triggers.youCastSpell().withFilter(INSTANT_OR_SORCERY), AbilityZones.GRAVEYARD),
                TriggerOptions.DEFAULT,
                new SequenceEffect(opusEffects()));
    }

    private static List<CardEffect> opusEffects() {
        return List.of(
                PerpetuallyBoostCardEffect.toCards(Subjects.sourceObjectCard(), 1, 1),
                new ConditionalEffect(
                        new AllOf(List.of(
                                Conditions.manaSpentOnThatSpellAtLeast(5),
                                new AnyOf(List.of(new SourceIsOnBattlefield(), new SourceCardInGraveyard())))),
                        new MayEffect(
                                SequenceEffect.of(
                                        new ExileTargetPermanentEffect(Subjects.source()),
                                        ExileCardsEffect.cards(Subjects.sourceCard()),
                                        new ReturnSourceCardFromExileToBattlefieldEffect(true)),
                                "Exile Phoenix of Iteration, then return it to the battlefield tapped?")));
    }
}
