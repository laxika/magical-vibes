package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "EMN", collectorNumber = "49")
@CardRegistration(set = "GNT", collectorNumber = "18")
@CardRegistration(set = "SIR", collectorNumber = "54")
@CardRegistration(set = "2X2", collectorNumber = "36")
public class AdvancedStitchwing extends Card {

    public AdvancedStitchwing() {
        // {2}{U}, Discard two cards: Return this card from your graveyard to the battlefield tapped.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{U}",
                List.of(
                        new DiscardCardTypeCost(null, null, 2),
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped()),
                "{2}{U}, Discard two cards: Return this card from your graveyard to the battlefield tapped."
        ));
    }
}
