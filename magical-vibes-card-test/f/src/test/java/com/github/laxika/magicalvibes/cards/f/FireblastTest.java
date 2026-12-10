package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.q.Quicksand;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Fireblast.class, FallenAskari.class, Mountain.class, Quicksand.class, ThaliaGuardianOfThraben.class})
class FireblastTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 4 damage to target player when cast for mana")
    void deals4DamageForManaCost() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Fireblast()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        harness.assertInGraveyard(player1, "Fireblast");
    }

    @Test
    @DisplayName("Deals 4 damage to a creature, destroying a 2/2")
    void deals4DamageToCreature() {
        harness.addToBattlefield(player2, new FallenAskari());
        harness.setHand(player1, List.of(new Fireblast()));
        harness.addMana(player1, ManaColor.RED, 6);

        UUID targetId = harness.getPermanentId(player2, "Fallen Askari");
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fallen Askari");
        harness.assertInGraveyard(player2, "Fallen Askari");
    }

    @Test
    @DisplayName("Alternate cost: sacrifice two Mountains instead of mana")
    void castBySacrificingTwoMountains() {
        UUID mountain1 = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        UUID mountain2 = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();

        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Fireblast()));
        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of(mountain1, mountain2));
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        harness.assertNotOnBattlefield(player1, "Mountain");
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertInGraveyard(player1, "Fireblast");
    }

    @Test
    @DisplayName("Alternate cost can sacrifice tapped Mountains")
    void castBySacrificingTappedMountains() {
        var mountain1 = harness.addToBattlefieldAndReturn(player1, new Mountain());
        var mountain2 = harness.addToBattlefieldAndReturn(player1, new Mountain());
        mountain1.tap();
        mountain2.tap();

        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Fireblast()));
        harness.castInstantWithAlternateCost(player1, 0, player2.getId(),
                List.of(mountain1.getId(), mountain2.getId()));
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertInGraveyard(player1, "Fireblast");
    }

    @Test
    @DisplayName("Alternate cost fails with fewer than two Mountains")
    void alternateCostFailsWithOneMountain() {
        UUID mountain = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();

        harness.setHand(player1, List.of(new Fireblast()));

        assertThatThrownBy(() ->
                harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of(mountain)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Alternate cost fails when sacrificing a non-Mountain")
    void alternateCostFailsWithNonMountain() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Quicksand());
        UUID mountain = harness.getPermanentId(player1, "Mountain");
        UUID nonMountain = harness.getPermanentId(player1, "Quicksand");

        harness.setHand(player1, List.of(new Fireblast()));

        assertThatThrownBy(() ->
                harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of(mountain, nonMountain)))
                .isInstanceOf(IllegalStateException.class);
    }
    @Test
    @DisplayName("Alternate cost rejects choosing the same Mountain twice")
    void alternateCostRejectsDuplicateMountain() {
        UUID mountain = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        harness.setHand(player1, List.of(new Fireblast()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, player2.getId(),
                List.of(mountain, mountain))).isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertInHand(player1, "Fireblast");
        harness.assertNotInGraveyard(player1, "Mountain");
    }

    @Test
    @DisplayName("Alternate cost cannot sacrifice an opponent's Mountain")
    void alternateCostRejectsOpponentsMountain() {
        UUID ownMountain = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        UUID opposingMountain = harness.addToBattlefieldAndReturn(player2, new Mountain()).getId();
        harness.setHand(player1, List.of(new Fireblast()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, player2.getId(),
                List.of(ownMountain, opposingMountain))).isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Mountain");
        harness.assertOnBattlefield(player2, "Mountain");
        harness.assertInHand(player1, "Fireblast");
    }

    @Test
    @DisplayName("Mountains are sacrificed when casting, before damage resolves")
    void alternateCostIsPaidBeforeResolution() {
        UUID mountain1 = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        UUID mountain2 = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        harness.setHand(player1, List.of(new Fireblast()));
        harness.setLife(player2, 20);

        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of(mountain1, mountain2));

        harness.assertNotOnBattlefield(player1, "Mountain");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        harness.assertNotInHand(player1, "Fireblast");
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);

        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        harness.assertInGraveyard(player1, "Fireblast");
    }

    @Test
    @DisplayName("Sacrificing two Mountains instead of mana still pays a spell's cost increase")
    void sacrificeAlternativeCostStillPaysCostIncrease() {
        UUID mountain1 = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        UUID mountain2 = harness.addToBattlefieldAndReturn(player1, new Mountain()).getId();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new Fireblast()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player1, 0, player2.getId(), List.of(mountain1, mountain2)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of(mountain1, mountain2));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
