package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.PlaneswalkerTypesAmongControlledPlaneswalkers;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ProliferateEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "276")
public class TamThePossibility extends Card {

    public TamThePossibility() {
        // Planeswalker spells you cast cost {1} less to cast.
        addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(
                new CardTypePredicate(CardType.PLANESWALKER), 1, CostModificationScope.SELF));

        // {W}{U}{B}{R}{G}, {T}: Proliferate X times, where X is the number of planeswalker types
        // among planeswalkers you control.
        addActivatedAbility(new ActivatedAbility(true, "{W}{U}{B}{R}{G}",
                List.of(new ProliferateEffect(new PlaneswalkerTypesAmongControlledPlaneswalkers())),
                "{W}{U}{B}{R}{G}, {T}: Proliferate X times, where X is the number of planeswalker types among planeswalkers you control."));
    }
}
