package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class TheGrimCaptain extends Card {

    public TheGrimCaptain() {
        PermanentPredicate nonland = new PermanentNotPredicate(new PermanentIsLandPredicate());
        // One ability: "each opponent sacrifices a nonland permanent. Then you may put ..."
        addTrigger(Triggers.attacks(), SequenceEffect.of(
                new SacrificePermanentsEffect(1, nonland, Subjects.eachOpponent()),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.oneOf(
                                Subjects.exiledWithSourceMatching(new CardTypePredicate(CardType.CREATURE)),
                                PutCardsOntoBattlefieldEffect::enteringTappedAndAttacking),
                        "Put an exiled creature card used to craft The Grim Captain onto the battlefield "
                                + "under your control tapped and attacking?")));
    }
}
