package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "739")
@CardRegistration(set = "CMM", collectorNumber = "769")
public class ComposerOfSpring extends Card {

    private static final String LAND_PROMPT = "Put a land card from your hand onto the battlefield tapped?";
    private static final String CREATURE_OR_LAND_PROMPT =
            "Put a creature or land card from your hand onto the battlefield tapped?";

    public ComposerOfSpring() {
        Condition sixEnchantments = Conditions.controlsAtLeast(6, new PermanentIsEnchantmentPredicate());
        CardEffect land = PutCardsOntoBattlefieldEffect.fromYourHandTapped(
                new CardTypePredicate(CardType.LAND), "a land card");
        CardEffect creatureOrLand = PutCardsOntoBattlefieldEffect.fromYourHandTapped(
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardTypePredicate(CardType.LAND))), "a creature or land card");

        addTrigger(Triggers.enters(Triggers.ENCHANTMENT, ObjectRelation.YOU_CONTROL), SequenceEffect.of(
                new ConditionalEffect(sixEnchantments,
                        new MayEffect(creatureOrLand, CREATURE_OR_LAND_PROMPT)),
                new ConditionalEffect(new NotCondition(sixEnchantments),
                        new MayEffect(land, LAND_PROMPT))));
    }
}
