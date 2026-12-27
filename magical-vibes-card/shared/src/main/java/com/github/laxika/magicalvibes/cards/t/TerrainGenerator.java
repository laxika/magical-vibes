package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "NEM", collectorNumber = "143")
@CardRegistration(set = "DD2", collectorNumber = "29")
@CardRegistration(set = "JVC", collectorNumber = "29")
@CardRegistration(set = "EOS", collectorNumber = "43")
@CardRegistration(set = "EOS", collectorNumber = "88")
@CardRegistration(set = "EOS", collectorNumber = "133")
@CardRegistration(set = "EOS", collectorNumber = "178")
public class TerrainGenerator extends Card {

    public TerrainGenerator() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHandTapped(CardPredicateUtils.basicLand(), "a basic land card"),
                        "Put a basic land card from your hand onto the battlefield tapped?"
                )),
                "{2}, {T}: You may put a basic land card from your hand onto the battlefield tapped."
        ));
    }
}
