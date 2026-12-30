package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "152")
@CardRegistration(set = "MIC", collectorNumber = "120")
@CardRegistration(set = "SCD", collectorNumber = "79")
public class GravespawnSovereign extends Card {

    public GravespawnSovereign() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new TapMultiplePermanentsCost(5, new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE)),
                        PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(
                                CardType.CREATURE))),
                "Tap five untapped Zombies you control: Put target creature card from a graveyard onto the battlefield under your control."
        ));
    }
}
