package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.a.AladdinsRing;
import com.github.laxika.magicalvibes.cards.a.AnointedProcession;
import com.github.laxika.magicalvibes.cards.c.CallTheCrash;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GatherSpecimens.class, GrizzlyBears.class, AladdinsRing.class, GatherTheTownsfolk.class, Clone.class,
        Zombify.class, AnointedProcession.class})
class GatherSpecimensTest extends BaseCardTest {

    private void castGatherSpecimens() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GatherSpecimens()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    private String nameOf(Permanent p) {
        return p.getCard().getName();
    }

    @Test
    @DisplayName("A creature spell cast by an opponent enters under your control instead")
    void opponentCreatureEntersUnderYourControl() {
        castGatherSpecimens();

        // Opponent (player2) casts a creature this turn.
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        // The creature enters under the Gather Specimens caster's control.
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Only creatures are redirected — an opponent's noncreature artifact is unaffected")
    void opponentNoncreatureUnaffected() {
        castGatherSpecimens();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new AladdinsRing()));
        harness.addMana(player2, ManaColor.COLORLESS, 8);
        harness.castArtifact(player2, 0);
        harness.passBothPriorities();

        // The noncreature artifact stays under its caster's control.
        harness.assertOnBattlefield(player2, "Aladdin's Ring");
        harness.assertNotOnBattlefield(player1, "Aladdin's Ring");
    }

    @Test
    @DisplayName("Without Gather Specimens, an opponent's creature stays under their control")
    void baselineOpponentKeepsCreature() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Opponent creature tokens are redirected under your control")
    void opponentTokenCreatureRedirected() {
        castGatherSpecimens();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new GatherTheTownsfolk()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castSorcery(player2, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Human".equals(nameOf(p)))
                .count()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Human".equals(nameOf(p)))
                .count()).isZero();
    }

    @Test
    @DisplayName("The creating player's token doubler applies to creature tokens Gather Specimens takes")
    void creatingPlayersDoublerApplies() {
        harness.addToBattlefield(player2, new AnointedProcession());
        castGatherSpecimens();

        castGatherTheTownsfolk(player2);

        assertThat(tokenCount(player1, "Human")).isEqualTo(4);
        assertThat(tokenCount(player2, "Human")).isZero();
    }

    @Test
    @DisplayName("The gatherer's token doubler does not apply to an opponent's creature tokens it takes")
    void gatherersDoublerDoesNotApply() {
        harness.addToBattlefield(player1, new AnointedProcession());
        castGatherSpecimens();

        castGatherTheTownsfolk(player2);

        assertThat(tokenCount(player1, "Human")).isEqualTo(2);
        assertThat(tokenCount(player2, "Human")).isZero();
    }

    private void castGatherTheTownsfolk(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player, List.of(new GatherTheTownsfolk()));
        harness.addMana(player, ManaColor.WHITE, 2);
        harness.castSorcery(player, 0, 0);
        harness.passBothPriorities();
    }

    private long tokenCount(Player player, String name) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().isToken() && name.equals(nameOf(p)))
                .count();
    }

    @Test
    @DisplayName("Your own creatures still enter under your control")
    void ownCreatureUnaffected() {
        castGatherSpecimens();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Effect expires at turn cleanup — next-turn opponent creatures stay theirs")
    void effectExpiresNextTurn() {
        castGatherSpecimens();
        advanceToNextTurn(player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Both players gathering: creature that would enter under one of them stays with that player (CR 616)")
    void bothPlayersGathering_intendedControllerKeepsCreature() {
        // Player1's Gather Specimens.
        castGatherSpecimens();

        // Player2 also casts Gather Specimens this turn.
        harness.setHand(player2, List.of(new GatherSpecimens()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.castInstant(player2, 0);
        harness.passBothPriorities();

        // Creature would enter under player2. After both replacements apply once, it stays with player2
        // (ALA Gather Specimens ruling / CR 616).
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    private void advanceToNextTurn(Player currentActivePlayer) {
        harness.forceActivePlayer(currentActivePlayer);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // END_STEP -> CLEANUP
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // CLEANUP -> next turn
    }

    @Test
    @DisplayName("Separate Gather Specimens casts by the same player each replace creature entry")
    void multipleCastsRemainSeparateReplacementEffects() {
        castGatherSpecimens();
        castGatherSpecimens();
        harness.castFromHand(player2, new GatherSpecimens(), "{3}{U}{U}{U}");
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Separate Gather Specimens casts also replace creature token entry")
    void multipleCastsRedirectTokensAfterOpposingReplacement() {
        castGatherSpecimens();
        castGatherSpecimens();
        harness.castFromHand(player2, new GatherSpecimens(), "{3}{U}{U}{U}");
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new GatherTheTownsfolk(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Human".equals(nameOf(p)))
                .count()).isEqualTo(2);
        harness.assertNotOnBattlefield(player2, "Human");
    }

    @Test
    @DisplayName("Gather Specimens controller makes Clone's as-enters copy choice")
    void enteringControllerChoosesWhetherCloneCopies() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        castGatherSpecimens();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new Clone(), "{3}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Grizzly Bears"));
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature card an opponent returns from their graveyard enters under your control instead")
    void opponentsGraveyardReturnEntersUnderYourControl() {
        castGatherSpecimens();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));
        harness.setHand(player2, List.of(new Zombify()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player2, 0, bears.getId());

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed({GatherSpecimens.class, CallTheCrash.class})
    @DisplayName("Creatures an opponent conjures onto the battlefield enter under your control, their enters abilities yours")
    void opponentsConjuredCreaturesEnterUnderYourControl() {
        castGatherSpecimens();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new CallTheCrash()));
        for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLACK, ManaColor.GREEN, ManaColor.COLORLESS)) {
            harness.addMana(player2, color, 6);
        }
        harness.castSorcery(player2, 0, List.of());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Siege Rhino")).hasSize(2);
        harness.assertNotOnBattlefield(player2, "Siege Rhino");
        harness.assertLife(player1, 26);
        harness.assertLife(player2, 14);
    }
}
