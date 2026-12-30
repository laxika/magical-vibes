package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LCC", collectorNumber = "1")
@CardRegistration(set = "LCC", collectorNumber = "17")
@CardRegistration(set = "LCC", collectorNumber = "25")
@CardRegistration(set = "LCC", collectorNumber = "121")
public class AdmiralBrassUnsinkable extends Card {

    public AdmiralBrassUnsinkable() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MillEffect(4, Subjects.you()));
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                new MayEffect(SequenceEffect.of(
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardSubtypePredicate(CardSubtype.PIRATE))))
                                .withCounters(CounterType.FINALITY, 1)
                                .enteringWith(SetBasePowerToughnessEffect.indefinitely(4, 4)),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returned(), Duration.UNTIL_END_OF_TURN)), "Return the targeted Pirate card?"));
    }
}
