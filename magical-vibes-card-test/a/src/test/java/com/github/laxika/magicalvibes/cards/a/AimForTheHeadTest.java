package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.p.PersistentSpecimen;
import com.github.laxika.magicalvibes.cards.s.SelhoffEntomber;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AimForTheHead.class, PersistentSpecimen.class, SelhoffEntomber.class, FirdochCore.class})
class AimForTheHeadTest extends BaseCardTest {

    @Test
    @DisplayName("Exile mode exiles a target Zombie")
    void exileModeExilesTargetZombie() {
        Permanent zombie = harness.addToBattlefieldAndReturn(player2, new SelhoffEntomber());
        cast(0, zombie.getId());

        harness.assertNotOnBattlefield(player2, "Selhoff Entomber");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Selhoff Entomber"));
    }

    @Test
    @DisplayName("Hand mode makes the target opponent exile two cards")
    void handModeExilesTwoCardsFromTargetOpponentsHand() {
        harness.setHand(player2, List.of(new PersistentSpecimen(), new PersistentSpecimen()));
        cast(1, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();

        assertThat(gd.getPlayerExiledCards(player2.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exile mode cannot target a non-Zombie creature")
    void exileModeRequiresZombie() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new PersistentSpecimen());

        assertThatThrownBy(() -> cast(0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a Zombie");
    }

    @Test
    @DisplayName("Hand mode cannot target its controller")
    void handModeRequiresOpponent() {
        assertThatThrownBy(() -> cast(1, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @DisplayName("Exile mode can exile a Zombie its caster controls")
    void exileModeCanExileOwnZombie() {
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new SelhoffEntomber());
        cast(0, zombie.getId());

        harness.assertNotOnBattlefield(player1, "Selhoff Entomber");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(zombie.getCard());
    }

    @Test
    @DisplayName("Exile mode can exile a noncreature permanent with changeling")
    void exileModeCanExileNoncreatureZombie() {
        Permanent zombie = harness.addToBattlefieldAndReturn(player2, new FirdochCore());
        cast(0, zombie.getId());

        harness.assertNotOnBattlefield(player2, "Firdoch Core");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(zombie.getCard());
    }

    @Test
    @DisplayName("Hand mode exiles the only card in the target opponent's hand")
    void handModeExilesOnlyCardWhenOpponentHasOne() {
        PersistentSpecimen card = new PersistentSpecimen();
        harness.setHand(player2, List.of(card));
        cast(1, player2.getId());

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(card);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Hand mode exiles nothing when the target opponent's hand is empty")
    void handModeResolvesWithEmptyHand() {
        harness.setHand(player2, List.of());
        cast(1, player2.getId());

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Aim for the Head");
    }

    @Test
    @DisplayName("Target opponent can't choose fewer than two cards when they have more")
    void opponentCannotChooseFewerThanTwoCards() {
        PersistentSpecimen retained = new PersistentSpecimen();
        PersistentSpecimen first = new PersistentSpecimen();
        PersistentSpecimen second = new PersistentSpecimen();
        harness.setHand(player2, List.of(retained, first, second));
        cast(1, player2.getId());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(first.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();

        harness.handleMultipleCardsChosen(player2, List.of(first.getId(), second.getId()));
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactlyInAnyOrder(first, second);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(retained);
    }

    @Test
    @DisplayName("Exile mode does nothing when the target Zombie has left the battlefield")
    void exileModeDoesNothingWhenTargetIsGone() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SelhoffEntomber());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new SelhoffEntomber());
        harness.setHand(player1, List.of(new AimForTheHead()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castSorcery(player1, 0, 0, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(other);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Aim for the Head");
    }

    @Test
    @DisplayName("Target opponent, not the caster, chooses which two cards to exile")
    void opponentChoosesWhichTwoCardsToExile() {
        PersistentSpecimen retained = new PersistentSpecimen();
        SelhoffEntomber first = new SelhoffEntomber();
        PersistentSpecimen second = new PersistentSpecimen();
        harness.setHand(player2, List.of(retained, first, second));
        cast(1, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player2, List.of(first.getId(), second.getId()));

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(retained);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(first, second);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    private void cast(int mode, java.util.UUID targetId) {
        harness.setHand(player1, List.of(new AimForTheHead()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, mode, targetId);
    }
}
