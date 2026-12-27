package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.c.CipherboundSpirit;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Soulcipher Board — front face of Soulcipher Board // Cipherbound Spirit.
 * Artifact {1}{U}
 * This artifact enters with three omen counters on it.
 * {1}{U}, {T}: Look at the top two cards of your library. Put one of them into your graveyard.
 * Whenever a creature card is put into your graveyard from anywhere, remove an omen counter from
 * this artifact. Then if it has no omen counters on it, transform it.
 */
@CardRegistration(set = "INR", collectorNumber = "85")
@CardRegistration(set = "INR", collectorNumber = "459")
@CardRegistration(set = "VOW", collectorNumber = "79")
@CardRegistration(set = "DBL", collectorNumber = "346")
public class SoulcipherBoard extends Card {

    public SoulcipherBoard() {
        setBackFaceCard(new CipherboundSpirit());

        // This artifact enters with three omen counters on it.
        addStaticEffect(new EnterWithCountersEffect(CounterType.OMEN, new Fixed(3)));

        // {1}{U}, {T}: Look at the top two cards of your library. Put one of them into your graveyard.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{U}",
                List.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.you()),
                        ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                                .pickingInSearchWindow("Choose 1 of these cards to put into that player's graveyard. "
                                        + "The rest will be put on top of the library in any order."),
                        new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.LOOK)).arrangedBy(Subjects.you())),
                "{1}{U}, {T}: Look at the top two cards of your library. Put one of them into your graveyard."
        ));

        // Whenever a creature card is put into your graveyard from anywhere, remove an omen counter
        // from this artifact. Then if it has no omen counters on it, transform it.
        addTrigger(Triggers.putIntoGraveyardFromAnywhere(Triggers.NONTOKEN_CREATURE, ObjectRelation.ANOTHER_YOU_OWN),
                SequenceEffect.of(
                RemoveCountersEffect.fromSelf(CounterType.OMEN, 1),
                new ConditionalEffect(
                        new NotCondition(Conditions.countersOnSourceAtLeast(1, CounterType.OMEN)),
                        new TransformSelfEffect())));
    }

    @Override
    public String getBackFaceClassName() {
        return "CipherboundSpirit";
    }
}
