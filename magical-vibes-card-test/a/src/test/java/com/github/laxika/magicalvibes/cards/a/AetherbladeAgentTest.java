package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GitaxianMindstinger;
import com.github.laxika.magicalvibes.cards.i.InvasionOfInnistrad;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherbladeAgent.class, GitaxianMindstinger.class, Forest.class, InvasionOfInnistrad.class})
class AetherbladeAgentTest extends BaseCardTest {

    @Test
    @DisplayName("Transforms when the Phyrexian mana is paid with blue mana")
    void transformsByPayingBlueMana() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(agent.isTransformed()).isTrue();
        assertThat(agent.getCard()).isInstanceOf(GitaxianMindstinger.class);
    }

    @Test
    @DisplayName("Transforms when the Phyrexian mana is paid with 2 life")
    void canPayPhyrexianManaWithLife() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(agent.isTransformed()).isTrue();
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Can't be activated during an opponent's turn")
    void canOnlyTransformAtSorcerySpeed() {
        addAgent();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("Gitaxian Mindstinger draws a card when it deals combat damage to a player")
    void drawsWhenTransformedFaceDealsCombatDamageToPlayer() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        agent.setSummoningSick(false);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        agent.setAttacking(true);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Gitaxian Mindstinger draws a card when it deals combat damage to a battle")
    void drawsWhenTransformedFaceDealsCombatDamageToBattle() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, null, null);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfInnistrad());
        battle.setProtectorPlayerId(player2.getId());
        battle.setCounterCount(CounterType.DEFENSE, 5);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        agent.setSummoningSick(false);
        agent.setAttacking(true);
        agent.setAttackTarget(battle.getId());

        resolveCombat();
        resolveAllTriggers();

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(2);
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("The front face doesn't draw a card when it deals combat damage to a player")
    void frontFaceDoesNotDrawWhenDealingCombatDamageToPlayer() {
        Permanent agent = addCreatureReady(player1, new AetherbladeAgent());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        agent.setAttacking(true);
        agent.setAttackTarget(player2.getId());

        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can't be activated during combat on your own turn")
    void cannotTransformDuringCombat() {
        addAgent();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("Can choose to pay 2 life for the Phyrexian mana while blue mana is available")
    void canChooseLifeWhileBlueManaIsAvailable() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 1);

        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        resolveAllTriggers();
        assertThat(agent.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Can't pay 2 life for the Phyrexian mana with only 1 life")
    void cannotPayLifeWithOnlyOneLife() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.setLife(player1, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
        assertThat(agent.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Can't be activated again while its first activation is on the stack")
    void cannotActivateWithNonemptyStack() {
        addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Gitaxian Mindstinger doesn't have the front face's transform ability")
    void backFaceCannotTransformBack() {
        Permanent agent = addAgent();
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(agent.isTransformed()).isTrue();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no activated ability");

        assertThat(agent.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("Deathtouch kills a larger blocker and blocked combat damage draws no card")
    void deathtouchKillsLargerBlockerWithoutDrawing() {
        Permanent agent = addCreatureReady(player1, new AetherbladeAgent());
        Permanent blocker = addCreatureReady(player2, new GitaxianMindstinger());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        agent.setAttacking(true);
        agent.setAttackTarget(player2.getId());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(agent);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertLife(player2, 20);
    }

    private Permanent addAgent() {
        return harness.addToBattlefieldAndReturn(player1, new AetherbladeAgent());
    }

    private void prepareMainPhase(com.github.laxika.magicalvibes.model.Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
