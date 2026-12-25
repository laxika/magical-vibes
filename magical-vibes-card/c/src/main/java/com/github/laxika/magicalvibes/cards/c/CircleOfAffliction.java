package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseColorOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PLC", collectorNumber = "66")
public class CircleOfAffliction extends Card {

    public CircleOfAffliction() {
        addStaticEffect(new ChooseColorOnEnterEffect());
        target(new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player")).addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY)
                        .to(Recipient.player(DamagedPlayer.YOU))
                        .withFilter(new PermanentHasSourceChosenColorPredicate())
                        .withNonPermanentSourceFilter(new CardHasSourceChosenColorPredicate()),
                UnlessPaysEffect.youMayPay("{1}", SequenceEffect.of(
                                new LoseLifeEffect(1, Subjects.targetPlayer()),
                                new GainLifeEffect(1))).withPrompt("Pay {1} to drain target player?"));
    }
}
