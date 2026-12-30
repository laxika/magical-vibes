package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "110")
public class MerchantOfManyHats extends Card {

    public MerchantOfManyHats() {
        // {2}{B}: Return Merchant of Many Hats from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{2}{B}: Return Merchant of Many Hats from your graveyard to your hand."
        ));
    }
}
