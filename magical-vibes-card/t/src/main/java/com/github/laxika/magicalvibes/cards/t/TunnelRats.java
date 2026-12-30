package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "TMT", collectorNumber = "84")
public class TunnelRats extends Card {

    public TunnelRats() {
        // {4}{B}: Return this card from your graveyard to the battlefield tapped.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{4}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped()),
                "{4}{B}: Return this card from your graveyard to the battlefield tapped."
        ));
    }
}
