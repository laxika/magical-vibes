package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CarnageTyrant;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MerfolkSecretkeeper;
import com.github.laxika.magicalvibes.cards.s.SternDismissal;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.cards.v.VentureDeeper;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshioksErasure.class, AssaultBattery.class, CarnageTyrant.class, CounselOfTheSoratami.class,
        GrizzlyBears.class, MerfolkSecretkeeper.class, SternDismissal.class, Twincast.class, VentureDeeper.class})
class AshioksErasureTest extends BaseCardTest {

    @Test
    @DisplayName("ETB exiles the targeted spell")
    void etbExilesTargetSpell() {
        GrizzlyBears bears = castErasureOnSpell();

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getId)
                .containsExactly(bears.getId());
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(bears.getId()));
    }

    @Test
    @DisplayName("Opponents cannot cast spells with the exiled card's name")
    void opponentsCannotCastSpellsWithExiledName() {
        castErasureOnSpell();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("The controller can cast a spell with the exiled card's name")
    void controllerCanCastSpellsWithExiledName() {
        castErasureOnSpell();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The exiled spell returns to its owner's hand when Erasure leaves")
    void exiledSpellReturnsWhenErasureLeaves() {
        GrizzlyBears bears = castErasureOnSpell();
        Permanent erasure = findPermanent(player1, "Ashiok's Erasure");

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, erasure));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(bears);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Leaving before the enter trigger resolves still exiles the spell permanently")
    void leavingBeforeEnterTriggerResolvesStillExilesSpell() {
        GrizzlyBears bears = castErasureWithPendingEnterTrigger();
        Permanent erasure = findPermanent(player1, "Ashiok's Erasure");
        harness.setHand(player2, List.of(new SternDismissal()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, erasure.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInHand(player1, "Ashiok's Erasure");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Opponents can cast the returned spell after Erasure leaves")
    void restrictionEndsWhenErasureLeaves() {
        GrizzlyBears bears = castErasureOnSpell();
        Permanent erasure = findPermanent(player1, "Ashiok's Erasure");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, erasure));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
        harness.passBothPriorities();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell controlled by another player returns to its actual owner's hand")
    void returnsSpellToOwnerRatherThanController() {
        GrizzlyBears bears = castErasureWithPendingEnterTrigger();
        harness.inMutationScope(() -> gd.stack.stream()
                .filter(entry -> entry.getCard().getId().equals(bears.getId()))
                .findFirst().orElseThrow().setOwnerIdOverride(player1.getId()));
        harness.passBothPriorities();
        Permanent erasure = findPermanent(player1, "Ashiok's Erasure");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, erasure));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exiles a spell that can't be countered")
    void exilesSpellThatCantBeCountered() {
        startPlayer2MainPhase();
        CarnageTyrant tyrant = new CarnageTyrant();
        harness.castFromHand(player2, tyrant, "{4}{G}{G}");
        castErasureTargeting(tyrant.getId());

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(tyrant);
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player2, "Carnage Tyrant");
    }

    @Test
    @DisplayName("Exiling an adventurer card stops its creature spell but not its Adventure")
    void exiledAdventurerCardRestrictsOnlyCreatureName() {
        startPlayer2MainPhase();
        MerfolkSecretkeeper exiled = new MerfolkSecretkeeper();
        harness.castFromHand(player2, exiled, "{U}");
        castErasureTargeting(exiled.getId());
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(exiled);

        assertOnlyAdventureCanBeCast();
    }

    @Test
    @DisplayName("Exiling an Adventure spell still names only the creature")
    void exiledAdventureSpellRestrictsOnlyCreatureName() {
        startPlayer2MainPhase();
        MerfolkSecretkeeper exiled = new MerfolkSecretkeeper();
        harness.setHand(player2, List.of(exiled));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAdventure(player2, 0, player1.getId());
        castErasureTargeting(gd.stack.getLast().getTargetableId());
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(exiled);

        assertOnlyAdventureCanBeCast();
    }

    @Test
    @DisplayName("Exiling one half of a split card stops opponents from casting either half")
    void exiledSplitCardRestrictsBothHalves() {
        startPlayer2MainPhase();
        AssaultBattery exiled = new AssaultBattery();
        harness.setHand(player2, List.of(exiled));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castSorcery(player2, 0, 0, player1.getId());
        castErasureTargeting(exiled.getId());
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(Card::getId)
                .containsExactly(exiled.getId());

        startPlayer2MainPhase();
        harness.setHand(player2, List.of(new AssaultBattery()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castSorcery(player2, 0, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castModalSorcery(player2, 0, 1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exiling a copy of a spell leaves no exiled card and restricts nothing")
    void exiledCopyDoesNotRestrictCasting() {
        startPlayer2MainPhase();
        CounselOfTheSoratami original = new CounselOfTheSoratami();
        harness.castFromHand(player2, original, "{2}{U}");
        harness.passPriority(player2);
        harness.setHand(player1, List.of(new Twincast()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, original.getId());
        assertThat(gd.stack.getLast().isCopy()).isTrue();

        castErasureTargeting(gd.stack.getLast().getTargetableId());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(original.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();

        harness.passBothPriorities();
        startPlayer2MainPhase();
        harness.castFromHand(player2, new CounselOfTheSoratami(), "{2}{U}");
        assertThat(gd.stack).hasSize(1);
    }

    /** With a Merfolk Secretkeeper exiled, player2 can't cast another one but can cast its Adventure. */
    private void assertOnlyAdventureCanBeCast() {
        startPlayer2MainPhase();
        harness.setHand(player2, List.of(new MerfolkSecretkeeper()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.castAdventure(player2, 0, player1.getId());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.isCastWithAdventure()).isTrue());
    }

    private void startPlayer2MainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /** Player1 casts Ashiok's Erasure in response, and its enters ability exiles the spell {@code spellId}. */
    private void castErasureTargeting(UUID spellId) {
        harness.passPriority(player2);
        harness.castFromHand(player1, new AshioksErasure(), "{2}{U}{U}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, spellId);
        harness.passBothPriorities();
    }

    private GrizzlyBears castErasureOnSpell() {
        GrizzlyBears bears = castErasureWithPendingEnterTrigger();
        harness.passBothPriorities();
        return bears;
    }

    private GrizzlyBears castErasureWithPendingEnterTrigger() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        GrizzlyBears bears = new GrizzlyBears();
        harness.castFromHand(player2, bears, "{1}{G}");
        harness.passPriority(player2);
        harness.castFromHand(player1, new AshioksErasure(), "{2}{U}{U}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        return bears;
    }
}
