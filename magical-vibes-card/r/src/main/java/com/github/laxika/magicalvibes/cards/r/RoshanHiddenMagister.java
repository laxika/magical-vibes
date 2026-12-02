package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ACR", collectorNumber = "32")
@CardRegistration(set = "ACR", collectorNumber = "133")
public class RoshanHiddenMagister extends Card {

    public RoshanHiddenMagister() {
        addStaticEffect(GrantSubtypeEffect.withCards(CardSubtype.ASSASSIN, Subjects.otherCreaturesYouControl(),
                Subjects.cardsOutsideTheBattlefield(Subjects.you(), Subjects.you(),
                        new CardTypePredicate(CardType.CREATURE))));
        addStaticEffect(new GrantKeywordEffect(
                Keyword.MENACE, Subjects.otherCreaturesYouControl(), new PermanentIsFaceDownPredicate()));
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.YOU_CONTROL),
                SequenceEffect.of(new DrawCardEffect(), new LoseLifeEffect(1)));
    }
}
