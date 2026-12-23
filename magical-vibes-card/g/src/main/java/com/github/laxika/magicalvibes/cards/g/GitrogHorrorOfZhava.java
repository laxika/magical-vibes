package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "YMID", collectorNumber = "58")
public class GitrogHorrorOfZhava extends Card {

    public GitrogHorrorOfZhava() {
        // At the beginning of each combat, if Gitrog is untapped, any opponent may sacrifice a
        // nontoken creature. If they do, tap Gitrog, then seek a land card onto the battlefield tapped.
        addTrigger(Triggers.beginningOfCombat(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceUntapped()),
                UnlessPaysEffect.mayPay(Subjects.eachOpponent(),
                        new SacrificePermanentCost(new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsTokenPredicate()))), "nontoken creature", false),
                        SequenceEffect.of(new TapPermanentsEffect(Subjects.source()),
                                new SeekLibraryEffect(1, new CardTypePredicate(CardType.LAND),
                                        LibrarySearchDestination.BATTLEFIELD_TAPPED)))
                        .withPrompt("Sacrifice a nontoken creature? If you do, it becomes tapped, then its controller seeks"
                                + " a land card onto the battlefield tapped.")
                        .payingTogether());

        // Whenever a land enters under your control, it perpetually gains the activated ability.
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                new PerpetuallyGrantAbilitiesEffect(Subjects.cardsOf(Subjects.triggering()),
                        List.of(landSacrificeDrawAbility())));
    }

    private static ActivatedAbility landSacrificeDrawAbility() {
        return new ActivatedAbility(
                true,
                "{B}{G}",
                List.of(new SacrificeSelfCost(), new DrawCardEffect(1)),
                "{B}{G}, {T}, Sacrifice this land: Draw a card."
        );
    }
}
