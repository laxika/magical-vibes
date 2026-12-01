package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

/**
 * Rite of Belzenlok — {2}{B}{B} Enchantment — Saga
 *
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I, II — Create two 0/1 black Cleric creature tokens.
 * III — Create a 6/6 black Demon creature token with flying, trample, and "At the beginning
 *        of your upkeep, sacrifice another creature. If you can't, this creature deals 6
 *        damage to you."
 */
@CardRegistration(set = "DOM", collectorNumber = "102")
public class RiteOfBelzenlok extends Card {

    public RiteOfBelzenlok() {
        // Chapter I: Create two 0/1 black Cleric creature tokens
        addTrigger(Triggers.chapter(1), new CreateTokenEffect(
                2, "Cleric", 0, 1, CardColor.BLACK,
                List.of(CardSubtype.CLERIC),
                Set.of(), Set.of()
        ));

        // Chapter II: Same as chapter I
        addTrigger(Triggers.chapter(2), new CreateTokenEffect(
                2, "Cleric", 0, 1, CardColor.BLACK,
                List.of(CardSubtype.CLERIC),
                Set.of(), Set.of()
        ));

        // Chapter III: Create a 6/6 black Demon creature token with flying, trample,
        // and "At the beginning of your upkeep, sacrifice another creature. If you can't,
        // this creature deals 6 damage to you."
        addTrigger(Triggers.chapter(3), new CreateTokenEffect(
                1, "Demon", 6, 6, CardColor.BLACK,
                List.of(CardSubtype.DEMON),
                Set.of(Keyword.FLYING, Keyword.TRAMPLE), Set.of(),
                List.of(new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))),
                                        Subjects.you()),
                                new ConditionalEffect(new NotCondition(HappenedThisWay.sacrificed()),
                                        DealDamageEffect.to(Subjects.you(), 6)))))
        ));
    }
}
