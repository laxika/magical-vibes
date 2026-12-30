package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;

import java.util.List;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "10E", collectorNumber = "30")
@CardRegistration(set = "JUD", collectorNumber = "15")
public class NomadMythmaker extends Card {

    public NomadMythmaker() {
        addActivatedAbility(new ActivatedAbility(true, "{W}", List.of(
                PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardIsAuraPredicate())
                        .attachedTo(Subjects.creaturesYouControl())), "{W}, {T}: Put target Aura card from a graveyard onto the battlefield under your control attached to a creature you control."));
    }
}
