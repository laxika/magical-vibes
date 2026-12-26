package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOI", collectorNumber = "247")
@CardRegistration(set = "SIR", collectorNumber = "238")
@CardRegistration(set = "C20", collectorNumber = "223")
public class NahiriTheHarbinger extends Card {

    public NahiriTheHarbinger() {
        addActivatedAbility(new ActivatedAbility(
                +2,
                List.of(UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null), new DrawCardEffect(1))),
                "+2: You may discard a card. If you do, draw a card."
        ));

        PermanentAnyOfPredicate tappedArtifactOrCreature = new PermanentAnyOfPredicate(List.of(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsArtifactPredicate(),
                        new PermanentIsTappedPredicate()
                )),
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsTappedPredicate()
                ))
        ));
        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(new ExileTargetPermanentEffect()),
                "\u22122: Exile target enchantment, tapped artifact, or tapped creature.",
                new PermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsEnchantmentPredicate(),
                                tappedArtifactOrCreature
                        )),
                        "Target must be an enchantment, tapped artifact, or tapped creature"
                )
        ));

        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(new SearchLibraryEffect(
                        new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.ARTIFACT),
                                new CardTypePredicate(CardType.CREATURE)
                        )),
                        LibrarySearchDestination.BATTLEFIELD),
                        new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.PERMANENT),
                        RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                                Triggers.endStep(ActivePlayer.ANY),
                                new ReturnToHandEffect(Subjects.returnedThisResolution()))),
                "\u22128: Search your library for an artifact or creature card, put it onto the battlefield, "
                        + "then shuffle. It gains haste. Return it to your hand at the beginning of the next end step."
        ));
    }
}
