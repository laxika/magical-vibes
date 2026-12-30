package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "SOI", collectorNumber = "271")
@CardRegistration(set = "DSC", collectorNumber = "272")
@CardRegistration(set = "TDC", collectorNumber = "359")
@CardRegistration(set = "MKC", collectorNumber = "259")
@CardRegistration(set = "C19", collectorNumber = "240")
public class DrownyardTemple extends Card {

    public DrownyardTemple() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {3}: Return this card from your graveyard to the battlefield tapped.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped()),
                "{3}: Return this card from your graveyard to the battlefield tapped."
        ));
    }
}
