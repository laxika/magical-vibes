package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "WAR", collectorNumber = "180")
@CardRegistration(set = "SLD", collectorNumber = "519")
public class VivienChampionOfTheWilds extends Card {

    public VivienChampionOfTheWilds() {
        addStaticEffect(new GrantFlashToCardTypeEffect(new CardTypePredicate(CardType.CREATURE)));

        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(new GrantKeywordEffect(
                        Set.of(Keyword.REACH, Keyword.VIGILANCE),
                        Subjects.target(), Duration.UNTIL_YOUR_NEXT_TURN)),
                "+1: Until your next turn, up to one target creature gains reach and vigilance.",
                TargetFilters.creature(), +1, null, null,
                List.of(), 0, 1));

        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(3, Subjects.you()),
                        ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                                .pickingInSearchWindow("Exile one card face down. Put the rest on the bottom of your "
                                        + "library in any order."),
                        ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK),
                        PutCardsIntoLibraryEffect.onBottom(Subjects.theRest(StepKind.LOOK)),
                        AllowPlayCardsFromExileEffect.whileExiled(Subjects.cardsThisWay(StepKind.EXILE))
                                .mayOnlyCast(new CardTypePredicate(CardType.CREATURE))),
                "−2: Look at the top three cards of your library. Exile one face down and put the rest "
                        + "on the bottom of your library in any order. For as long as it remains exiled, "
                        + "you may cast it if it's a creature spell."));
    }
}
