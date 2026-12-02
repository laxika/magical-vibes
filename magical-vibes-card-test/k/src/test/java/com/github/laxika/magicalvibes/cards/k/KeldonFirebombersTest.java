package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.r.RhysticCave;
import com.github.laxika.magicalvibes.cards.t.TajuruPreserver;
import com.github.laxika.magicalvibes.cards.w.WintermoonMesa;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KeldonFirebombers.class, KeldonBerserker.class, RhysticCave.class,
        WintermoonMesa.class, TajuruPreserver.class})
class KeldonFirebombersTest extends BaseCardTest {

    @Test
    @DisplayName("Each player keeps three lands of their choice, then all the rest are sacrificed together")
    void eachPlayerKeepsThreeLandsThenSacrificesTheRest() {
        addLands(player1, 5);
        addLands(player2, 4);
        harness.addToBattlefield(player1, new KeldonBerserker());
        harness.addToBattlefield(player2, new KeldonBerserker());
        harness.forceActivePlayer(player1);

        castKeldonFirebombers();
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice player1Choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(player1Choice).isNotNull();
        assertThat(player1Choice.playerId()).isEqualTo(player1.getId());
        assertThat(player1Choice.maxCount()).isEqualTo(3);
        List<java.util.UUID> player1Kept = landIds(player1, 3);

        harness.handleMultiplePermanentsChosen(player1, player1Kept);
        assertThat(landCount(player1)).isEqualTo(5);

        PendingInteraction.MultiPermanentChoice player2Choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(player2Choice).isNotNull();
        assertThat(player2Choice.playerId()).isEqualTo(player2.getId());
        assertThat(player2Choice.maxCount()).isEqualTo(3);

        harness.handleMultiplePermanentsChosen(player2, landIds(player2, 3));

        assertThat(landCount(player1)).isEqualTo(3);
        assertThat(landCount(player2)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getId)
                .containsAll(player1Kept);
        harness.assertOnBattlefield(player1, "Keldon Berserker");
        harness.assertOnBattlefield(player2, "Keldon Berserker");
    }

    @Test
    @DisplayName("Players with three or fewer lands keep all of them unasked")
    void playersWithThreeOrFewerLandsDoNotSacrificeAny() {
        addLands(player1, 3);
        addLands(player2, 2);
        harness.addToBattlefield(player2, new KeldonBerserker());

        castKeldonFirebombers();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isEqualTo(3);
        assertThat(landCount(player2)).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Keldon Berserker");
    }

    @Test
    @DisplayName("An opponent protected from sacrifice keeps all their lands after choosing")
    void opponentCannotCauseProtectedPlayerToSacrificeLands() {
        addLands(player1, 3);
        addLands(player2, 4);
        harness.addToBattlefield(player2, new TajuruPreserver());
        harness.forceActivePlayer(player1);

        castKeldonFirebombers();
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player2, landIds(player2, 3));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isEqualTo(3);
        assertThat(landCount(player2)).isEqualTo(4);
        harness.assertOnBattlefield(player2, "Tajuru Preserver");
    }

    @Test
    @DisplayName("Sacrifice protection doesn't stop its controller's own ability")
    void sacrificeProtectionDoesNotPreventYourOwnAbility() {
        addLands(player1, 4);
        addLands(player2, 3);
        harness.addToBattlefield(player1, new TajuruPreserver());
        harness.forceActivePlayer(player1);

        castKeldonFirebombers();
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, landIds(player1, 3));

        assertThat(landCount(player1)).isEqualTo(3);
        assertThat(landCount(player2)).isEqualTo(3);
    }

    @Test
    @DisplayName("Only the opponent with more than three lands chooses, and the land they didn't keep is sacrificed")
    void onlyOpponentWithExcessLandsChoosesAndSacrificesSelectedLand() {
        addLands(player2, 4);
        harness.forceActivePlayer(player1);
        java.util.UUID unkeptLand = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof WintermoonMesa)
                .map(Permanent::getId)
                .findFirst().orElseThrow();
        List<java.util.UUID> kept = landIds(player2, 4).stream().filter(id -> !id.equals(unkeptLand)).toList();

        castKeldonFirebombers();
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.maxCount()).isEqualTo(3);
        assertThat(landCount(player2)).isEqualTo(4);

        harness.handleMultiplePermanentsChosen(player2, kept);

        assertThat(landCount(player1)).isZero();
        assertThat(landCount(player2)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(unkeptLand));
        harness.assertInGraveyard(player2, "Wintermoon Mesa");
        harness.assertOnBattlefield(player1, "Keldon Firebombers");
    }

    @Test
    @DisplayName("With no lands anywhere nothing is chosen or sacrificed")
    void noLandsOnEitherSideLeavesFirebombersOnBattlefieldWithoutChoice() {
        castKeldonFirebombers();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(landCount(player1)).isZero();
        assertThat(landCount(player2)).isZero();
        harness.assertOnBattlefield(player1, "Keldon Firebombers");
    }

    private void castKeldonFirebombers() {
        harness.castFromHand(player1, new KeldonFirebombers(), "{3}{R}{R}");
    }

    private void addLands(Player player, int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player, i % 2 == 0 ? new RhysticCave() : new WintermoonMesa());
        }
    }

    private List<java.util.UUID> landIds(Player player, int count) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof RhysticCave
                        || permanent.getCard() instanceof WintermoonMesa)
                .limit(count)
                .map(Permanent::getId)
                .toList();
    }

    private long landCount(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof RhysticCave
                        || permanent.getCard() instanceof WintermoonMesa)
                .count();
    }
}
