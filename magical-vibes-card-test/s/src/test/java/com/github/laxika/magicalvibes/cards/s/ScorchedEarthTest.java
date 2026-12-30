package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FightingDrake;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ScorchedEarth.class, FightingDrake.class, Forest.class, Island.class, Mountain.class, Capsize.class})
class ScorchedEarthTest extends BaseCardTest {

    @Test
    @DisplayName("X=2 discards two land cards and destroys two target lands")
    void destroysXLandsForTwoDiscardedLands() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 3); // X=2: {2}{R}

        UUID forestId = harness.getPermanentId(player2, "Forest");
        UUID islandId = harness.getPermanentId(player2, "Island");

        harness.castSorceryWithDiscards(player1, 0, 2, List.of(forestId, islandId), List.of(1, 2));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Forest");
        harness.assertInGraveyard(player2, "Island");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(c -> c.getName().equals("Mountain")).hasSize(2);
    }

    @Test
    @DisplayName("X=0 discards nothing and destroys nothing")
    void xZeroDoesNothing() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 1); // X=0: {0}{R}

        harness.castSorceryWithDiscards(player1, 0, 0, List.of(), List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Cannot discard a nonland card to pay the additional cost")
    void cannotDiscardNonlandCard() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new ScorchedEarth(), new FightingDrake()));
        harness.addMana(player1, ManaColor.RED, 2); // X=1

        UUID forestId = harness.getPermanentId(player2, "Forest");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 1, List.of(forestId), List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("a land card");
    }

    @Test
    @DisplayName("Cannot cast when fewer than X land cards are available to discard")
    void cannotCastWithTooFewLandCards() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 3); // X=2

        UUID forestId = harness.getPermanentId(player2, "Forest");
        UUID islandId = harness.getPermanentId(player2, "Island");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 2, List.of(forestId, islandId), List.of(1, 2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("There is no card 2 in your hand");
    }

    @Test
    @DisplayName("Must discard exactly X land cards")
    void mustDiscardExactlyX() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 3); // X=2

        UUID forestId = harness.getPermanentId(player2, "Forest");
        UUID islandId = harness.getPermanentId(player2, "Island");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 2, List.of(forestId, islandId), List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard 2");
    }

    @Test
    @DisplayName("Cannot target a nonland permanent")
    void cannotTargetNonland() {
        harness.addToBattlefield(player2, new FightingDrake());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 2); // X=1

        UUID drakeId = harness.getPermanentId(player2, "Fighting Drake");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 1, List.of(drakeId), List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("lands");
    }

    @Test
    @DisplayName("Cannot target more lands than X")
    void cannotTargetMoreThanX() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 2); // X=1

        UUID forestId = harness.getPermanentId(player2, "Forest");
        UUID islandId = harness.getPermanentId(player2, "Island");

        assertThatThrownBy(() ->
                harness.castSorceryWithDiscards(player1, 0, 1, List.of(forestId, islandId), List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must target between");
    }

    @Test
    @DisplayName("Can destroy your own lands")
    void canTargetOwnLands() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 2); // X=1

        UUID forestId = harness.getPermanentId(player1, "Forest");

        harness.castSorceryWithDiscards(player1, 0, 1, List.of(forestId), List.of(1));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Must choose exactly X targets even when paying the full discard cost")
    void cannotTargetFewerLandsThanX() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID forestId = harness.getPermanentId(player2, "Forest");

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(
                player1, 0, 2, List.of(forestId), List.of(1, 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Positive X requires targets")
    void cannotChooseNoTargetsForPositiveX() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(
                player1, 0, 1, List.of(), List.of(1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The same land cannot be chosen twice")
    void cannotChooseDuplicateTargets() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID forestId = harness.getPermanentId(player2, "Forest");

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(
                player1, 0, 2, List.of(forestId, forestId), List.of(1, 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The same land card cannot pay two discards")
    void cannotChooseDuplicateDiscards() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain(), new Mountain()));
        harness.addMana(player1, ManaColor.RED, 3);

        UUID forestId = harness.getPermanentId(player2, "Forest");
        UUID islandId = harness.getPermanentId(player2, "Island");

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(
                player1, 0, 2, List.of(forestId, islandId), List.of(1, 1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Discards are paid before resolution and remaining legal targets are destroyed")
    void destroysRemainingTargetAfterOneLandLeaves() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.setHand(player1, List.of(new ScorchedEarth(), new Mountain(), new Mountain()));
        harness.setHand(player2, List.of(new Capsize()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player2, ManaColor.BLUE, 3);

        UUID forestId = harness.getPermanentId(player2, "Forest");
        UUID islandId = harness.getPermanentId(player2, "Island");

        harness.castSorceryWithDiscards(player1, 0, 2, List.of(forestId, islandId), List.of(1, 2));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(c -> c.getName().equals("Mountain")).hasSize(2);
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player2, "Island");

        harness.castAndResolveInstant(player2, 0, forestId);
        harness.passBothPriorities();

        harness.assertInHand(player2, "Forest");
        harness.assertNotInGraveyard(player2, "Forest");
        harness.assertInGraveyard(player2, "Island");
        harness.assertInGraveyard(player1, "Scorched Earth");
    }

    @Test
    @DisplayName("Discarded lands stay in the graveyard when all targets become illegal")
    void doesNotRefundDiscardsWhenAllTargetsLeave() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new Mountain(), new ScorchedEarth()));
        harness.setHand(player2, List.of(new Capsize()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.BLUE, 3);

        UUID forestId = harness.getPermanentId(player2, "Forest");

        harness.castSorceryWithDiscards(player1, 1, 1, List.of(forestId), List.of(0));
        harness.assertInGraveyard(player1, "Mountain");
        harness.castAndResolveInstant(player2, 0, forestId);
        harness.passBothPriorities();

        harness.assertInHand(player2, "Forest");
        harness.assertNotInGraveyard(player2, "Forest");
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertInGraveyard(player1, "Scorched Earth");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
