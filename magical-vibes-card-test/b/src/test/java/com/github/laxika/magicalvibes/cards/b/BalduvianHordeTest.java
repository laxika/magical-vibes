package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.s.StormCrow;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalduvianHorde.class, StormCrow.class, Unsummon.class, RayOfCommand.class, Cloudshift.class})
class BalduvianHordeTest extends BaseCardTest {

    // ===== ETB prompt =====

    @Test
    @DisplayName("ETB with a card in hand prompts the may ability choice")
    void etbWithCardInHandPromptsMayAbility() {
        castBalduvianHordeWithCardInHand();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    // ===== Accept — random discard, no card choice =====

    @Test
    @DisplayName("Accepting discards a card at random and keeps Balduvian Horde")
    void acceptingDiscardsAtRandomAndKeepsHorde() {
        castBalduvianHordeWithCardInHand();

        harness.handleMayAbilityChosen(player1, true);

        // No discard choice — the discard is at random
        assertThat(gd.interaction.activeInteraction()).isNull();

        // Balduvian Horde stays on the battlefield
        harness.assertOnBattlefield(player1, "Balduvian Horde");

        // The lone card was discarded at random
        harness.assertInGraveyard(player1, "Storm Crow");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Accepting with multiple cards discards exactly one without a card choice")
    void acceptingWithMultipleCardsDiscardsExactlyOneWithoutChoice() {
        castBalduvianHordeWithCardsInHand(new StormCrow(), new StormCrow());

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Balduvian Horde");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    // ===== Decline — sacrifice =====

    @Test
    @DisplayName("Declining sacrifices Balduvian Horde and leaves the hand untouched")
    void decliningSacrificesHorde() {
        castBalduvianHordeWithCardInHand();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Balduvian Horde");
        harness.assertInGraveyard(player1, "Balduvian Horde");
        harness.assertInHand(player1, "Storm Crow");
    }

    // ===== Empty hand — auto-sacrifice =====

    @Test
    @DisplayName("Auto-sacrifices with no card to discard")
    void autoSacrificesWithEmptyHand() {
        harness.castFromHand(player1, new BalduvianHorde(), "{2}{R}{R}");
        harness.setHand(player1, List.of());
        harness.passBothPriorities(); // resolve creature spell → ETB on stack
        harness.passBothPriorities(); // resolve ETB → auto-sacrifice

        harness.assertNotOnBattlefield(player1, "Balduvian Horde");
        harness.assertInGraveyard(player1, "Balduvian Horde");

        // No prompt — it was automatic
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    // ===== Helpers =====

    /**
     * Casts Balduvian Horde with a single card (Storm Crow) in hand so the random
     * discard is deterministic, resolving through to the may ability prompt.
     */
    private void castBalduvianHordeWithCardInHand() {
        castBalduvianHordeWithCardsInHand(new StormCrow());
    }

    private void castBalduvianHordeWithCardsInHand(Card... cards) {
        harness.castFromHand(player1, new BalduvianHorde(), "{2}{R}{R}");
        harness.setHand(player1, List.of(cards));
        harness.passBothPriorities(); // resolve creature spell → ETB on stack
        harness.passBothPriorities(); // resolve ETB → may ability prompt

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("The controller may still discard after the Horde leaves the battlefield")
    void canDiscardAfterHordeLeavesBattlefield() {
        bounceHordeBeforeTriggerResolves();

        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Balduvian Horde");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining after the Horde leaves does not sacrifice or discard the returned card")
    void canDeclineAfterHordeLeavesBattlefield() {
        bounceHordeBeforeTriggerResolves();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Balduvian Horde");
        harness.assertInHand(player1, "Storm Crow");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({BalduvianHorde.class, StormCrow.class, RayOfCommand.class})
    @DisplayName("Declining doesn't sacrifice the Horde while an opponent controls it")
    void decliningDoesNotSacrificeHordeControlledByOpponent() {
        harness.castFromHand(player1, new BalduvianHorde(), "{2}{R}{R}");
        harness.setHand(player1, List.of(new StormCrow()));
        harness.passBothPriorities();

        Permanent horde = findPermanent(player1, "Balduvian Horde");
        harness.setHand(player2, List.of(new RayOfCommand()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.castAndResolveInstant(player2, 0, horde.getId());
        harness.assertOnBattlefield(player2, "Balduvian Horde");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Balduvian Horde");
        harness.assertInHand(player1, "Storm Crow");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({BalduvianHorde.class, StormCrow.class, Cloudshift.class})
    @DisplayName("The first trigger doesn't sacrifice a Horde that was exiled and returned as a new object")
    void originalTriggerDoesNotSacrificeReturnedHorde() {
        harness.castFromHand(player1, new BalduvianHorde(), "{2}{R}{R}");
        harness.setHand(player1, List.of(new Cloudshift(), new StormCrow()));
        harness.passBothPriorities();

        Permanent original = findPermanent(player1, "Balduvian Horde");
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, original.getId());
        Permanent returned = findPermanent(player1, "Balduvian Horde");
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(gd.stack).hasSize(2);

        // The returned Horde's own trigger resolves first and takes the only card in hand.
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.assertInGraveyard(player1, "Storm Crow");
        assertThat(gd.stack).hasSize(1);

        // The original trigger can't be paid for, but its Horde is gone.
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(returned);
        harness.assertNotInGraveyard(player1, "Balduvian Horde");
    }

    private void bounceHordeBeforeTriggerResolves() {
        harness.castFromHand(player1, new BalduvianHorde(), "{2}{R}{R}");
        harness.setHand(player1, List.of(new StormCrow()));
        harness.passBothPriorities();

        var horde = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, horde.getId());
        harness.assertInHand(player1, "Balduvian Horde");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
    }
}
