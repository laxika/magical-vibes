package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BalefulMastery;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CurseOfSilence.class, GrizzlyBears.class, Shock.class, FireIce.class, BalefulMastery.class})
class CurseOfSilenceTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Curse of Silence attaches it to the target player and chooses a name")
    void resolvingAttachesAndChoosesName() {
        castCurseOfSilence();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Grizzly Bears");

        Permanent curse = findPermanent(player1, "Curse of Silence");
        assertThat(curse.getAttachedTo()).isEqualTo(player2.getId());
        assertThat(curse.getChosenName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("The enchanted player pays {2} more for spells with the chosen name")
    void taxesChosenNameForEnchantedPlayer() {
        castCurseOfSilence();
        harness.handleListChoice(player1, "Grizzly Bears");

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> harness.handleMayAbilityChosen(player1, false));
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A different player and a different name are not affected by the tax")
    void taxOnlyAppliesToEnchantedPlayerAndChosenName() {
        castCurseOfSilence();
        harness.handleListChoice(player1, "Grizzly Bears");

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        preparePlayer1MainPhase();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("When the enchanted player casts the chosen spell, sacrificing the Curse draws a card")
    void maySacrificeToDraw() {
        castCurseOfSilence();
        harness.handleListChoice(player1, "Grizzly Bears");
        harness.setLibrary(player1, List.of(new Shock()));

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 4);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Curse of Silence");
        harness.assertInGraveyard(player1, "Curse of Silence");
        harness.assertInHand(player1, "Shock");
    }

    @Test
    @DisplayName("The sacrifice decision is made on resolution, after players can respond")
    void sacrificeChoiceWaitsForTriggerResolution() {
        castCurseOfSilence();
        harness.handleListChoice(player1, "Grizzly Bears");
        harness.setLibrary(player1, List.of(new Shock()));

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 4);
        harness.castCreature(player2, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Curse of Silence");
        harness.assertNotInHand(player1, "Shock");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A nonexistent card name cannot be chosen")
    void rejectsNonexistentCardName() {
        castCurseOfSilence();

        assertThatThrownBy(() -> harness.handleListChoice(player1, "This Is Not An Oracle Card Name 123456789"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.assertNotOnBattlefield(player1, "Curse of Silence");

        harness.handleListChoice(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Curse of Silence");
    }

    @Test
    @DisplayName("Declining the sacrifice leaves the Curse in play and draws nothing")
    void decliningSacrificeKeepsCurse() {
        castCurseOfSilence();
        harness.handleListChoice(player1, "Grizzly Bears");
        harness.setLibrary(player1, List.of(new Shock()));

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 4);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Curse of Silence");
        harness.assertNotInGraveyard(player1, "Curse of Silence");
        harness.assertNotInHand(player1, "Shock");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Overlapping triggers cannot sacrifice the same Curse twice")
    void overlappingTriggersDrawOnlyOnce() {
        castCurseOfSilence();
        harness.handleListChoice(player1, "Shock");
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new Shock(), new Shock()));
        harness.addMana(player2, ManaColor.RED, 6);
        harness.castInstant(player2, 0, player1.getId());
        harness.castInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(4);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Curse of Silence");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Naming one half of a split card taxes and triggers on that half cast as a spell")
    void namingSplitHalfTaxesAndTriggersOnThatHalf() {
        harness.setHand(player2, List.of(new FireIce()));
        castCurseOfSilence();
        harness.handleListChoice(player1, "Fire");

        preparePlayer2MainPhase();
        harness.addMana(player2, ManaColor.RED, 2);
        assertThatThrownBy(() -> castFireAtPlayer1())
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        castFireAtPlayer1();

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    private void castFireAtPlayer1() {
        gs.playCard(gd, player2, CastRequest.forCard(0).targetIds(List.of(player1.getId()))
                .damageAssignments(Map.of(player1.getId(), 2)).build());
    }

    private void castCurseOfSilence() {
        harness.setHand(player1, List.of(new CurseOfSilence()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The tax applies to a spell with the chosen name cast for an alternative cost (CR 118.9d)")
    void taxesAlternativeCostOfChosenNameSpell() {
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new CurseOfSilence());
        curse.setAttachedTo(player2.getId());
        curse.setChosenName("Baleful Mastery");
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        preparePlayer2MainPhase();
        harness.setHand(player2, List.of(new BalefulMastery()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player2, 0, bear.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castInstantWithAlternateCost(player2, 0, bear.getId(), List.of());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Baleful Mastery"));
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    private void preparePlayer2MainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void preparePlayer1MainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
