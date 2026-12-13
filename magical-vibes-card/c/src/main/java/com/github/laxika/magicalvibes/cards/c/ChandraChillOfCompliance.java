package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "212")
public class ChandraChillOfCompliance extends Card {

    public ChandraChillOfCompliance() {
        // +1: Surveil 1. If you put a noncreature, nonland card into your graveyard this way, put that card into
        // your hand.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new SurveilEffect(1),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.PUT_INTO_GRAVEYARD,
                                new CardAllOfPredicate(List.of(
                                        new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)),
                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))))))),
                "+1: Surveil 1. If you put a noncreature, nonland card into your graveyard this way, "
                        + "put that card into your hand."
        ));

        // +1: Add {U}. Spend this mana only to cast a noncreature spell.
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new AwardRestrictedManaEffect(ManaColor.BLUE, 1, new ManaRestriction.NoncreatureSpells())),
                "+1: Add {U}. Spend this mana only to cast a noncreature spell."
        ));

        // −X: Tap target artifact or creature. Put X stun counters on it.
        addActivatedAbility(ActivatedAbility.variableLoyaltyAbility(
                List.of(new TapPermanentsEffect(Subjects.target()),
                        new PutCountersEffect(CounterType.STUN, new XValue())),
                "−X: Tap target artifact or creature. Put X stun counters on it.",
                new PermanentPredicateTargetFilter(
                        new PermanentAnyOfPredicate(List.of(
                                new PermanentIsArtifactPredicate(),
                                new PermanentIsCreaturePredicate())),
                        "Target must be an artifact or creature")
        ));

        // −6: You get an emblem with "Whenever you cast a spell, draw a card."
        addActivatedAbility(new ActivatedAbility(
                -6,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.youCastSpell(), new DrawCardEffect(1)),
                        "Whenever you cast a spell, draw a card.")),
                "−6: You get an emblem with \"Whenever you cast a spell, draw a card.\""
        ));
    }
}
