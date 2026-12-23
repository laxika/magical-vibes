package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.OmegaMyr;
import com.github.laxika.magicalvibes.cards.s.SigardaHostOfHerons;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarterInBlood.class, BloodArtist.class, OmegaMyr.class, Mountain.class, SigardaHostOfHerons.class})
class BarterInBloodTest extends BaseCardTest {

    private void castBarter() {
        harness.castFromHand(player1, new BarterInBlood(), "{2}{B}{B}");
        harness.passBothPriorities();
    }

    private List<UUID> creatureIds(com.github.laxika.magicalvibes.model.Player player) {
        return findPermanents(player, "Omega Myr").stream()
                .map(Permanent::getId)
                .toList();
    }

    private long creatureCount(com.github.laxika.magicalvibes.model.Player player) {
        return countPermanents(player, "Omega Myr");
    }

    @Test
    @DisplayName("Each player with exactly two creatures loses both without a prompt")
    void bothPlayersWithTwoCreaturesLoseBoth() {
        harness.addToBattlefield(player1, new OmegaMyr());
        harness.addToBattlefield(player1, new OmegaMyr());
        harness.addToBattlefield(player2, new OmegaMyr());
        harness.addToBattlefield(player2, new OmegaMyr());

        castBarter();

        assertThat(harness.getGameData().interaction.activeInteraction()).isNull();
        assertThat(creatureCount(player1)).isZero();
        assertThat(creatureCount(player2)).isZero();
    }

    @Test
    @DisplayName("A player with only one creature sacrifices just that one")
    void playerWithOneCreatureSacrificesIt() {
        harness.addToBattlefield(player1, new OmegaMyr());
        harness.addToBattlefield(player2, new OmegaMyr());

        castBarter();

        assertThat(creatureCount(player1)).isZero();
        assertThat(creatureCount(player2)).isZero();
    }

    @Test
    @DisplayName("Only creatures are sacrificed — lands are untouched")
    void landsAreNotSacrificed() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new OmegaMyr());
        harness.addToBattlefield(player2, new Mountain());

        castBarter();

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertOnBattlefield(player2, "Mountain");
        assertThat(creatureCount(player1)).isZero();
    }

    @Test
    @DisplayName("A player with three or more creatures chooses which two to sacrifice")
    void playerWithMoreThanTwoCreaturesChooses() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new OmegaMyr());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new OmegaMyr());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new OmegaMyr());
        Permanent fourth = harness.addToBattlefieldAndReturn(player1, new OmegaMyr());
        // Player2 has exactly two — auto-marked, deferred until player1 has chosen
        harness.addToBattlefield(player2, new OmegaMyr());
        harness.addToBattlefield(player2, new OmegaMyr());

        castBarter();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.maxCount()).isEqualTo(2);
        // Player2's two creatures are deferred for the simultaneous sacrifice (CR 101.4)
        assertThat(((MultiPermanentChoiceContext.ForcedSacrifice) choice.context()).accumulatedSacrificeIds())
                .hasSize(2);
        assertThat(creatureCount(player2)).isEqualTo(2);

        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), third.getId()));

        assertThat(findPermanents(player1, "Omega Myr").stream().map(Permanent::getId).toList())
                .containsExactly(second.getId(), fourth.getId());
        assertThat(creatureCount(player2)).isZero();
    }

    @Test
    @DisplayName("Both players choose in APNAP order and everything is sacrificed simultaneously")
    void bothPlayersChooseSequentially() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new OmegaMyr());
        }
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new OmegaMyr());
        }

        castBarter();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).stream().limit(2).toList());

        // Nothing sacrificed yet — player1's picks wait for player2's choice
        assertThat(creatureCount(player1)).isEqualTo(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleMultiplePermanentsChosen(player2, creatureIds(player2).stream().limit(2).toList());

        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(creatureCount(player2)).isEqualTo(2);
    }

    @Test
    @DisplayName("A player with no creatures is unaffected")
    void playerWithNoCreaturesIsUnaffected() {
        harness.addToBattlefield(player1, new OmegaMyr());
        harness.addToBattlefield(player1, new OmegaMyr());

        castBarter();

        assertThat(creatureCount(player1)).isZero();
        assertThat(creatureCount(player2)).isZero();
    }

    @Test
    @DisplayName("A player cannot decline the mandatory sacrifice")
    void cannotChooseNoCreaturesWhenTwoMustBeSacrificed() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new OmegaMyr());
        }

        castBarter();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creatureCount(player1)).isEqualTo(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();

        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).stream().limit(2).toList());

        assertThat(creatureCount(player1)).isEqualTo(1);
    }

    @Test
    @DisplayName("A player cannot sacrifice only one when at least two creatures are available")
    void cannotChooseOnlyOneCreatureWhenTwoMustBeSacrificed() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new OmegaMyr());
        }

        castBarter();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(
                player1, creatureIds(player1).stream().limit(1).toList()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creatureCount(player1)).isEqualTo(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();

        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).stream().limit(2).toList());

        assertThat(creatureCount(player1)).isEqualTo(1);
    }

    @Test
    @DisplayName("Player two chooses first when player two is the active player")
    void playerTwoChoosesFirstOnTheirTurn() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new OmegaMyr());
            harness.addToBattlefield(player2, new OmegaMyr());
        }
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new BarterInBlood(), "{2}{B}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, creatureIds(player2).stream().limit(2).toList());

        assertThat(creatureCount(player2)).isEqualTo(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).stream().limit(2).toList());

        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(creatureCount(player2)).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Omega Myr"))).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId()).stream()
                .filter(card -> card.getName().equals("Omega Myr"))).hasSize(2);
        harness.assertInGraveyard(player2, "Barter in Blood");
    }

    @Test
    @DisplayName("A sacrificed Blood Artist sees every creature both players sacrifice with it, itself included")
    void sacrificedCreaturesDieSimultaneouslyAfterChoices() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new OmegaMyr());
        }
        harness.addToBattlefield(player2, new BloodArtist());
        harness.addToBattlefield(player2, new OmegaMyr());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        castBarter();
        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).stream().limit(2).toList());

        for (int i = 0; i < 4; i++) {
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
            harness.handlePermanentChosen(player2, player1.getId());
        }
        assertThat(gd.stack).hasSize(4);
        for (int i = 0; i < 4; i++) {
            harness.passBothPriorities();
        }

        harness.assertInGraveyard(player2, "Blood Artist");
        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(creatureCount(player2)).isZero();
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 24);
    }

    @Test
    @DisplayName("The caster still chooses two creatures while an opponent with Sigarda sacrifices nothing")
    void protectedOpponentIsSkippedWhileCasterChooses() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new OmegaMyr());
            harness.addToBattlefield(player2, new OmegaMyr());
        }
        harness.addToBattlefield(player2, new SigardaHostOfHerons());

        castBarter();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).stream().limit(2).toList());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(creatureCount(player2)).isEqualTo(3);
        harness.assertOnBattlefield(player2, "Sigarda, Host of Herons");
    }
}
