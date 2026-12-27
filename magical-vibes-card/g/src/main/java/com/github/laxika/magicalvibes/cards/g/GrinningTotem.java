package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SearchTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "288")
@CardRegistration(set = "MIR", collectorNumber = "303")
@CardRegistration(set = "TSB", collectorNumber = "110")
public class GrinningTotem extends Card {

    public GrinningTotem() {
        // {2}, {T}, Sacrifice Grinning Totem: Search target opponent's library for a card and exile it.
        // Then that player shuffles. Until the beginning of your next upkeep, you may play that card. At the
        // beginning of your next upkeep, if you haven't played it, put it into its owner's graveyard.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(new SacrificeSelfCost(),
                        new SearchTargetLibraryEffect(1, null,
                                LibrarySearchDestination.EXILE, false),
                        new AllowPlayCardsFromExileEffect(Subjects.cardsThisWay(StepKind.EXILE),
                                Duration.UNTIL_CONTROLLERS_NEXT_UPKEEP, false, false, false),
                        RegisterDelayedStepTriggerEffect.aboutExiled(Triggers.upkeep(ActivePlayer.YOU),
                                new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.cardsThisWay(StepKind.EXILE)))
                                .onlyIfAnyStillExiled()),
                "{2}, {T}, Sacrifice Grinning Totem: Search target opponent's library for a card and exile it. "
                        + "Then that player shuffles. Until the beginning of your next upkeep, you may play that card. "
                        + "At the beginning of your next upkeep, if you haven't played it, put it into its owner's graveyard.",
                new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                        "You must target an opponent.")));
    }
}
