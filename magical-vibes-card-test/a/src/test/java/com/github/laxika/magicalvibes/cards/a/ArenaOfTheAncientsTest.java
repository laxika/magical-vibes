package com.github.laxika.magicalvibes.cards.a;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.laxika.magicalvibes.cards.j.Johan;
import com.github.laxika.magicalvibes.cards.k.Karakas;
import com.github.laxika.magicalvibes.cards.z.ZephyrFalcon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({ArenaOfTheAncients.class, Johan.class, ZephyrFalcon.class, Karakas.class})
class ArenaOfTheAncientsTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield taps all legendary creatures")
    void entersAndTapsLegendaryCreatures() {
        Permanent ownLegendary = harness.addToBattlefieldAndReturn(player1, new Johan());
        Permanent opponentLegendary = harness.addToBattlefieldAndReturn(player2, new Johan());
        Permanent nonlegendary = harness.addToBattlefieldAndReturn(player2, new ZephyrFalcon());
        Permanent legendaryLand = harness.addToBattlefieldAndReturn(player2, new Karakas());

        harness.setHand(player1, List.of(new ArenaOfTheAncients()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(ownLegendary.isTapped()).isTrue();
        assertThat(opponentLegendary.isTapped()).isTrue();
        assertThat(nonlegendary.isTapped()).isFalse();
        assertThat(legendaryLand.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Legendary creatures remain tapped during their controllers' untap steps")
    void legendaryCreaturesDoNotUntap() {
        harness.addToBattlefield(player1, new ArenaOfTheAncients());
        Permanent opponentLegendary = harness.addToBattlefieldAndReturn(player2, new Johan());
        Permanent opponentNonlegendary = harness.addToBattlefieldAndReturn(player2, new ZephyrFalcon());
        opponentLegendary.tap();
        opponentNonlegendary.tap();

        advanceToUpkeep(player2);

        assertThat(opponentLegendary.isTapped()).isTrue();
        assertThat(opponentNonlegendary.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The controller's legendary creatures stay tapped but legendary lands untap")
    void controllerLegendaryCreaturesDoNotUntap() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new ArenaOfTheAncients());
        Permanent legendary = harness.addToBattlefieldAndReturn(player1, new Johan());
        Permanent nonlegendary = harness.addToBattlefieldAndReturn(player1, new ZephyrFalcon());
        Permanent legendaryLand = harness.addToBattlefieldAndReturn(player1, new Karakas());
        arena.tap();
        legendary.tap();
        nonlegendary.tap();
        legendaryLand.tap();

        advanceToUpkeep(player1);

        assertThat(legendary.isTapped()).isTrue();
        assertThat(nonlegendary.isTapped()).isFalse();
        assertThat(legendaryLand.isTapped()).isFalse();
        assertThat(arena.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A tapped Arena still prevents opposing legendary creatures from untapping")
    void tappedArenaStillPreventsUntapping() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new ArenaOfTheAncients());
        Permanent legendary = harness.addToBattlefieldAndReturn(player2, new Johan());
        arena.tap();
        legendary.tap();

        advanceToUpkeep(player2);

        assertThat(arena.isTapped()).isTrue();
        assertThat(legendary.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A face-down Arena has no abilities, so legendary creatures untap")
    void faceDownArenaDoesNotPreventUntapping() {
        faceDown(player1, new ArenaOfTheAncients());
        Permanent legendary = harness.addToBattlefieldAndReturn(player2, new Johan());
        legendary.tap();

        advanceToUpkeep(player2);

        assertThat(legendary.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A face-down legendary creature isn't legendary, so it untaps")
    void faceDownLegendaryCreatureUntaps() {
        harness.addToBattlefield(player1, new ArenaOfTheAncients());
        Permanent faceDownLegendary = faceDown(player2, new Johan());
        faceDownLegendary.tap();

        advanceToUpkeep(player2);

        assertThat(faceDownLegendary.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Legendary creatures entering after Arena are not tapped on entry but cannot untap later")
    void laterLegendaryCreatureIsNotTappedOnEntry() {
        harness.setHand(player1, List.of(new ArenaOfTheAncients()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        Permanent legendary = harness.enterBattlefieldAndReturn(player2, new Johan());
        resolveAllTriggers();

        assertThat(legendary.isTapped()).isFalse();

        legendary.tap();
        advanceToUpkeep(player2);

        assertThat(legendary.isTapped()).isTrue();
    }
}
