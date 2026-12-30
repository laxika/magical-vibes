package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCardTypeChosenThisResolutionPredicate;

@CardRegistration(set = "ISD", collectorNumber = "174")
@CardRegistration(set = "C18", collectorNumber = "137")
public class CreepingRenaissance extends Card {

    public CreepingRenaissance() {
        addSpellEffect(ChooseCardTypeAtResolutionEffect.oneOf(CardType.ARTIFACT, CardType.BATTLE,
                CardType.CREATURE, CardType.ENCHANTMENT, CardType.LAND, CardType.PLANESWALKER));
        addSpellEffect(PutCardsIntoHandEffect.allFromYourGraveyard(
                new CardHasCardTypeChosenThisResolutionPredicate()));
        addCastingOption(new FlashbackCast("{5}{G}{G}"));
    }
}
