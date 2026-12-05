package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerShufflesZonesIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleControllerHandAndGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "YBLB", collectorNumber = "5")
public class ArchivalWhorl extends Card {

    public ArchivalWhorl() {
        addStaticEffect(new GiftEffect());
        addSpellEffect(new ConditionalEffect(new GiftPromised(),
                ConjureCardsEffect.named("WOT", "25", ConjureDestination.ontoBattlefield())
                        .conjuredBy(Subjects.giftOpponent())));
        addSpellEffect(new ShuffleControllerHandAndGraveyardIntoLibraryEffect());
        addSpellEffect(new DrawCardEffect(7));
        addSpellEffect(new ConditionalEffect(new NotCondition(new GiftPromised()),
                EachPlayerShufflesZonesIntoLibraryEffect.handsAndGraveyardsOf(Subjects.eachOpponent())));
        addSpellEffect(new ConditionalEffect(new NotCondition(new GiftPromised()),
                new DrawCardEffect(7, Subjects.eachOpponent())));
    }
}
