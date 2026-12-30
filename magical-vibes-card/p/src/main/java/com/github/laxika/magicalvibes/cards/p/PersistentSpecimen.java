package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "125")
@CardRegistration(set = "DBL", collectorNumber = "392")
public class PersistentSpecimen extends Card {

    public PersistentSpecimen() {
        // {2}{B}: Return this card from your graveyard to the battlefield tapped.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped()),
                "{2}{B}: Return this card from your graveyard to the battlefield tapped."
        ));
    }
}
