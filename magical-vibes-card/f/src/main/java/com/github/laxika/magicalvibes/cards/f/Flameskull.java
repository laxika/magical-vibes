package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AFR", collectorNumber = "143")
public class Flameskull extends Card {

    public Flameskull() {
        addStaticEffect(new CantBlockEffect());
        // "Exile it. If you do, exile the top card of your library": one exile result, both cards "those cards".
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                RepeatEffect.addingUp(new Fixed(1), StepKind.EXILE, SequenceEffect.of(
                        ExileCardsEffect.cards(Subjects.sourceCard()),
                        new ConditionalEffect(HappenedThisWay.exiled(),
                                ExileTopCardOfOwnLibraryEffect.of(Subjects.you())))),
                AllowPlayCardsFromExileEffect.untilEndOfYourNextTurn(Subjects.cardsThisWay(StepKind.EXILE))
                        .withPlayLimit(1));
    }
}
