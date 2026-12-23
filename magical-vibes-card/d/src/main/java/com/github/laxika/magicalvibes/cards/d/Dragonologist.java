package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TDM", collectorNumber = "42")
public class Dragonologist extends Card {

    public Dragonologist() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), LookAtTopCardsEffect.mayRevealOneToHandRestOnBottomRandom(6,
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY),
                        new CardSubtypePredicate(CardSubtype.DRAGON)
                ))));
        addStaticEffect(new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.permanentsYouControl(),
                new PermanentAllOfPredicate(List.of(
                        new PermanentNotPredicate(new PermanentIsTappedPredicate()),
                        new PermanentHasSubtypePredicate(CardSubtype.DRAGON)))));
    }
}
