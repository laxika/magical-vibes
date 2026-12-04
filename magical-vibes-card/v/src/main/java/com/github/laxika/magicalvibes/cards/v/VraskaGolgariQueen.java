package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "213")
@CardRegistration(set = "SLD", collectorNumber = "90")
@CardRegistration(set = "SLD", collectorNumber = "1702")
public class VraskaGolgariQueen extends Card {

    private static final String EMBLEM_TEXT =
            "Whenever a creature you control deals combat damage to a player, that player loses the game.";

    public VraskaGolgariQueen() {
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(new MayEffect(
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, new PermanentNotPredicate(new PermanentIsSourceCardPredicate()), Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                        SequenceEffect.of(new GainLifeEffect(1), new DrawCardEffect(1)))),
                        "Sacrifice another permanent?")),
                "+2: You may sacrifice another permanent. If you do, you gain 1 life and draw a card."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new DestroyTargetPermanentEffect()),
                "−3: Destroy target nonland permanent with mana value 3 or less.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                                new PermanentMaxManaValuePredicate(3))),
                        "Target must be a nonland permanent with mana value 3 or less"
                )
        ));

        addActivatedAbility(new ActivatedAbility(
                -9,
                List.of(new CreateEmblemEffect(
                        List.of(new GrantTriggeredAbilityEffect(
                                new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(),
                                new ControllerLosesGameEffect(Subjects.triggeringPlayer())),
                                Subjects.creaturesYouControl())),
                        EMBLEM_TEXT)),
                "−9: You get an emblem with \"" + EMBLEM_TEXT + "\"."
        ));
    }
}
