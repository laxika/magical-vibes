package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MassProduction;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArniHumbleScribe.class, GrizzlyBears.class, MassProduction.class})
class ArniHumbleScribeTest extends BaseCardTest {

    @Test
    @DisplayName("Another nontoken creature entering under your control untaps Arni")
    void nontokenCreatureEnteringUntapsArni() {
        Permanent arni = addCreatureReady(player1, new ArniHumbleScribe());
        arni.tap();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(arni.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tokens entering do not trigger the untap")
    void tokensDoNotTrigger() {
        Permanent arni = addCreatureReady(player1, new ArniHumbleScribe());
        arni.tap();

        harness.castFromHand(player1, new MassProduction(), "{5}{W}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(arni.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An opponent's creature entering does not trigger the untap")
    void opponentsCreatureDoesNotTrigger() {
        Permanent arni = addCreatureReady(player1, new ArniHumbleScribe());
        arni.tap();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(arni.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Tapping loots: draws a card, then discards a card")
    void tapAbilityLoots() {
        Permanent arni = addCreatureReady(player1, new ArniHumbleScribe());
        GrizzlyBears inHand = new GrizzlyBears();
        GrizzlyBears drawn = new GrizzlyBears();
        harness.setHand(player1, List.of(inHand));
        harness.setLibrary(player1, List.of(drawn));

        harness.activateAbility(player1, 0, null, null);
        assertThat(arni.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(inHand);
    }

    @Test
    @DisplayName("Untap lets Arni loot again after a creature enters")
    void canLootAgainAfterUntap() {
        Permanent arni = addCreatureReady(player1, new ArniHumbleScribe());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(arni.isTapped()).isTrue();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(arni.isTapped()).isFalse();

        harness.activateAbility(player1, 0, null, null);
        assertThat(arni.isTapped()).isTrue();
    }
}
