package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "109")
public class ProjectDeathlokSoldier extends Card {

    public ProjectDeathlokSoldier() {
        // {2}{B}: Return this card from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "{2}{B}: Return this card from your graveyard to your hand."
        ));
    }
}
