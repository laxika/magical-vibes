package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YasminKhan.class, Forest.class, ThinkTwice.class})
class YasminKhanTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the top card and lets its controller play it until their next end step")
    void exilesTopCardAndGrantsPlayPermissionUntilNextEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        Card topCard = new Forest();
        harness.setLibrary(player1, List.of(topCard));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(topCard.getId())).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(topCard.getId(), player1.getId());

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(topCard.getId());
    }

    @Test
    @DisplayName("An exiled land can be played, but not beyond the land-play limit")
    void canPlayExiledLandButCannotExceedLandPlayLimit() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        Card firstLand = new Forest();
        Card secondLand = new Forest();
        harness.setLibrary(player1, List.of(firstLand, secondLand));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        harness.castFromExile(player1, firstLand.getId());

        assertThat(gd.findExiledCard(firstLand.getId())).isNull();
        harness.assertOnBattlefield(player1, "Forest");

        yasmin.untap();
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(gd.currentStep).isEqualTo(TurnStep.PRECOMBAT_MAIN);
        assertThatThrownBy(() -> harness.castFromExile(player1, secondLand.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(secondLand.getId())).isNotNull();
    }

    @Test
    @DisplayName("An exiled instant can be cast on an opponent's turn by paying its mana cost")
    void canCastExiledInstantOnOpponentsTurnByPayingItsManaCost() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        Card instant = new ThinkTwice();
        Card drawnCard = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(instant, drawnCard));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThatThrownBy(() -> harness.castFromExile(player1, instant.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(instant.getId())).isNotNull();

        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, instant.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
        harness.assertInGraveyard(player1, "Think Twice");
        assertThat(gd.findExiledCard(instant.getId())).isNull();
    }

    @Test
    @DisplayName("The exiled card can no longer be cast once the controller's next end step begins")
    void cannotCastExiledInstantOnceNextEndStepBegins() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        Card instant = new ThinkTwice();
        harness.setLibrary(player1, List.of(instant, new Forest()));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, harness::passBothPriorities);
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castFromExile(player1, instant.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(instant.getId())).isNotNull();
    }

    @Test
    @DisplayName("Activated during the end step, the exiled land can be played on the following turn")
    void activationDuringEndStepAllowsLandPlayOnFollowingTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land, new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);

        assertThatThrownBy(() -> harness.castFromExile(player1, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);
        harness.castFromExile(player1, land.getId());

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.findExiledCard(land.getId())).isNull();
    }

    @Test
    @DisplayName("With an empty library the tap cost is paid and nothing is exiled")
    void emptyLibraryStillPaysTapCostWithoutCreatingAChoice() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        harness.setLibrary(player1, List.of());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(yasmin.isTapped()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(ExilePlayPermissions.holders(gd)).isEmpty();
    }

    @Test
    @DisplayName("Summoning sickness prevents paying the tap cost")
    void summoningSicknessPreventsPayingTapCost() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addToBattlefield(player1, new YasminKhan());
        Card topCard = new Forest();
        harness.setLibrary(player1, List.of(topCard));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("The ability resolves and the permission holds after Yasmin Khan leaves the battlefield")
    void abilityStillResolvesAndPermissionSurvivesWhenYasminLeavesBattlefield() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent yasmin = addCreatureReady(player1, new YasminKhan());
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(yasmin), null, null);
        gd.playerBattlefields.get(player1.getId()).remove(yasmin);
        harness.setGraveyard(player1, List.of(yasmin.getCard()));
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        harness.castFromExile(player1, land.getId());

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertInGraveyard(player1, "Yasmin Khan");
    }
}
