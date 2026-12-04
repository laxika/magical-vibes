package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.ControllerCastSpellThisTurn;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "51")
public class HurkylMasterWizard extends Card {

    private static final CardPredicate NONCREATURE = new CardNotPredicate(new CardTypePredicate(CardType.CREATURE));

    public HurkylMasterWizard() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(new ControllerCastSpellThisTurn(NONCREATURE)),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(5)),
                ChooseCardEffect.upToOneOfEach(Subjects.revealedThisWay(),
                                ifCast(CardType.ARTIFACT, "an artifact card"),
                                ifCast(CardType.BATTLE, "a battle card"),
                                ifCast(CardType.ENCHANTMENT, "an enchantment card"),
                                ifCast(CardType.INSTANT, "an instant card"),
                                ifCast(CardType.KINDRED, "a kindred card"),
                                ifCast(CardType.PLANESWALKER, "a planeswalker card"),
                                ifCast(CardType.SORCERY, "a sorcery card"))
                        .offeringEachOnce(),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.revealedThisWay()));
    }

    /** A card of {@code type}, offered while it is a card type among noncreature spells you've cast this turn. */
    private static ChooseCardEffect.Each ifCast(CardType type, String label) {
        CardTypePredicate ofType = new CardTypePredicate(type);
        return new ChooseCardEffect.Each(ofType, label)
                .when(new ControllerCastSpellThisTurn(new CardAllOfPredicate(List.of(NONCREATURE, ofType))));
    }
}
