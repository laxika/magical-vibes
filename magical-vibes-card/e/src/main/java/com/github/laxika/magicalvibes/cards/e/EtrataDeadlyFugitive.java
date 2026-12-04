package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CloakTopCardOfControllerLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;

@CardRegistration(set = "MKM", collectorNumber = "200")
@CardRegistration(set = "MKM", collectorNumber = "359")
@CardRegistration(set = "MKM", collectorNumber = "386")
public class EtrataDeadlyFugitive extends Card {

    public EtrataDeadlyFugitive() {
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        false,
                        "{2}{U}{B}",
                        List.of(new TurnSourceFaceUpEffect(),
                                new ConditionalEffect(new NotCondition(HappenedThisWay.turnedFaceUp()),
                                        SequenceEffect.of(new ExileTargetPermanentEffect(Subjects.source()),
                                                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE))
                                                        .withoutPayingItsManaCost()))),
                        "{2}{U}{B}: Turn this creature face up. If you can't, exile it, then you may cast the exiled card without paying its mana cost."
                ),
                Subjects.otherCreaturesYouControl(),
                new PermanentIsFaceDownPredicate()
        ));

        addTrigger(Triggers.creatureDealsCombatDamageToOpponent().withFilter(new PermanentAllOfPredicate(List.of(
                        new PermanentControlledBySourceControllerPredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.ASSASSIN)))),
                CloakTopCardOfControllerLibraryEffect.fromLibraryOf(Subjects.triggeringPlayer()));
    }
}
