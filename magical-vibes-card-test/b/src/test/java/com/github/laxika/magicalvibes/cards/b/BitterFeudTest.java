package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BitterFeud.class, Shock.class, SerraAngel.class})
class BitterFeudTest extends BaseCardTest {

    @Test
    @DisplayName("In a two-player game both players are chosen without asking")
    void choosesBothPlayersInATwoPlayerGame() {
        Permanent feud = castBitterFeud();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(feud.getChosenPlayerIds()).containsExactly(player1.getId(), player2.getId());
    }

    @Test
    @DisplayName("With three players the controller chooses two different players")
    void controllerChoosesTwoOfThreePlayers() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent feud = castBitterFeud();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId(), player3.getId()));

        assertThat(feud.getChosenPlayerIds()).containsExactly(player2.getId(), player3.getId());
    }

    @Test
    @DisplayName("The same player can't be chosen twice")
    void cannotChooseTheSamePlayerTwice() {
        harness.addOpponent("Charlie");
        castBitterFeud();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                List.of(player2.getId(), player2.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Choosing only one player is rejected, and the same choice stays awaited")
    void choosingOnePlayerIsRejectedAndChoiceStaysAwaited() {
        Player player3 = harness.addOpponent("Charlie");
        Permanent feud = castBitterFeud();
        PendingInteraction choice = gd.interaction.activeInteraction();
        UUID decisionId = gd.interaction.activeDecisionId();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.interaction.activeInteraction()).isSameAs(choice);
        assertThat(gd.interaction.activeDecisionId()).isEqualTo(decisionId);
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId(), player3.getId()));
        assertThat(feud.getChosenPlayerIds()).containsExactly(player2.getId(), player3.getId());
    }

    @Test
    @DisplayName("Doubles damage from either chosen player to the other chosen player")
    void doublesDamageBetweenChosenPlayers() {
        castBitterFeud();
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Doubles damage to a permanent controlled by the chosen player")
    void doublesDamageToChosenPlayersPermanent() {
        castBitterFeud();
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.castAndResolveInstant(player1, 0, angel.getId());

        harness.assertInGraveyard(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Doubles damage from the second chosen player to the first")
    void doublesDamageInReverseDirection() {
        castBitterFeud();
        harness.setLife(player1, 20);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Does not double damage a chosen player deals to themselves")
    void doesNotDoubleSelfDamage() {
        castBitterFeud();
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Does not double damage to the source controller's own permanent")
    void doesNotDoubleDamageToOwnPermanent() {
        castBitterFeud();
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, angel.getId());

        harness.assertOnBattlefield(player1, "Serra Angel");
        assertThat(angel.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Two Bitter Feuds each double the damage")
    void multipleFeudsQuadrupleDamage() {
        castBitterFeud();
        castBitterFeud();
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 12);
    }

    @Test
    @DisplayName("Doubles combat damage to the other chosen player")
    void doublesCombatDamage() {
        castBitterFeud();
        harness.setLife(player2, 20);
        addCreatureReady(player1, new SerraAngel());

        declareAttackers(player1, List.of(1));
        resolveCombat();

        harness.assertLife(player2, 12);
    }

    private Permanent castBitterFeud() {
        harness.setHand(player1, List.of(new BitterFeud()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceActivePlayer(player1);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        Permanent feud = findPermanent(player1, "Bitter Feud");
        return feud;
    }
}
