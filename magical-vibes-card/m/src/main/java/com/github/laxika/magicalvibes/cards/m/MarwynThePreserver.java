package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "263")
public class MarwynThePreserver extends Card {

    public MarwynThePreserver() {
        // Lands you control have hexproof.
        addStaticEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.landsYouControl()));

        // {2}: Return target land card from your graveyard to your hand.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .filter(new CardTypePredicate(CardType.LAND))
                        .targetGraveyard(true)
                        .build()),
                "{2}: Return target land card from your graveyard to your hand."
        ));
    }
}
