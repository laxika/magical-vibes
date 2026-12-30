package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "AKH", collectorNumber = "97")
@CardRegistration(set = "AKR", collectorNumber = "111")
@CardRegistration(set = "SLD", collectorNumber = "232")
@CardRegistration(set = "MIC", collectorNumber = "121")
@CardRegistration(set = "M3C", collectorNumber = "200")
@CardRegistration(set = "DRC", collectorNumber = "94")
public class LilianaDeathsMajesty extends Card {

    public LilianaDeathsMajesty() {
        // +1: Create a 2/2 black Zombie creature token. Mill two cards.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(
                        new CreateTokenEffect(1, "Zombie", 2, 2,
                                CardColor.BLACK, List.of(CardSubtype.ZOMBIE), Set.of(), Set.of()),
                        new MillEffect(2, Subjects.you())
                ),
                "+1: Create a 2/2 black Zombie creature token. Mill two cards."
        ));

        // −3: Return target creature card from your graveyard to the battlefield.
        //     That creature is a black Zombie in addition to its other colors and types.
        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                        CardType.CREATURE))
                        .enteringWith(
                                new GrantColorEffect(CardColor.BLACK, Subjects.target()),
                                new GrantSubtypeEffect(CardSubtype.ZOMBIE, Subjects.target()))),
                "−3: Return target creature card from your graveyard to the battlefield. That creature is a black Zombie in addition to its other colors and types."
        ));

        // −7: Destroy all non-Zombie creatures.
        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(DestroyTargetPermanentEffect.all(new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE))
                )))),
                "−7: Destroy all non-Zombie creatures."
        ));
    }
}
