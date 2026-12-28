package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "245")
@CardRegistration(set = "TDC", collectorNumber = "309")
public class VelomachusLorehold extends Card {

    public VelomachusLorehold() {
        addTrigger(Triggers.attacks(),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(7, Subjects.you()),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.LOOK))
                        .ofSpellsMatching(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY))))
                        .eachWithManaValueAtMost(new SourcePower(true)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.LOOK)));
    }
}
