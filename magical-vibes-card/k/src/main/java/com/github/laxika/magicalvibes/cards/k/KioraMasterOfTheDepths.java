package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.FightEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "BFZ", collectorNumber = "213")
public class KioraMasterOfTheDepths extends Card {

    private static final String EMBLEM_TEXT =
            "Whenever a creature you control enters, you may have it fight target creature.";

    public KioraMasterOfTheDepths() {
        addActivatedAbility(new ActivatedAbility(
                false, null,
                List.of(new UntapPermanentsEffect(Subjects.allTargets())),
                "+1: Untap up to one target creature and up to one target land.",
                null, +1, null, null,
                List.of(TargetFilters.creature(), TargetFilters.land()), 0, 2
        ).withAllowSharedTargets());

        addActivatedAbility(new ActivatedAbility(
                -2,
                List.of(
                        RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)),
                        ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.REVEAL),
                                new ChooseCardEffect.Each(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                                new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card"))
                                .offeringEachOnce()
                                .pickingInSearchWindow("You may reveal a creature card from among them "
                                        + "and put it into your hand.",
                                        "You may reveal a land card from among them and put it into your hand."),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.REVEAL))),
                "-2: Reveal the top four cards of your library. You may put a creature card and/or a land "
                        + "card from among them into your hand. Put the rest into your graveyard."
        ));

        addActivatedAbility(new ActivatedAbility(
                -8,
                List.of(
                        new CreateEmblemEffect(
                                new TriggeredAbility(Triggers.enters(Triggers.CREATURE, ObjectRelation.YOU_CONTROL),
                                        new MayEffect(FightEffect.fightsTarget(Subjects.triggeringOrSource()),
                                                "Have it fight target creature?")),
                                EMBLEM_TEXT),
                        new CreateTokenEffect(
                                3, "Octopus", 8, 8, CardColor.BLUE,
                                List.of(CardSubtype.OCTOPUS), Set.of(), Set.of())
                ),
                "-8: You get an emblem with \"" + EMBLEM_TEXT + "\". Then create three 8/8 blue Octopus "
                        + "creature tokens."
        ));
    }
}
