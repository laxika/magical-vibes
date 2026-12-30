package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "250")
public class PushPull extends Card {

    public PushPull() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        PermanentPredicateTargetFilter tappedCreature = new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsTappedPredicate()
                )),
                "Target must be a tapped creature");

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Push — Destroy target tapped creature",
                        new DestroyTargetPermanentEffect(), tappedCreature).withManaCost("{1}{W/B}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Pull — Return up to two target creature cards from a single graveyard to the battlefield under your control",
                        List.of(new PutCardsOntoBattlefieldEffect(
                                Subjects.targetGraveyardCards(creature,
                                        GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard())
                                .underControlOf(Subjects.you()),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(),
                                        Duration.UNTIL_END_OF_TURN),
                                RegisterDelayedStepTriggerEffect.aboutAtNext(Triggers.endStep(ActivePlayer.ANY),
                                        Subjects.returnedThisResolution(),
                                        new SacrificeSelfEffect(Subjects.triggeringAll())))).withManaCost("{4}{B/R}{B/R}")
        )));
    }
}
