package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.m.Manabarbs;
import com.github.laxika.magicalvibes.cards.f.ForceSpike;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RhysticCave.class, ForceSpike.class, LlanowarElves.class, Manabarbs.class})
class RhysticCaveTest extends BaseCardTest {

    /** The payers have a mana source, so a "may pay" with an empty pool is still asked (CR 605.3a). */
    @BeforeEach
    void givePayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Resolves immediately without using the stack")
    void abilityResolvesWithoutUsingTheStack() {
        Permanent cave = addReadyCave();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(cave), null, null);

        assertThat(cave.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, "GREEN");
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Chooses a color before the payment decisions and produces that mana when nobody pays")
    void producesChosenColorWhenNobodyPays() {
        Permanent cave = addReadyCave();

        activate(cave);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "RED");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(PermanentStatusHistory.tappedLandForMana(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A player paying {1} prevents the chosen mana from being produced")
    void paymentPreventsMana() {
        Permanent cave = addReadyCave();
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        activate(cave);
        harness.handleListChoice(player1, "BLUE");
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        // Activating the ability is tapping the land for mana (CR 106.12), whatever it then produces.
        assertThat(PermanentStatusHistory.tappedLandForMana(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("After the first player pays, the other player still gets the option, and no mana is added (PCY ruling)")
    void otherPlayerStillGetsTheOptionAfterAPayment() {
        Permanent cave = addReadyCave();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        activate(cave);
        harness.handleListChoice(player1, "GREEN");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        // Activating the ability is tapping the land for mana (CR 106.12), whatever it then produces.
        assertThat(PermanentStatusHistory.tappedLandForMana(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Can be activated during the opponent's turn and asks that active player first")
    void canBeActivatedDuringOpponentsTurn() {
        Permanent cave = addReadyCave(player2);
        harness.passPriority(player2);

        activate(cave);
        harness.handleListChoice(player1, "WHITE");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A prevented activation does not reuse its color for the next activation")
    void preventedActivationClearsChosenColor() {
        Permanent firstCave = addReadyCave();
        Permanent secondCave = harness.addToBattlefieldAndReturn(player1, new RhysticCave());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        activate(firstCave);
        harness.handleListChoice(player1, "RED");
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        activate(secondCave);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "BLACK");
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(firstCave.isTapped()).isTrue();
        assertThat(secondCave.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can't be activated while its controller pays a cost (activate only as an instant)")
    void cannotBeActivatedWhilePayingACost() {
        Permanent firstCave = addReadyCave();
        Permanent secondCave = harness.addToBattlefieldAndReturn(player1, new RhysticCave());

        activate(firstCave);
        harness.handleListChoice(player1, "GREEN");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        int secondIndex = gd.playerBattlefields.get(player1.getId()).indexOf(secondCave);
        assertThatThrownBy(() -> gs.activateAbility(gd, player1, secondIndex, null, 0, null, null, null, null, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(secondCave.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can't be activated while paying for a resolving spell, which stays parked until the payment is answered")
    void cannotBeActivatedWhilePayingForAResolvingSpell() {
        Permanent cave = addReadyCave();
        LlanowarElves elves = new LlanowarElves();
        harness.castFromHand(player1, elves, "{G}");
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new ForceSpike()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elves.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        int caveIndex = gd.playerBattlefields.get(player1.getId()).indexOf(cave);
        assertThatThrownBy(() -> gs.activateAbility(gd, player1, caveIndex, null, 0, null, null, null, null, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(cave.isTapped()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(elves.getId()));
        harness.assertInGraveyard(player2, "Force Spike");
    }

    private Permanent addReadyCave() {
        return addReadyCave(player1);
    }

    private Permanent addReadyCave(Player activePlayer) {
        Permanent cave = harness.addToBattlefieldAndReturn(player1, new RhysticCave());
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return cave;
    }

    private void activate(Permanent cave) {
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(cave), null, null);
    }

    @Test
    @DisplayName("Manabarbs triggers once the mana is added, and not when a payment prevents it (CR 106.12a)")
    void manabarbsWaitsForTheMana() {
        Permanent cave = addReadyCave();
        harness.addToBattlefield(player2, new Manabarbs());
        harness.setLife(player1, 20);

        activate(cave);
        harness.handleListChoice(player1, "BLUE");
        harness.handleMayAbilityChosen(player1, false);
        harness.assertLife(player1, 20);
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertLife(player1, 19);

        cave.untap();
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        activate(cave);
        harness.handleListChoice(player1, "BLUE");
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();
        harness.assertLife(player1, 19);
    }
}
