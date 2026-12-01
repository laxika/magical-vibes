package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "FEM", collectorNumber = "43")
@CardRegistration(set = "FEM", collectorNumber = "148")
@CardRegistration(set = "ME2", collectorNumber = "111")
public class SoulExchange extends Card {

    public SoulExchange() {
        addCastingCost(new ExilePermanentCost(new PermanentIsCreaturePredicate(), "a creature", false));
        addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                .filter(new CardTypePredicate(CardType.CREATURE))
                .targetGraveyard(true)
                .plusOneCountersIfExiledCostCardHasSubtype(CardSubtype.THRULL)
                .counterIfExiledCostCardHasSubtype(CounterType.PLUS_TWO_PLUS_TWO)
                .counterCountIfExiledCostCardHasSubtype(1)
                .build());
    }
}
