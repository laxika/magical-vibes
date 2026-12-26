package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GriffinCanyon;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.p.Python;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ForbiddenRitual.class, Python.class, GriffinCanyon.class})
class ForbiddenRitualTest extends BaseCardTest {

    private void castAt(UUID opponentId) {
        harness.setHand(player1, List.of(new ForbiddenRitual()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castSorcery(player1, 0, opponentId);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("With one nontoken permanent, auto-sacrifices it and opponent loses life when that is the only option")
    void singleNontokenAutoSacrificesAndOpponentLosesLife() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new Python());
        castAt(player2.getId());

        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player1, "Python");
        harness.assertInGraveyard(player1, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("With no nontoken permanent the spell does nothing")
    void noNontokenDoesNothing() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Python()));
        castAt(player2.getId());

        harness.assertLife(player2, 20);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Opponent may sacrifice any permanent including a land")
    void opponentMaySacrificeALand() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new Python());
        UUID canyonId = harness.addToBattlefieldAndReturn(player2, new GriffinCanyon()).getId();
        castAt(player2.getId());

        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player2, "Griffin Canyon");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Opponent may discard a card instead of losing life")
    void opponentMayDiscard() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Python()));
        harness.addToBattlefield(player1, new Python());
        castAt(player2.getId());

        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Python");
    }

    @Test
    @DisplayName("Opponent may choose to lose life when sacrifice and discard alternatives exist")
    void opponentMayChooseLifeInstead() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Python()));
        harness.addToBattlefield(player1, new Python());
        harness.addToBattlefield(player2, new GriffinCanyon());
        castAt(player2.getId());

        harness.handleListChoice(player2, "Lose 2 life");

        harness.assertLife(player2, 18);
        harness.assertOnBattlefield(player2, "Griffin Canyon");
        harness.assertInHand(player2, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Repeat can continue after the opponent discards")
    void repeatAfterOpponentDiscards() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Python()));
        UUID first = harness.addToBattlefieldAndReturn(player1, new Python()).getId();
        harness.addToBattlefield(player1, new Python());
        castAt(player2.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(first));
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player1, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Controller may repeat: second cycle sacrifices another permanent")
    void mayRepeatProcess() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        UUID first = harness.addToBattlefieldAndReturn(player1, new Python()).getId();
        harness.addToBattlefield(player1, new Python());
        castAt(player2.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(first));
        harness.assertLife(player2, 18);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        harness.handleMayAbilityChosen(player1, true);
        harness.assertLife(player2, 16);
        harness.assertNotOnBattlefield(player1, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Declining the repeat ends the process")
    void declineRepeatEnds() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        UUID first = harness.addToBattlefieldAndReturn(player1, new Python()).getId();
        harness.addToBattlefield(player1, new Python());
        castAt(player2.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(first));
        harness.assertLife(player2, 18);

        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player2, 18);
        harness.assertOnBattlefield(player1, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Token permanents do not satisfy the controller's nontoken sacrifice")
    void tokenPermanentsAreNotSacrificed() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        Python token = new Python();
        token.setToken(true);
        harness.addToBattlefield(player1, token);
        castAt(player2.getId());

        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player1, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The controller may sacrifice a nontoken land")
    void controllerSacrificesLand() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new GriffinCanyon());
        castAt(player2.getId());

        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player1, "Griffin Canyon");
        harness.assertInGraveyard(player1, "Griffin Canyon");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The opponent may sacrifice a token to avoid losing life")
    void opponentSacrificesToken() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new Python());
        Python token = new Python();
        token.setToken(true);
        UUID tokenId = harness.addToBattlefieldAndReturn(player2, token).getId();
        castAt(player2.getId());

        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player2, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A remaining token cannot fuel another repetition")
    void tokenRemainingAfterSacrificeDoesNotAllowRepeat() {
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new GriffinCanyon());
        Python token = new Python();
        token.setToken(true);
        harness.addToBattlefield(player1, token);
        castAt(player2.getId());

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Griffin Canyon");
        harness.assertOnBattlefield(player1, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Repeating after the opponent sacrifices offers a fresh penalty choice")
    void repeatAfterOpponentSacrifices() {
        harness.setHand(player2, List.of(new Python(), new Python()));
        UUID first = harness.addToBattlefieldAndReturn(player1, new Python()).getId();
        harness.addToBattlefield(player1, new Python());
        UUID land = harness.addToBattlefieldAndReturn(player2, new GriffinCanyon()).getId();
        castAt(player2.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(first));
        harness.handleListChoice(player2, "Sacrifice a permanent");
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player1, "Python");
        harness.assertInGraveyard(player2, "Griffin Canyon");
        harness.assertInGraveyard(player2, "Python");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class})
    @FailOnLegacyDepartureFallback
    @DisplayName("A repeat's lone sacrifice asks for the death replacement before the permanent leaves")
    void repeatAsksTheDeathReplacementBeforeTheLoneSacrifice() {
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        UUID first = harness.addToBattlefieldAndReturn(player1, new Python()).getId();
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        castAt(player2.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(first));
        harness.handleMayAbilityChosen(player2, false);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
        harness.assertLife(player2, 18);

        harness.handleListChoice(player1, "Put it into its owner's library");

        assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(zombie);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertLife(player2, 16);
        harness.assertInGraveyard(player1, "Forbidden Ritual");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({ForbiddenRitual.class, Python.class, GriffinCanyon.class, LibraryOfLeng.class})
    @DisplayName("Library of Leng doesn't replace the discard, which is a cost (CR 118.12a)")
    void discardIsACostForLibraryOfLeng() {
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setHand(player2, List.of(new GriffinCanyon()));
        harness.addToBattlefield(player1, new Python());
        castAt(player2.getId());

        harness.handleListChoice(player2, "Discard a card");
        harness.handleCardChosen(player2, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player2, "Griffin Canyon");
        harness.assertLife(player2, 20);
    }
}
