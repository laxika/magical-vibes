package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.f.Fireblast;
import com.github.laxika.magicalvibes.cards.j.JamuraanLion;
import com.github.laxika.magicalvibes.cards.u.UndiscoveredParadise;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ElkinLair.class, Fireblast.class, JamuraanLion.class, UndiscoveredParadise.class})
class ElkinLairTest extends BaseCardTest {

    @Test
    @DisplayName("Active player's upkeep exiles a random hand card with this-turn play permission")
    void upkeepExilesRandomHandCardWithPlayPermission() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card only = new Fireblast();
        harness.setHand(player1, List.of(only));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(only.getId()));
        assertThat(ExilePlayPermissions.holder(gd, only.getId())).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).contains(only.getId());

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().referents().cardIds()).containsExactly(only.getId());
    }

    @Test
    @DisplayName("Exiles exactly one card from a hand with multiple cards")
    void exilesExactlyOneCardFromMultipleCardHand() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card first = new Fireblast();
        Card second = new JamuraanLion();
        harness.setHand(player1, List.of(first, second));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId()).getFirst().getId())
                .isIn(first.getId(), second.getId());
    }

    @Test
    @DisplayName("Opponent's upkeep also exiles from that player's hand")
    void opponentUpkeepExilesFromOpponentHand() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card only = new JamuraanLion();
        harness.setHand(player2, List.of(only));
        harness.setHand(player1, List.of());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getId().equals(only.getId()));
        assertThat(ExilePlayPermissions.holder(gd, only.getId())).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Only the affected player may play the exiled card")
    void onlyAffectedPlayerMayPlayExiledCard() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card only = new UndiscoveredParadise();
        harness.setHand(player2, List.of(only));
        harness.setHand(player1, List.of());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, only.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("permission");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(only);
    }

    @Test
    @DisplayName("Empty hand is a no-op")
    void emptyHandDoesNothing() {
        harness.addToBattlefield(player1, new ElkinLair());
        harness.setHand(player1, List.of());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();
    }

    @Test
    @DisplayName("Unplayed card goes to graveyard at next end step")
    void unplayedCardGoesToGraveyardAtEndStep() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card only = new Fireblast();
        harness.setHand(player1, List.of(only));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getId().equals(only.getId()));
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(only.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(only.getId()));
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();
    }

    @Test
    @DisplayName("A played card is not put into the graveyard at end step")
    void playedCardIsNotPutIntoGraveyard() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card land = new UndiscoveredParadise();
        harness.setHand(player1, List.of(land));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, land.getId());
        harness.assertOnBattlefield(player1, "Undiscovered Paradise");

        harness.passUntil(player1, TurnStep.END_STEP);

        harness.assertOnBattlefield(player1, "Undiscovered Paradise");
        assertThat(gd.playerGraveyards.getOrDefault(player1.getId(), List.of()))
                .noneMatch(c -> c.getId().equals(land.getId()));
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();
    }

    @Test
    @DisplayName("An instant can be played in response to the delayed graveyard trigger")
    void canPlayInstantInResponseToDelayedGraveyardTrigger() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card fireblast = new Fireblast();
        harness.setHand(player1, List.of(fireblast));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.addToBattlefield(player2, new JamuraanLion());
        var lion = findPermanent(player2, "Jamuraan Lion");

        harness.passUntil(player1, TurnStep.END_STEP);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(fireblast);
        harness.addMana(player1, ManaColor.RED, 6);
        harness.castFromExile(player1, fireblast.getId(), lion.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Jamuraan Lion");
        harness.assertInGraveyard(player1, "Fireblast");
    }

    @Test
    @DisplayName("Exiled spell can be cast this turn for its mana cost")
    void mayCastExiledSpellThisTurn() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card fireblast = new Fireblast();
        harness.setHand(player1, List.of(fireblast));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 6);
        harness.addToBattlefield(player2, new JamuraanLion());
        var lion = findPermanent(player2, "Jamuraan Lion");

        harness.castFromExile(player1, fireblast.getId(), lion.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Jamuraan Lion");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getId().equals(fireblast.getId()));
    }

    @Test
    @DisplayName("The delayed end-step ability retains the upkeep ability's controller")
    void delayedAbilityRetainsOriginalController() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card card = new Fireblast();
        harness.setHand(player2, List.of(card));

        advanceToUpkeep(player2);
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Fireblast");
        harness.assertNotInGraveyard(player1, "Fireblast");
    }

    @Test
    @DisplayName("Permission does not allow playing a land during upkeep")
    void cannotPlayExiledLandDuringUpkeep() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card land = new UndiscoveredParadise();
        harness.setHand(player1, List.of(land));

        advanceToUpkeep(player1);
        harness.withAutoStop(TurnStep.UPKEEP, harness::passBothPriorities);

        assertThatThrownBy(() -> harness.castFromExile(player1, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(land);
        harness.assertNotOnBattlefield(player1, "Undiscovered Paradise");
    }

    @Test
    @DisplayName("A creature exiled at upkeep must wait for normal casting timing")
    void exiledCreatureRequiresNormalTiming() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card lion = new JamuraanLion();
        harness.setHand(player1, List.of(lion));

        advanceToUpkeep(player1);
        harness.withAutoStop(TurnStep.UPKEEP, harness::passBothPriorities);
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castFromExile(player1, lion.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(lion);

        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castFromExile(player1, lion.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Jamuraan Lion");
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.assertOnBattlefield(player1, "Jamuraan Lion");
        harness.assertNotInGraveyard(player1, "Jamuraan Lion");
    }

    @Test
    @DisplayName("Play permission does not waive a spell's mana cost")
    void cannotCastExiledSpellWithoutPayingMana() {
        harness.addToBattlefield(player1, new ElkinLair());
        Card fireblast = new Fireblast();
        harness.setHand(player1, List.of(fireblast));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromExile(player1, fireblast.getId(), player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(fireblast);
        harness.assertLife(player2, 20);
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Fireblast");
    }
}
