package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.f.FangrenHunter;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SomberHoverguard.class, AlphaMyr.class, FangrenHunter.class})
class SomberHoverguardTest extends BaseCardTest {

    @Test
    @DisplayName("Affinity for artifacts reduces the generic mana cost")
    void affinityForArtifactsReducesGenericCost() {
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new AlphaMyr());
        }
        harness.setHand(player1, List.of(new SomberHoverguard()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(gameData.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Affinity counts only artifacts controlled by the spell's controller")
    void affinityCountsOnlyControlledArtifacts() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player2, new AlphaMyr());
        }
        harness.setHand(player1, List.of(new SomberHoverguard()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Affinity reduces the generic cost by one for each artifact")
    void affinityReducesGenericCostOnePerArtifact() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new AlphaMyr());
        }
        harness.setHand(player1, List.of(new SomberHoverguard()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Affinity does not count nonartifact permanents")
    void affinityDoesNotCountNonartifactPermanents() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new FangrenHunter());
        }
        harness.setHand(player1, List.of(new SomberHoverguard()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Affinity cannot pay the blue mana requirement")
    void affinityDoesNotReduceColoredCost() {
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new AlphaMyr());
        }
        harness.setHand(player1, List.of(new SomberHoverguard()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Artifacts in hand and graveyard do not contribute to affinity")
    void affinityIgnoresArtifactsOutsideBattlefield() {
        harness.setHand(player1, List.of(new SomberHoverguard(), new AlphaMyr(), new AlphaMyr()));
        harness.setGraveyard(player1, List.of(new AlphaMyr(), new AlphaMyr(), new AlphaMyr()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Somber Hoverguard");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Somber Hoverguard cannot be blocked by a creature without flying or reach")
    void flyingPreventsGroundBlockers() {
        addCreatureReady(player1, new SomberHoverguard());
        addCreatureReady(player2, new FangrenHunter());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("flying");
    }
}
