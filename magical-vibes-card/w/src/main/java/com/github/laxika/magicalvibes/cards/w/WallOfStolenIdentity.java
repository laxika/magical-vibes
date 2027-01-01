package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "C19", collectorNumber = "13")
public class WallOfStolenIdentity extends Card {

    public WallOfStolenIdentity() {
        // You may have this creature enter as a copy of any creature on the battlefield, except it's
        // a Wall in addition to its other types and has defender. When you do, tap the copied
        // creature and it doesn't untap for as long as you control this creature.
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withSubtypes(CardSubtype.WALL).alsoWithKeywords(Keyword.DEFENDER))
                .whenYouDo(new TapPermanentsEffect(Subjects.target()),
                        DoesntUntapEffect.targetWhileSourceControlled()));
    }
}
