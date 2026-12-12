package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutTargetCardsFromGraveyardOnTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "ALL", collectorNumber = "122")
@CardRegistration(set = "ME2", collectorNumber = "213")
public class LodestoneBauble extends Card {

    public LodestoneBauble() {
        // {1}, {T}, Sacrifice this artifact: Put up to four target basic land cards from a player's
        // graveyard on top of their library in any order. That player draws a card at the beginning
        // of the next turn's upkeep.
        // "A player" is chosen with the targets as the ability is activated: the owner of the graveyard
        // the targets are in, unasked; with zero targets a player is still chosen, any player (its ruling):
        // each player but the opponents of the targets' owner names that owner, or every player when no
        // card is targeted.
        CardSubject lands = Subjects.targetGraveyardCards(CardPredicateUtils.basicLand(),
                GraveyardSearchScope.ALL_GRAVEYARDS, 4).fromASingleGraveyard();
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(new SacrificeSelfCost(),
                        new ChoosePlayerEffect(Subjects.except(Subjects.eachPlayer(),
                                Subjects.opponentsOf(Subjects.ownersOf(lands))), "a player")
                                .chosenWithTargets(),
                        RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(
                                        new DrawCardEffect(1, Subjects.triggeringPlayer()))
                                .ofThatPlayer(Subjects.playersThisWay(StepKind.CHOOSE)),
                        PutTargetCardsFromGraveyardOnTopOfLibraryEffect.fromAnyPlayerGraveyard(
                                CardPredicateUtils.basicLand(), 4)),
                "{1}, {T}, Sacrifice this artifact: Put up to four target basic land cards from a "
                        + "player's graveyard on top of their library in any order. That player draws "
                        + "a card at the beginning of the next turn's upkeep.",
                List.of(), 0, 4
        ));
    }
}
