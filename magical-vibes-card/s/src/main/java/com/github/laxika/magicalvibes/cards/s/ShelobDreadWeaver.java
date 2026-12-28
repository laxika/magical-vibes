package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTriggeringCreatureAndTrackWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardExiledWithSourceIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LTC", collectorNumber = "29")
@CardRegistration(set = "LTC", collectorNumber = "112")
@CardRegistration(set = "LTC", collectorNumber = "431")
public class ShelobDreadWeaver extends Card {

    public ShelobDreadWeaver() {
        addTrigger(Triggers.creatureDies(
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                        ObjectRelation.OPPONENT_CONTROLS),
                new ExileTriggeringCreatureAndTrackWithSourceEffect());

        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(
                        new PutCardExiledWithSourceIntoGraveyardCost(
                                new CardTypePredicate(CardType.CREATURE)),
                        SequenceEffect.of(
                                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2),
                                new DrawCardEffect(1))),
                "{2}{B}, Put a creature card exiled with Shelob into its owner's graveyard: Put two +1/+1 counters on Shelob. Draw a card."
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{X}{1}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(
                        Subjects.targetCardExiledWithSource(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE), new CardManaValueEqualsXPredicate()))))
                        .enteringTapped().underControlOf(Subjects.you())),
                "{X}{1}{B}: Put target creature card with mana value X exiled with Shelob onto the battlefield tapped under your control."
        ));
    }
}
