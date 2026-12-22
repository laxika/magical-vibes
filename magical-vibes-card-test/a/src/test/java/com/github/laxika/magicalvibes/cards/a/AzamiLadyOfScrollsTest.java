package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DevotedRetainer;
import com.github.laxika.magicalvibes.cards.g.GracefulAdept;
import com.github.laxika.magicalvibes.cards.r.RendFlesh;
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

@CardUsed({AzamiLadyOfScrolls.class, GracefulAdept.class, DevotedRetainer.class, RendFlesh.class})
class AzamiLadyOfScrollsTest extends BaseCardTest {

    @Test
    @DisplayName("Summoning-sick Azami can tap herself, paying the cost before drawing")
    void summoningSickAzamiCanTapHerself() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        azami.setSummoningSick(true);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);

        assertThat(azami.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("A summoning-sick Wizard can pay the cost of tapped Azami's ability")
    void summoningSickWizardCanPayCost() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        azami.tap();
        Permanent wizard = addCreatureReady(player1, new GracefulAdept());
        wizard.setSummoningSick(true);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);

        assertThat(wizard.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Taps itself as the only Wizard and draws a card")
    void tapsItselfAndDraws() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());

        int handBefore = gd.playerHands.get(player1.getId()).size();

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(azami);
        harness.activateAbility(player1, idx, null, null);
        harness.passBothPriorities();

        assertThat(azami.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Can tap another Wizard instead of itself as the cost")
    void tapsAnotherWizard() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        Permanent wizard = addCreatureReady(player1, new GracefulAdept());

        int handBefore = gd.playerHands.get(player1.getId()).size();

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(azami);
        harness.activateAbility(player1, idx, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, wizard.getId());
        harness.passBothPriorities();

        assertThat(wizard.isTapped()).isTrue();
        assertThat(azami.isTapped()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Can tap another Wizard even when Azami is already tapped")
    void canTapAnotherWizardWithTappedSource() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        azami.tap();
        Permanent wizard = addCreatureReady(player1, new GracefulAdept());

        int handBefore = gd.playerHands.get(player1.getId()).size();

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(azami);
        harness.activateAbility(player1, idx, null, null);
        harness.passBothPriorities();

        assertThat(azami.isTapped()).isTrue();
        assertThat(wizard.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Can be activated again in response, once for each untapped Wizard")
    void canActivateOncePerUntappedWizard() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        Permanent wizard = addCreatureReady(player1, new GracefulAdept());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, azami.getId());
        harness.activateAbility(player1, 0, null, null);

        assertThat(azami.isTapped()).isTrue();
        assertThat(wizard.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Still draws a card when Azami is destroyed in response to the ability")
    void drawsWhenAzamiIsDestroyedInResponse() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        harness.setHand(player1, List.of(new RendFlesh()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player1, 0, azami.getId());

        harness.assertInGraveyard(player1, "Azami, Lady of Scrolls");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate with no untapped Wizard to tap")
    void cannotActivateWithoutUntappedWizard() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        azami.tap();

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(azami);
        assertThatThrownBy(() -> harness.activateAbility(player1, idx, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot tap a non-Wizard as the cost")
    void cannotActivateWithOnlyNonWizard() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        azami.tap();
        Permanent nonWizard = addCreatureReady(player1, new DevotedRetainer());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(azami);
        assertThatThrownBy(() -> harness.activateAbility(player1, idx, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(nonWizard.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot tap an opponent's Wizard as the cost")
    void cannotActivateWithOnlyOpponentsWizard() {
        Permanent azami = addCreatureReady(player1, new AzamiLadyOfScrolls());
        azami.tap();
        Permanent opponentWizard = addCreatureReady(player2, new GracefulAdept());

        int idx = gd.playerBattlefields.get(player1.getId()).indexOf(azami);
        assertThatThrownBy(() -> harness.activateAbility(player1, idx, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(opponentWizard.isTapped()).isFalse();
    }
}
