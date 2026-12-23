package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCyclingPredicate;

@CardRegistration(set = "HOU", collectorNumber = "158")
@CardRegistration(set = "AKR", collectorNumber = "268")
@CardRegistration(set = "C20", collectorNumber = "236")
public class AbandonedSarcophagus extends Card {

    public AbandonedSarcophagus() {
        // You may cast spells that have a cycling ability from your graveyard.
        addStaticEffect(new CastSpellsFromGraveyardEffect(new CardHasCyclingPredicate()));
        // If a card that has a cycling ability would be put into your graveyard from anywhere
        // and it wasn't cycled, exile it instead. A permanent that lost cycling on the battlefield isn't exiled.
        addStaticEffect(GraveyardExileReplacementEffect.permanentsAndCards(
                GraveyardExileReplacementEffect.Graveyards.YOURS,
                new PermanentHasCyclingPredicate(), new CardHasCyclingPredicate()).unlessCycled());
    }
}
