package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "FRA", collectorNumber = "205")
public class ThaliaTheSurvivor extends Card {

    public ThaliaTheSurvivor() {
        // Noncreature spells your opponents cast cost {1} more to cast.
        addStaticEffect(new IncreaseSpellCostEffect(
                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)), 1, CostModificationScope.OPPONENT));
    }
}
