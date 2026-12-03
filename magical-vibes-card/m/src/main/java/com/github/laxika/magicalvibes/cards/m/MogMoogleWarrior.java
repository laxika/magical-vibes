package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "89")
@CardRegistration(set = "FIC", collectorNumber = "179")
@CardRegistration(set = "FIC", collectorNumber = "476")
public class MogMoogleWarrior extends Card {

    public MogMoogleWarrior() {
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 1, "a card to discard")
                        .eachChooses(Subjects.eachPlayer()),
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new DrawCardEffect(1, Subjects.playersThisWay(StepKind.DISCARD)),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.DISCARD, creatureCard),
                        new CreateTokenEffect("Moogle", 1, 2, CardColor.WHITE,
                                List.of(CardSubtype.MOOGLE), Set.of(Keyword.LIFELINK), Set.of())),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.DISCARD, new CardNotPredicate(creatureCard)),
                        PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 1,
                                new PermanentHasSubtypePredicate(CardSubtype.MOOGLE))));
    }
}
