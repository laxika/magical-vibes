package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M21", collectorNumber = "108")
@CardRegistration(set = "M21", collectorNumber = "282")
@CardRegistration(set = "M21", collectorNumber = "297")
public class LilianaWakerOfTheDead extends Card {

    private static final String EMBLEM_TEXT =
            "At the beginning of combat on your turn, put target creature card from a graveyard "
                    + "onto the battlefield under your control. It gains haste.";

    public LilianaWakerOfTheDead() {
        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new DiscardEffect(1, Subjects.eachPlayer()),
                        new LoseLifeEffect(3, Subjects.except(Subjects.eachOpponent(), Subjects.playersThisWay(StepKind.DISCARD)))),
                "+1: Each player discards a card. Each opponent who can't loses 3 life."
        ));

        addActivatedAbility(new ActivatedAbility(
                -3,
                List.of(BoostEffect.target(graveyardCardsNegated(), graveyardCardsNegated())),
                "-3: Target creature gets -X/-X until end of turn, where X is the number of cards in your graveyard.",
                new PermanentPredicateTargetFilter(
                        new PermanentIsCreaturePredicate(), "Target must be a creature")
        ));

        addActivatedAbility(new ActivatedAbility(
                -7,
                List.of(new CreateEmblemEffect(
                        new TriggeredAbility(Triggers.beginningOfCombat(ActivePlayer.YOU),
                                SequenceEffect.of(
                                        PutCardsOntoBattlefieldEffect.targetFromAGraveyard(
                                                new CardTypePredicate(CardType.CREATURE)),
                                        new GrantKeywordEffect(
                                                Keyword.HASTE,
                                                Subjects.returned(),
                                                Duration.PERMANENT))),
                        EMBLEM_TEXT)),
                "-7: You get an emblem with \"" + EMBLEM_TEXT + "\""
        ));
    }

    private static Scaled graveyardCardsNegated() {
        return new Scaled(new CardsInGraveyard(null, CountScope.CONTROLLER), -1);
    }
}
