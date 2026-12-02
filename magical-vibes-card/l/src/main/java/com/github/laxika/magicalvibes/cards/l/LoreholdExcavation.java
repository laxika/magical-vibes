package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "STX", collectorNumber = "200")
public class LoreholdExcavation extends Card {

    public LoreholdExcavation() {
        // At the beginning of your end step, mill a card. If a land card was milled this way,
        // you gain 1 life. Otherwise, this enchantment deals 1 damage to each opponent.
        HappenedThisWay landMilled = HappenedThisWay.toACard(StepKind.MILL, new CardTypePredicate(CardType.LAND));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new MillEffect(1, Subjects.you()),
                new ConditionalEffect(landMilled, new GainLifeEffect(1)),
                new ConditionalEffect(new NotCondition(landMilled), DealDamageEffect.to(Subjects.eachOpponent(), 1)));

        // {5}, Exile a creature card from your graveyard: Create a tapped 3/2 red and white Spirit
        // creature token.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}",
                List.of(
                        ExileCardsFromGraveyardCost.one(CardType.CREATURE),
                        new CreateTokenEffect(
                                CardType.CREATURE,
                                1,
                                "Spirit",
                                3,
                                2,
                                CardColor.RED,
                                Set.of(CardColor.RED, CardColor.WHITE),
                                List.of(CardSubtype.SPIRIT),
                                Set.of(),
                                Set.of(),
                                false,
                                true,
                                List.of(),
                                List.of(),
                                false,
                                false,
                                false,
                                0,
                                Set.of())
                ),
                "{5}, Exile a creature card from your graveyard: Create a tapped 3/2 red and white Spirit creature token."
        ));
    }
}
