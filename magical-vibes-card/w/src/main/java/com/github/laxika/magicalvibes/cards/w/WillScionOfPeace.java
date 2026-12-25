package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "218")
@CardRegistration(set = "WOE", collectorNumber = "302")
public class WillScionOfPeace extends Card {

    public WillScionOfPeace() {
        CardAnyOfPredicate whiteOrBlue = new CardAnyOfPredicate(List.of(
                new CardColorPredicate(CardColor.WHITE),
                new CardColorPredicate(CardColor.BLUE)));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new ReduceCastCostForMatchingSpellsEffect(whiteOrBlue,
                                new LifeGainedThisTurn(CountScope.CONTROLLER), CostModificationScope.SELF))),
                "{T}: Spells you cast this turn that are white and/or blue cost {X} less to cast, "
                        + "where X is the amount of life you gained this turn. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
