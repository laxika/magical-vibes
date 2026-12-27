package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

public class ExploreTheVastlands extends Card {

    public ExploreTheVastlands() {
        addSpellEffect(RepeatEffect.forEachPlayer(Subjects.eachPlayer(), SequenceEffect.of(
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(5, Subjects.triggeringPlayer())
                        .by(Subjects.triggeringPlayer()),
                ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.LOOK),
                        new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card"),
                        new ChooseCardEffect.Each(
                                        new CardAnyOfPredicate(List.of(new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY))), "an instant or sorcery card"))
                        .by(Subjects.triggeringPlayer())
                        .offeringEachOnce()
                        .pickingInSearchWindow("You may reveal a land card from among them and put it into your hand.",
                                "You may reveal an instant or sorcery card from among them and put it into your hand."),
                new RevealCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)))));
        addSpellEffect(new GainLifeEffect(new Fixed(3), Subjects.eachPlayer()));
    }
}
