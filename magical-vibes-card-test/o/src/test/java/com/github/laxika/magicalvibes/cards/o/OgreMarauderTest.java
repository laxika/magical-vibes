package com.github.laxika.magicalvibes.cards.o;

import java.util.Map;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.SigardaHostOfHerons;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OgreMarauder.class, SigardaHostOfHerons.class, TurnToFrog.class})
class OgreMarauderTest extends BaseCardTest {

    @Test
    @DisplayName("Defending player sacrifices a creature — the Ogre stays blockable")
    void sacrificeKeepsTheOgreBlockable() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());
        addCreatureReady(player2, new OgreMarauder());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        harness.handleMayAbilityChosen(player2, true);
        answerForcedPick(player2);

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gqs.hasCantBeBlocked(gd, ogre)).isFalse();
    }

    @Test
    @DisplayName("Defending player declines — the Ogre can't be blocked and its damage gets through")
    void declineMakesTheOgreUnblockable() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());
        Permanent blocker = addCreatureReady(player2, new OgreMarauder());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gqs.hasCantBeBlocked(gd, ogre)).isTrue();

        prepareDeclareBlockers();
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(BlockHistory.blocked(gd.turnHistory(), blocker.getId())).isFalse();

        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("With no creatures to sacrifice the Ogre simply becomes unblockable")
    void noCreaturesMeansNoPromptAndUnblockable() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gqs.hasCantBeBlocked(gd, ogre)).isTrue();
    }

    @Test
    @DisplayName("Defending player chooses which creature to sacrifice")
    void defendingPlayerChoosesCreatureToSacrifice() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());
        Permanent first = addCreatureReady(player2, new OgreMarauder());
        Permanent second = addCreatureReady(player2, new OgreMarauder());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validIds()).containsExactly(first.getId(), second.getId());

        harness.handlePermanentChosen(player2, second.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(first);
        assertThat(gqs.hasCantBeBlocked(gd, ogre)).isFalse();
    }

    @Test
    @DisplayName("Sigarda prevents an opponent's trigger from forcing a sacrifice")
    void sacrificeProtectionPreventsOpponentSacrifice() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());
        Permanent sigarda = addCreatureReady(player2, new SigardaHostOfHerons());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(sigarda);
        assertThat(gqs.hasCantBeBlocked(gd, ogre)).isTrue();
    }

    @Test
    @DisplayName("Removing abilities after the attack trigger resolves makes the Ogre blockable")
    void losingAbilitiesRemovesGrantedUnblockableAbility() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());
        Permanent blocker = addCreatureReady(player2, new OgreMarauder());
        harness.setHand(player2, List.of(new TurnToFrog()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, false);
            harness.castInstant(player2, 0, ogre.getId());
            harness.passBothPriorities();
        });

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(BlockHistory.blocked(gd.turnHistory(), blocker.getId())).isTrue();
    }

    @Test
    @DisplayName("The granted unblockable ability expires at end of turn")
    void unblockableExpiresAtCleanup() {
        Permanent ogre = addCreatureReady(player1, new OgreMarauder());
        addCreatureReady(player2, new OgreMarauder());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player2, false);
        });

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, ogre)).isFalse();
    }

    @Test
    @CardUsed(JaceBeleren.class)
    @DisplayName("Attacking a planeswalker asks its controller, the defending player")
    void attackOnAPlaneswalkerAsksItsController() {
        addCreatureReady(player1, new OgreMarauder());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        addCreatureReady(player2, new OgreMarauder());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, jace.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
    }
}
