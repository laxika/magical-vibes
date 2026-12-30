package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DemonstrateEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "1776")
@CardRegistration(set = "C21", collectorNumber = "41")
public class IncarnationTechnique extends Card {

    public IncarnationTechnique() {
        addTrigger(Triggers.youCastThisSpell(),
                new MayEffect(new DemonstrateEffect(), "Copy Incarnation Technique for an opponent?"));
        addSpellEffect(new MillEffect(5, Subjects.you()));
        addSpellEffect(PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                new Fixed(1),
                new CardTypePredicate(CardType.CREATURE),
                "a creature card"));
    }
}
