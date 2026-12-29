package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilitiesOfCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BLC", collectorNumber = "17")
@CardRegistration(set = "BLC", collectorNumber = "52")
public class HazelsBrewmaster extends Card {

    public HazelsBrewmaster() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cardsWithSource(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                CreateTokenEffect.ofFoodToken(1));
        addTrigger(Triggers.attacks(),
                ExileCardsEffect.cardsWithSource(Subjects.targetGraveyardCards(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                CreateTokenEffect.ofFoodToken(1));
        addStaticEffect(new GrantActivatedAbilitiesOfCardsExiledWithSourceEffect(
                CardType.CREATURE, Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.FOOD)));
    }
}
