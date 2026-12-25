package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.LifeLostThisTurn;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "211")
@CardRegistration(set = "WOE", collectorNumber = "300")
public class RowanScionOfWar extends Card {

    public RowanScionOfWar() {
        CardAnyOfPredicate blackOrRed = new CardAnyOfPredicate(List.of(
                new CardColorPredicate(CardColor.BLACK),
                new CardColorPredicate(CardColor.RED)));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new ReduceCastCostForMatchingSpellsEffect(blackOrRed,
                                new LifeLostThisTurn(CountScope.CONTROLLER), CostModificationScope.SELF))),
                "{T}: Spells you cast this turn that are black and/or red cost {X} less to cast, "
                        + "where X is the amount of life you lost this turn. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
