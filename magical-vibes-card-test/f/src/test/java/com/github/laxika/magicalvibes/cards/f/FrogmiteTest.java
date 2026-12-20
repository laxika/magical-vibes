package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.b.Bonesplitter;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Frogmite.class, Bonesplitter.class})
class FrogmiteTest extends BaseCardTest {

    @Test
    @DisplayName("Affinity for artifacts reduces the generic mana cost")
    void affinityForArtifactsReducesGenericCost() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Bonesplitter());
        }
        harness.setHand(player1, List.of(new Frogmite()));

        harness.castCreature(player1, 0);

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).hasSize(1);
    }

    @Test
    @DisplayName("Affinity reduces the generic cost by one for each artifact")
    void affinityReducesCostOncePerArtifact() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Bonesplitter());
        }
        harness.setHand(player1, List.of(new Frogmite()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);

        assertThat(harness.getGameData().stack).hasSize(1);
    }

    @Test
    @DisplayName("Affinity counts only artifacts controlled by the spell's controller")
    void affinityCountsOnlyControlledArtifacts() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new Bonesplitter());
        }
        harness.setHand(player1, List.of(new Frogmite()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Three artifacts still require one mana to cast Frogmite")
    void threeArtifactsDoNotMakeFrogmiteFree() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Bonesplitter());
        }
        harness.setHand(player1, List.of(new Frogmite()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Artifacts in hand, library, and graveyard do not reduce the cost")
    void affinityDoesNotCountArtifactCardsOutsideBattlefield() {
        harness.setHand(player1, List.of(new Frogmite(), new Bonesplitter()));
        harness.setLibrary(player1, List.of(new Bonesplitter()));
        harness.setGraveyard(player1, List.of(new Bonesplitter()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("More than four artifacts allow Frogmite to be cast and resolve without mana")
    void affinityCanExceedPrintedGenericCost() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Bonesplitter());
        }
        harness.setHand(player1, List.of(new Frogmite()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Frogmite");
        harness.assertNotInHand(player1, "Frogmite");
    }
}
