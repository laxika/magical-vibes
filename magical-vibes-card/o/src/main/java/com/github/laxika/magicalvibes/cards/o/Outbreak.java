package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;

import java.util.List;

@CardRegistration(set = "PCY", collectorNumber = "71")
public class Outbreak extends Card {

    public Outbreak() {
        addCastingOption(new AlternateHandCast(List.of(
                new DiscardCardCastingCost(new CardSubtypePredicate(CardSubtype.SWAMP), "a Swamp card"))));
        addSpellEffect(new ChooseCreatureTypeAtResolutionEffect());
        addSpellEffect(BoostEffect.allCreatures(-1, -1, new PermanentHasTypeChosenThisResolutionPredicate()));
    }
}
