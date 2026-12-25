package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.RegisterGlobalTriggeredAbilityEffect;

@CardRegistration(set = "RTR", collectorNumber = "208")
@CardRegistration(set = "DDM", collectorNumber = "42")
@CardRegistration(set = "C19", collectorNumber = "207")
public class VraskaTheUnseen extends Card {

    public VraskaTheUnseen() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(RegisterGlobalTriggeredAbilityEffect.untilYourNextTurn(new TriggeredAbility(
                        Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE)
                                .to(Recipient.permanent(ObjectRelation.THIS, new PermanentIsPlaneswalkerPredicate()))
                                .withCombatDamageOnly(),
                        new DestroyTargetPermanentEffect(Subjects.triggering())))),
                "+1: Until your next turn, whenever a creature deals combat damage to Vraska, destroy that creature."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new DestroyTargetPermanentEffect()),
                "−3: Destroy target nonland permanent.",
                new PermanentPredicateTargetFilter(
                        new PermanentNotPredicate(new PermanentIsLandPredicate()),
                        "Target must be a nonland permanent"
                )
        ));

        CreateTokenEffect assassin = new CreateTokenEffect(
                3, "Assassin", 1, 1,
                CardColor.BLACK, List.of(CardSubtype.ASSASSIN),
                Set.of(), Set.of(),
                List.of(new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(),
                        new ControllerLosesGameEffect(Subjects.triggeringPlayer())))
        );
        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(assassin),
                "−7: Create three 1/1 black Assassin creature tokens with \"Whenever this creature deals combat damage to a player, that player loses the game.\""
        ));
    }
}
