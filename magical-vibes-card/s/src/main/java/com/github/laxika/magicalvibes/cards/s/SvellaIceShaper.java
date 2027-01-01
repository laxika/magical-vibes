package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "230")
@CardRegistration(set = "KHM", collectorNumber = "331")
public class SvellaIceShaper extends Card {

    public SvellaIceShaper() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}",
                List.of(CreateTokenEffect.artifact("Icy Manalith").withSupertypes(CardSupertype.SNOW)
                        .withActivatedAbilities(List.of(new ActivatedAbility(
                                true,
                                null,
                                List.of(new AwardAnyColorManaEffect()),
                                "{T}: Add one mana of any color.")))),
                "{3}, {T}: Create a colorless snow artifact token named Icy Manalith with "
                        + "\"{T}: Add one mana of any color.\""));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{6}{R}{G}",
                List.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()),
                        CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.LOOK)),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.LOOK))),
                "{6}{R}{G}, {T}: Look at the top four cards of your library. You may cast a spell "
                        + "from among them without paying its mana cost. Put the rest on the bottom "
                        + "of your library in a random order."));
    }
}
