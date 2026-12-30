package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetPermanentIntoLibraryNFromTopEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DOM", collectorNumber = "207")
@CardRegistration(set = "SLD", collectorNumber = "248")
@CardRegistration(set = "MB2", collectorNumber = "90")
public class TeferiHeroOfDominaria extends Card {

    public TeferiHeroOfDominaria() {
        // +1: Draw a card. At the beginning of the next end step, untap up to two lands.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new DrawCardEffect(1), RegisterDelayedStepTriggerEffect.atNext(
                        Triggers.endStep(ActivePlayer.ANY), UntapPermanentsEffect.upTo(
                                2, Subjects.eachPlayer(), new PermanentIsLandPredicate(),
                                "up to two lands"))),
                "+1: Draw a card. At the beginning of the next end step, untap up to two lands."
        ));

        // −3: Put target nonland permanent into its owner's library third from the top.
        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(new PutTargetPermanentIntoLibraryNFromTopEffect(2)),
                "\u22123: Put target nonland permanent into its owner's library third from the top.",
                new PermanentPredicateTargetFilter(
                        new PermanentNotPredicate(new PermanentIsLandPredicate()),
                        "Target must be a nonland permanent"
                )
        ));

        // −8: You get an emblem with "Whenever you draw a card, exile target permanent an opponent controls."
        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.youDrawCard(), new ExileTargetPermanentEffect())
                                .withTargetFilter(TargetFilters.permanentAnOpponentControls()),
                        "Whenever you draw a card, exile target permanent an opponent controls.")),
                "\u22128: You get an emblem with \"Whenever you draw a card, exile target permanent an opponent controls.\""
        ));
    }
}
