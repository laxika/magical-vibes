package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MassOfMysteries.class, AirElemental.class, GrizzlyBears.class})
class MassOfMysteriesTest extends BaseCardTest {

    @Test
    @DisplayName("Beginning of combat targets another Elemental creature you control")
    void beginningOfCombatTargetsAnotherElementalYouControl() {
        Permanent mass = addCreatureReady(player1, new MassOfMysteries());
        Permanent elemental = addCreatureReady(player1, new AirElemental());
        Permanent opponentElemental = addCreatureReady(player2, new AirElemental());
        Permanent nonElemental = addCreatureReady(player1, new GrizzlyBears());

        advanceToCombat(player1);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(elemental.getId())
                .doesNotContain(mass.getId(), opponentElemental.getId(), nonElemental.getId());
    }

    @Test
    @DisplayName("Myriad creates one tapped attacking copy for each other opponent and exiles it at end of combat")
    void myriadCreatesAndExilesCopyAtEndOfCombat() {
        UUID thirdPlayerId = harness.addOpponent("Carol").getId();
        addCreatureReady(player1, new MassOfMysteries());
        Permanent elemental = addCreatureReady(player1, new AirElemental());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, elemental.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(1), Map.of(1, player2.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        });

        List<Permanent> copies = findPermanents(player1, "Air Elemental").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(copies).hasSize(1);
        Permanent copy = copies.getFirst();
        assertThat(copy.isTapped()).isTrue();
        assertThat(copy.isAttacking()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), copy.getId())).isFalse();
        assertThat(copy.getAttackTarget()).isEqualTo(thirdPlayerId);

        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Air Elemental").stream()
                .filter(permanent -> permanent.getCard().isToken())).isEmpty();
    }

    @Test
    @DisplayName("Myriad's controller may decline to create the copy")
    void mayDeclineCopy() {
        harness.addOpponent("Carol");
        addCreatureReady(player1, new MassOfMysteries());
        Permanent elemental = addCreatureReady(player1, new AirElemental());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, elemental.getId());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(1), Map.of(1, player2.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.handleMayAbilityChosen(player1, false);
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Air Elemental")).containsExactly(elemental);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Myriad creates no copies in a two-player game")
    void noCopiesWithOnlyDefendingOpponent() {
        addCreatureReady(player1, new MassOfMysteries());
        Permanent elemental = addCreatureReady(player1, new AirElemental());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, elemental.getId());
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Air Elemental")).containsExactly(elemental);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The ability does not trigger during an opponent's combat")
    void doesNotTriggerDuringOpponentsCombat() {
        addCreatureReady(player1, new MassOfMysteries());
        addCreatureReady(player1, new AirElemental());

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> advanceToCombat(player2));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Removing Mass of Mysteries after its trigger does not prevent granting myriad")
    void triggerResolvesAfterMassLeaves() {
        harness.addOpponent("Carol");
        Permanent mass = addCreatureReady(player1, new MassOfMysteries());
        Permanent elemental = addCreatureReady(player1, new AirElemental());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, elemental.getId());
        gd.playerBattlefields.get(player1.getId()).remove(mass);
        gd.playerGraveyards.get(player1.getId()).add(mass.getCard());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, player2.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Air Elemental").stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(1);
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({MassOfMysteries.class, FirdochCore.class})
    @DisplayName("Can target a noncreature Elemental")
    void targetsNoncreatureElemental() {
        harness.addToBattlefield(player1, new MassOfMysteries());
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(core.getId());
        harness.handlePermanentChosen(player1, core.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
    }
}
