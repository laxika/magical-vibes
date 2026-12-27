package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ROE", collectorNumber = "113")
public class HellcarverDemon extends Card {

    public HellcarverDemon() {
        PermanentPredicate otherPermanent = new PermanentNotPredicate(new PermanentIsSourceCardPredicate());
        addTrigger(Triggers.dealsCombatDamageToPlayer(), SequenceEffect.of(
                new SacrificePermanentsEffect(
                        new PermanentCount(otherPermanent, CountScope.CONTROLLER),
                        otherPermanent,
                        Subjects.you()),
                new DiscardHandEffect(),
                ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), 6),
                CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))));
    }
}
