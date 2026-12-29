package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsWithSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NEO", collectorNumber = "228")
public class KotoseTheSilentSpider extends Card {

    public KotoseTheSilentSpider() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                SequenceEffect.of(
                ExileCardsEffect.cardsWithSource(
                        Subjects.targetCard(new CardNotPredicate(CardPredicateUtils.basicLand()),
                        GraveyardSearchScope.OPPONENT_GRAVEYARD)),
                ExileCardsWithSameNameEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE)).exiledWithSource()));
        addStaticEffect(AllowCastFromCardsExiledWithSourceEffect.oneCardWithAnyMana());
    }
}
