package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.effect.SkipNextEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "9")
public class Chronosavant extends Card {

    public Chronosavant() {
        // {1}{W}: Return this card from your graveyard to the battlefield tapped.
        // You skip your next turn.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{1}{W}",
                List.of(
                        new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped(),
                        new SkipNextEffect(SkipKind.TURN)
                ),
                "{1}{W}: Return this card from your graveyard to the battlefield tapped. You skip your next turn."
        ));
    }
}
