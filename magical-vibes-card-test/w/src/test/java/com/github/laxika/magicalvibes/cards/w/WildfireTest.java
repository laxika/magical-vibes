package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.a.AncientSilverback;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import com.github.laxika.magicalvibes.cards.s.ShivanHellkite;
import com.github.laxika.magicalvibes.cards.t.ThunderingGiant;

@CardUsed({AncientSilverback.class, Forest.class, GrizzlyBears.class, Mountain.class, Wildfire.class, ShivanHellkite.class, ThunderingGiant.class})
class WildfireTest extends BaseCardTest {

    private void addLands(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new Mountain());
            harness.addToBattlefield(player2, new Forest());
        }
    }

    private void castWildfire() {
        harness.castFromHand(player1, new Wildfire(), "{4}{R}{R}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Each player with exactly four lands sacrifices all of them")
    void eachPlayerSacrificesFourLands() {
        addLands(4);

        castWildfire();

        assertThat(landCount(player1)).isZero();
        assertThat(landCount(player2)).isZero();
    }

    @Test
    @DisplayName("A player with fewer than four lands sacrifices all of them")
    void playerWithFewerLandsSacrificesAll() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());

        castWildfire();

        assertThat(landCount(player1)).isZero();
        assertThat(landCount(player2)).isZero();
    }

    @Test
    @DisplayName("A player with more than four lands chooses which four to sacrifice")
    void playerWithMoreLandsChooses() {
        // player1 has exactly 4 (auto), player2 has 5 (must choose 4)
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
        harness.addToBattlefield(player2, new Mountain());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new Forest());
        }

        castWildfire();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.maxCount()).isEqualTo(4);
        assertThat(choice.context()).isInstanceOf(MultiPermanentChoiceContext.ChoosePermanents.class);

        List<UUID> toSacrifice = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Forest"))
                .map(Permanent::getId)
                .toList();
        harness.handleMultiplePermanentsChosen(player2, toSacrifice);

        assertThat(landCount(player2)).isEqualTo(1);
        harness.assertOnBattlefield(player2, "Mountain");
        assertThat(landCount(player1)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Deals 4 damage to each creature, killing small creatures and sparing large ones")
    void dealsFourDamageToEachCreature() {
        addLands(4);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new AncientSilverback());

        castWildfire();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Ancient Silverback");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Both players choose four lands before Wildfire deals damage")
    void bothPlayersChooseFourLandsBeforeDamage() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Mountain());
            harness.addToBattlefield(player2, new Forest());
        }
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new AncientSilverback());

        castWildfire();

        PendingInteraction.MultiPermanentChoice player1Choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(player1Choice).isNotNull();
        assertThat(player1Choice.playerId()).isEqualTo(player1.getId());
        assertThat(player1Choice.maxCount()).isEqualTo(4);
        harness.handleMultiplePermanentsChosen(player1, player1Choice.validIds().subList(0, 4));

        PendingInteraction.MultiPermanentChoice player2Choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(player2Choice).isNotNull();
        assertThat(player2Choice.playerId()).isEqualTo(player2.getId());
        assertThat(player2Choice.maxCount()).isEqualTo(4);
        harness.handleMultiplePermanentsChosen(player2, player2Choice.validIds().subList(0, 4));

        assertThat(landCount(player1)).isEqualTo(1);
        assertThat(landCount(player2)).isEqualTo(1);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Ancient Silverback");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Still deals damage when no player has lands to sacrifice")
    void dealsDamageWhenNoLandsAreAvailable() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new AncientSilverback());
        harness.addToBattlefield(player2, new AncientSilverback());

        castWildfire();

        assertThat(harness.getGameData().interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Ancient Silverback");
        harness.assertOnBattlefield(player2, "Ancient Silverback");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    private long landCount(Player player) {
        return countPermanents(player, "Mountain")
                + countPermanents(player, "Forest");
    }

    @Test
    @DisplayName("Sacrifices and damage wait until both players have chosen their lands")
    void sacrificesAndDamageWaitForAllChoices() {
        addLands(5);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new AncientSilverback());

        castWildfire();

        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, firstChoice.validIds().subList(0, 4));

        assertThat(landCount(player1)).isEqualTo(5);
        assertThat(landCount(player2)).isEqualTo(5);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(findPermanent(player2, "Ancient Silverback").getMarkedDamage()).isZero();

        PendingInteraction.MultiPermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, secondChoice.validIds().subList(0, 4));

        assertThat(landCount(player1)).isEqualTo(1);
        assertThat(landCount(player2)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(findPermanent(player2, "Ancient Silverback").getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Marks exactly four damage on surviving creatures on both sides")
    void marksFourDamageOnSurvivingCreatures() {
        harness.addToBattlefield(player1, new AncientSilverback());
        harness.addToBattlefield(player2, new AncientSilverback());

        castWildfire();

        assertThat(findPermanent(player1, "Ancient Silverback").getMarkedDamage()).isEqualTo(4);
        assertThat(findPermanent(player2, "Ancient Silverback").getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("A player with no lands still has their creatures dealt damage")
    void playerWithNoLandsStillHasCreaturesDamaged() {
        harness.addToBattlefield(player1, new AncientSilverback());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castWildfire();

        harness.assertOnBattlefield(player1, "Ancient Silverback");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Deals 4 damage to each creature, killing small creatures and sparing large ones")
    void dealsFourDamageToEachCreatureUpstreamReview() {
        addLands(4);
        harness.addToBattlefield(player1, new ThunderingGiant());
        harness.addToBattlefield(player2, new ThunderingGiant());
        harness.addToBattlefield(player2, new ShivanHellkite());

        castWildfire();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player1, "Thundering Giant");
        harness.assertNotOnBattlefield(player2, "Thundering Giant");
        harness.assertOnBattlefield(player2, "Shivan Hellkite");
    }
}
