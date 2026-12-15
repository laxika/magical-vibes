package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PlayersCantLoseLifeThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TempestEfreet.class, GrizzlyBears.class, Unsummon.class})
class TempestEfreetTest extends BaseCardTest {

    @Test
    void exchangedCreatureReturnsToItsNewOwnersHand() {
        TempestEfreet efreet = new TempestEfreet();
        efreet.setOwnerId(player1.getId());
        GrizzlyBears bears = new GrizzlyBears();
        bears.setOwnerId(player2.getId());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(bears));
        addCreatureReady(player1, efreet);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, findPermanent(player1, "Grizzly Bears").getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    void exchangeMovesTheSourceFromExile() {
        harness.setHand(player2, List.of(new GrizzlyBears()));
        TempestEfreet efreet = new TempestEfreet();
        addCreatureReady(player1, efreet);
        harness.activateAbility(player1, 0, null, player2.getId());
        gd.playerGraveyards.get(player1.getId()).remove(efreet);
        harness.setExile(player1, List.of(efreet));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(efreet);
        harness.assertInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    void exchangeTakesExactlyOneRandomCard() {
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(first, second));
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        List<Card> remainingCards = new ArrayList<>(gd.playerHands.get(player1.getId()));
        remainingCards.addAll(gd.playerHands.get(player2.getId()));
        assertThat(remainingCards).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void activationSacrificesTheSourceBeforeResolution() {
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());

        harness.assertNotOnBattlefield(player1, "Tempest Efreet");
        harness.assertInGraveyard(player1, "Tempest Efreet");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.assertLife(player2, 10);
    }

    @Test
    void cannotPayLifeWhenLifeLossIsProhibited() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player2.getId(),
                new PlayersCantLoseLifeThisTurnEffect(Subjects.you()), player2.getId(), Duration.UNTIL_END_OF_TURN));
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player2, true);
        }

        harness.assertLife(player2, 20);
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    void exchangeMovesTheSourceAfterItReturnsToTheBattlefield() {
        harness.setHand(player2, List.of(new GrizzlyBears()));
        TempestEfreet efreet = new TempestEfreet();
        addCreatureReady(player1, efreet);
        harness.activateAbility(player1, 0, null, player2.getId());
        gd.playerGraveyards.get(player1.getId()).remove(efreet);
        harness.addToBattlefield(player1, efreet);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player1, "Tempest Efreet");
        harness.assertNotInGraveyard(player1, "Tempest Efreet");
        harness.assertInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    void exchangeMovesTheSourceFromALibraryWithoutDuplicatingIt() {
        harness.setHand(player2, List.of(new GrizzlyBears()));
        TempestEfreet efreet = new TempestEfreet();
        addCreatureReady(player1, efreet);
        harness.activateAbility(player1, 0, null, player2.getId());
        gd.playerGraveyards.get(player1.getId()).remove(efreet);
        harness.setLibrary(player1, List.of(efreet));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(efreet);
        harness.assertInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    @DisplayName("Declining to pay 10 life exchanges the revealed card for Tempest Efreet")
    void declineExchangesCards() {
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities(); // resolve ability -> may-pay prompt for player2

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        // Revealed card goes to the ability controller's hand; the opponent's hand is emptied.
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        // Tempest Efreet (sacrificed as a cost) moves from its controller's graveyard to the opponent's.
        harness.assertInGraveyard(player2, "Tempest Efreet");
        harness.assertNotInGraveyard(player1, "Tempest Efreet");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Paying 10 life keeps the card and leaves Tempest Efreet in its controller's graveyard")
    void payingKeepsCards() {
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
        assertThat(LifeHistory.lifeLost(gd.turnHistory(), player2.getId())).isEqualTo(10);
        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertNotInHand(player1, "Grizzly Bears");
        // No exchange: Tempest Efreet stays where the sacrifice put it (its controller's graveyard).
        harness.assertInGraveyard(player1, "Tempest Efreet");
        harness.assertNotInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    @DisplayName("The exchange moves Tempest Efreet from its current zone")
    void exchangeMovesEfreetFromCurrentZone() {
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        TempestEfreet efreet = new TempestEfreet();
        addCreatureReady(player1, efreet);

        harness.activateAbility(player1, 0, null, player2.getId());
        gd.playerGraveyards.get(player1.getId()).removeIf(card -> card.getId().equals(efreet.getId()));
        harness.setHand(player1, new ArrayList<>(List.of(efreet)));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotInHand(player1, "Tempest Efreet");
        harness.assertInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    @DisplayName("An opponent who can't pay 10 life exchanges automatically with no prompt")
    void cannotPayExchangesAutomatically() {
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        harness.setLife(player2, 5);
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Tempest Efreet");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(5);
    }

    @Test
    @DisplayName("Declining with an empty hand exchanges nothing")
    void emptyHandExchangesNothing() {
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>());
        addCreatureReady(player1, new TempestEfreet());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        // Nothing to reveal, so Tempest Efreet is not exchanged — it stays in its controller's graveyard.
        harness.assertInGraveyard(player1, "Tempest Efreet");
        harness.assertNotInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    @DisplayName("With an empty hand, no exchange moves the source from its current zone")
    void emptyHandLeavesSourceInCurrentZone() {
        harness.setHand(player1, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>());
        TempestEfreet efreet = new TempestEfreet();
        efreet.setOwnerId(player1.getId());
        addCreatureReady(player1, efreet);

        harness.activateAbility(player1, 0, null, player2.getId());
        gd.playerGraveyards.get(player1.getId()).remove(efreet);
        harness.setLibrary(player1, List.of(efreet));

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerDecks.get(player1.getId())).contains(efreet);
        harness.assertNotInGraveyard(player1, "Tempest Efreet");
        harness.assertNotInGraveyard(player2, "Tempest Efreet");
    }

    @Test
    @DisplayName("The ability cannot target the activating player")
    void cannotTargetSelf() {
        addCreatureReady(player1, new TempestEfreet());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }
}
