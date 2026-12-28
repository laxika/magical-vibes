package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M21", collectorNumber = "135")
@CardRegistration(set = "M21", collectorNumber = "283")
@CardRegistration(set = "M21", collectorNumber = "301")
public class ChandraHeartOfFire extends Card {

    public ChandraHeartOfFire() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(
                        new DiscardEffect(new CardsInHand(CountScope.CONTROLLER), Subjects.you()),
                        new ExileTopCardMayPlayThisTurnEffect(3, false)
                ),
                "+1: Discard your hand, then exile the top three cards of your library. Until end of turn, you may play cards exiled this way."
        ));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(DealDamageEffect.toAnyTarget(2)),
                "+1: Chandra deals 2 damage to any target."
        ));

        CardPredicate redSpells = new CardAllOfPredicate(List.of(
                new CardColorPredicate(CardColor.RED),
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY)))));
        addActivatedAbility(new ActivatedAbility(
                -9,
                List.of(
                        ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(redSpells), Integer.MAX_VALUE,
                                "red instant and/or sorcery cards from your graveyard to exile"),
                        new SearchLibraryEffect(new CardsInLibrary(CountScope.CONTROLLER), redSpells,
                                LibrarySearchDestination.KEEP_IN_LIBRARY).withoutShuffle(),
                        ExileCardsEffect.cards(Subjects.allOf(
                                Subjects.cardsThisWay(StepKind.CHOOSE), Subjects.foundThisWay())),
                        new ShuffleLibraryEffect(Subjects.you()),
                        AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast(),
                        new AwardManaEffect(ManaColor.RED, 6)
                ),
                "−9: Search your graveyard and library for any number of red instant and/or sorcery cards, exile them, then shuffle. You may cast them this turn. Add six {R}."
        ));
    }
}
