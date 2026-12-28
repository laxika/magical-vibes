package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.d.DaruLancer;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SkirkProspector;
import com.github.laxika.magicalvibes.cards.s.SnarlingUndorak;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HarshMercy.class, DaruLancer.class, Plains.class, SkirkProspector.class, SnarlingUndorak.class})
class HarshMercyTest extends BaseCardTest {
    @Test
    @DisplayName("Each player chooses a type in APNAP order and creatures of any chosen type survive")
    void chosenTypesAreUnionedAcrossPlayers() {
        harness.addToBattlefield(player1, new DaruLancer());
        harness.addToBattlefield(player1, new SkirkProspector());
        harness.addToBattlefield(player2, new SnarlingUndorak());
        harness.addToBattlefield(player2, new SkirkProspector());
        cast();

        assertThat(
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, "HUMAN");
        assertThat(
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, "BEAST");

        harness.assertOnBattlefield(player1, "Daru Lancer");
        harness.assertOnBattlefield(player2, "Snarling Undorak");
        harness.assertNotOnBattlefield(player1, "Skirk Prospector");
        harness.assertNotOnBattlefield(player2, "Skirk Prospector");
    }

    @Test
    @DisplayName("Destroyed creatures can't be regenerated")
    void creaturesCannotBeRegenerated() {
        harness.addToBattlefield(player1, new DaruLancer());
        var goblin = harness.addToBattlefieldAndReturn(player1, new SkirkProspector());
        WaitingEffects.addRegenerationShields(gd, goblin.getId(), 1);
        cast();

        harness.handleListChoice(player1, "HUMAN");
        harness.handleListChoice(player2, "HUMAN");

        harness.assertNotOnBattlefield(player1, "Skirk Prospector");
        harness.assertInGraveyard(player1, "Skirk Prospector");
    }

    @Test
    @DisplayName("Only creatures are destroyed")
    void onlyCreaturesAreDestroyed() {
        harness.addToBattlefield(player1, new DaruLancer());
        harness.addToBattlefield(player1, new Plains());
        cast();

        harness.handleListChoice(player1, "GOBLIN");
        harness.handleListChoice(player2, "GOBLIN");

        harness.assertNotOnBattlefield(player1, "Daru Lancer");
        harness.assertOnBattlefield(player1, "Plains");
    }

    @Test
    @DisplayName("An opponent's chosen type protects creatures of it whoever controls them")
    void opponentsChoiceProtectsCreaturesRegardlessOfController() {
        harness.addToBattlefield(player1, new SkirkProspector());
        harness.addToBattlefield(player2, new DaruLancer());
        harness.addToBattlefield(player2, new SnarlingUndorak());
        cast();

        harness.handleListChoice(player1, "SOLDIER");
        harness.handleListChoice(player2, "GOBLIN");

        harness.assertOnBattlefield(player1, "Skirk Prospector");
        harness.assertOnBattlefield(player2, "Daru Lancer");
        harness.assertInGraveyard(player2, "Snarling Undorak");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Nothing is destroyed until every player has chosen")
    void destructionWaitsUntilBothPlayersHaveChosen() {
        harness.addToBattlefield(player1, new DaruLancer());
        harness.addToBattlefield(player2, new SkirkProspector());
        cast();

        harness.handleListChoice(player1, "BEAST");

        harness.assertOnBattlefield(player1, "Daru Lancer");
        harness.assertOnBattlefield(player2, "Skirk Prospector");

        harness.handleListChoice(player2, "BEAST");

        harness.assertInGraveyard(player1, "Daru Lancer");
        harness.assertInGraveyard(player2, "Skirk Prospector");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Players choose a type even when nobody controls a creature")
    void playersChooseEvenWhenNeitherControlsCreatures() {
        cast();

        assertThat(
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleListChoice(player1, "HUMAN");
        assertThat(
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, "HUMAN");

        harness.assertInGraveyard(player1, "Harsh Mercy");
        assertThat(gd.stack).isEmpty();
        assertThat(
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
    }

    @Test
    @DisplayName("A face-down creature has no creature type and is destroyed")
    void faceDownCreatureIsDestroyedEvenWhenItsPrintedTypeWasChosen() {
        harness.setHand(player1, List.of(new DaruLancer()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        var lancer = findPermanent(player1, "Daru Lancer");
        assertThat(lancer.isFaceDown()).isTrue();
        cast();

        harness.handleListChoice(player1, "HUMAN");
        harness.handleListChoice(player2, "SOLDIER");

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .doesNotContain(lancer);
        harness.assertInGraveyard(player1, "Daru Lancer");
    }

    private void cast() {
        harness.castFromHand(player1, new HarshMercy(), "{2}{W}");
        harness.passBothPriorities();
    }
}
