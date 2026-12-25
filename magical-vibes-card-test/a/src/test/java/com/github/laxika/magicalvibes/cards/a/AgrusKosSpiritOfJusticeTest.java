package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgrusKosSpiritOfJustice.class, GrizzlyBears.class, Plains.class})
class AgrusKosSpiritOfJusticeTest extends BaseCardTest {

    @Test
    @DisplayName("Entering suspects a target creature that isn't suspected and leaves it on the battlefield")
    void entersAndSuspectsAnUnsuspectedTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castAgrus(target.getId());

        assertThat(target.isSuspected()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target.getCard());
    }

    @Test
    @DisplayName("Entering exiles a target creature that is already suspected")
    void entersAndExilesAnAlreadySuspectedTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setSuspected(true);

        castAgrus(target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    @DisplayName("Attacking suspects a target creature that isn't suspected")
    void attackingSuspectsAnUnsuspectedTarget() {
        addCreatureReady(player1, new AgrusKosSpiritOfJustice());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.isSuspected()).isTrue();
    }

    @Test
    @DisplayName("Attacking exiles a target creature that is already suspected")
    void attackingExilesAnAlreadySuspectedCreature() {
        addCreatureReady(player1, new AgrusKosSpiritOfJustice());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AgrusKosSpiritOfJustice());
        target.setSuspected(true);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("A target that becomes suspected before the attack trigger resolves is exiled")
    void attackTriggerChecksSuspectedStatusAtResolution() {
        addCreatureReady(player1, new AgrusKosSpiritOfJustice());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AgrusKosSpiritOfJustice());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        target.setSuspected(true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("A target that stops being suspected before the attack trigger resolves is suspected again")
    void attackTriggerSuspectsCreatureWhoseSuspectedStatusWasRemoved() {
        addCreatureReady(player1, new AgrusKosSpiritOfJustice());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AgrusKosSpiritOfJustice());
        target.setSuspected(true);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        target.setSuspected(false);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.isSuspected()).isTrue();
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target.getCard());
    }

    @Test
    @DisplayName("Can target and suspect itself when it attacks")
    void canSuspectItselfWhenAttacking() {
        Permanent agrus = addCreatureReady(player1, new AgrusKosSpiritOfJustice());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(agrus.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(agrus);
        assertThat(agrus.isSuspected()).isTrue();
        assertThat(agrus.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Exiles itself when it attacks while suspected and targets itself")
    void exilesItselfWhenAttackingWhileSuspected() {
        Permanent agrus = addCreatureReady(player1, new AgrusKosSpiritOfJustice());
        agrus.setSuspected(true);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(agrus.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(agrus);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(agrus.getCard());
    }

    @Test
    @DisplayName("Can target and suspect itself when it enters without being cast")
    void canSuspectItselfWhenEnteringWithoutBeingCast() {
        Permanent agrus = harness.enterBattlefieldAndReturn(player1, new AgrusKosSpiritOfJustice());

        harness.handleMultiplePermanentsChosen(player1, List.of(agrus.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(agrus);
        assertThat(agrus.isSuspected()).isTrue();
    }

    @Test
    @DisplayName("Choosing no target as it enters neither suspects nor exiles a creature")
    void canDeclineTheOptionalTarget() {
        Permanent unsuspected = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent suspected = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        suspected.setSuspected(true);
        Permanent agrus = harness.enterBattlefieldAndReturn(player1, new AgrusKosSpiritOfJustice());

        // Answering with the controller declines an optional target.
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(agrus);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(unsuspected, suspected);
        assertThat(agrus.isSuspected()).isFalse();
        assertThat(unsuspected.isSuspected()).isFalse();
    }

    @Test
    @DisplayName("Choosing no target as it attacks neither suspects nor exiles a creature")
    void canDeclineTheOptionalTargetWhenAttacking() {
        Permanent agrus = addCreatureReady(player1, new AgrusKosSpiritOfJustice());
        Permanent suspected = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        suspected.setSuspected(true);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(agrus);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(suspected);
        assertThat(agrus.isSuspected()).isFalse();
    }

    @Test
    @DisplayName("Can't target a land")
    void cannotTargetAland() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.setHand(player1, List.of(new AgrusKosSpiritOfJustice()));
        addMana();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, plains.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }

    private void castAgrus(java.util.UUID targetId) {
        harness.setHand(player1, List.of(new AgrusKosSpiritOfJustice()));
        addMana();
        harness.castCreature(player1, 0, 0, targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
