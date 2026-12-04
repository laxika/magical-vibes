package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ManaValueBound;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SNC", collectorNumber = "162")
public class VivienOnTheHunt extends Card {

    public VivienOnTheHunt() {
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(new MayEffect(
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                        new SearchLibraryEffect(new CardTypePredicate(CardType.CREATURE),
                                                LibrarySearchDestination.BATTLEFIELD,
                                                new ManaValueBound(AmountThisWay.sacrificedManaValue(), true, 1)))),
                        "Sacrifice a creature?")),
                "+2: You may sacrifice a creature. If you do, search your library for a creature card "
                        + "with mana value equal to 1 plus the sacrificed creature's mana value, put it "
                        + "onto the battlefield, then shuffle."
        ));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(SequenceEffect.of(
                        new MillEffect(5, Subjects.you()),
                        ChooseCardEffect.upTo(
                                Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)), Integer.MAX_VALUE,
                                "creature cards milled this way"),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))),
                "+1: Mill five cards, then put any number of creature cards milled this way into your hand."
        ));

        addActivatedAbility(new ActivatedAbility(
                -1,
                List.of(new CreateTokenEffect(
                        "Rhino", 4, 4, CardColor.GREEN,
                        List.of(CardSubtype.RHINO, CardSubtype.WARRIOR), Set.of(), Set.of())),
                "−1: Create a 4/4 green Rhino Warrior creature token."
        ));
    }
}
