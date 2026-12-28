package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CantCastSpellTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "STX", collectorNumber = "253")
@CardRegistration(set = "SPG", collectorNumber = "157")
public class CodieVociferousCodex extends Card {

    private static final CardPredicate LESSER_INSTANT_OR_SORCERY = new CardAllOfPredicate(List.of(
            new CardAnyOfPredicate(List.of(
                    new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY))),
            new CardManaValueAtMostAmountPredicate(new Sum(new TargetSpellManaValue(), new Fixed(-1)))));
    private static final CardSubject THAT_CARD =
            Subjects.cardsThisWay(StepKind.EXILE, LESSER_INSTANT_OR_SORCERY);

    public CodieVociferousCodex() {
        addStaticEffect(new CantCastSpellTypeEffect(Set.of(
                CardType.ARTIFACT,
                CardType.BATTLE,
                CardType.CREATURE,
                CardType.ENCHANTMENT,
                CardType.PLANESWALKER)));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(
                        new AwardManaEffect(ManaColor.WHITE),
                        new AwardManaEffect(ManaColor.BLUE),
                        new AwardManaEffect(ManaColor.BLACK),
                        new AwardManaEffect(ManaColor.RED),
                        new AwardManaEffect(ManaColor.GREEN),
                        RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                                null, List.of(
                                        new ExileCardsFromTopUntilEffect(Subjects.you(),
                                                LESSER_INSTANT_OR_SORCERY).withSource(),
                                        AllowPlayCardsFromExileEffect.thisTurn(THAT_CARD)
                                                .withoutPayingManaCost().mayOnlyCast(),
                                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.except(
                                                Subjects.cardsThisWay(StepKind.EXILE), THAT_CARD))))),
                "{4}, {T}: Add {W}{U}{B}{R}{G}. When you next cast a spell this turn, exile cards from the top of your library until you exile an instant or sorcery card with lesser mana value. Until end of turn, you may cast that card without paying its mana cost. Put each other card exiled this way on the bottom of your library in a random order."));
    }
}
