package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WWK", collectorNumber = "93")
public class StoneIdolTrap extends Card {

    public StoneIdolTrap() {
        // This spell costs {1} less to cast for each attacking creature.
        addStaticEffect(new ReduceOwnCastCostEffect(new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsAttackingPredicate())),
                CountScope.ANY_PLAYER)));

        // Create a 6/12 colorless Construct artifact creature token with trample.
        addSpellEffect(CreateTokenEffect.colorlessCreature("Construct", 6, 12, CardSubtype.CONSTRUCT)
                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TRAMPLE));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutCreated(Triggers.endStep(ActivePlayer.YOU),
                new ExileTargetPermanentEffect(Subjects.createdThisResolution())));
    }
}
