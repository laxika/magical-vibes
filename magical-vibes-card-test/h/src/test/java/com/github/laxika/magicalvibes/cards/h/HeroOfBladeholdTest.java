package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.l.LeoninSkyhunter;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.a.AwakenedSkyclave;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HeroOfBladehold.class, LeoninSkyhunter.class, QueenAllenalOfRuadach.class, ParallelLives.class})
class HeroOfBladeholdTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking with Hero of Bladehold creates two 1/1 Soldier tokens tapped and attacking")
    void attackCreatesTokensTappedAndAttacking() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));

        // Stack should have: token creation trigger + battle cry trigger
        assertThat(gd.stack).hasSize(2);

        // Resolve battle cry first (it's on top of stack)
        harness.passBothPriorities();

        // Keep combat open to inspect the tokens while they are attacking.
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        // Two Soldier tokens should be on the battlefield
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        long soldierTokenCount = battlefield.stream()
                .filter(p -> p.getCard().isToken() && p.getCard().getName().equals("Soldier"))
                .count();
        assertThat(soldierTokenCount).isEqualTo(2);

        // Entering attacking does not count as being declared as an attacker.
        battlefield.stream()
                .filter(p -> p.getCard().isToken() && p.getCard().getName().equals("Soldier"))
                .forEach(token -> {
                    assertThat(token.isTapped()).isTrue();
                    assertThat(token.isAttacking()).isTrue();
                    assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
                    assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), token.getId())).isFalse();
                    assertThat(token.getCard().getPower()).isEqualTo(1);
                    assertThat(token.getCard().getToughness()).isEqualTo(1);
                });
    }

    @Test
    @DisplayName("With Queen Allenal and Parallel Lives, the order is asked first and every Soldier then attacks")
    void orderedTokenReplacementsStillMakeEverySoldierAttack() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.passBothPriorities();
            PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(order.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
            harness.handleListChoice(player1, order.options().stream()
                    .filter(option -> option.startsWith("Queen Allenal of Ruadach")).findFirst().orElseThrow());
        });

        List<Permanent> soldiers = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && p.getCard().getName().equals("Soldier"))
                .toList();
        assertThat(soldiers).hasSize(6).allSatisfy(token -> {
            assertThat(token.isAttacking()).isTrue();
            assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
        });
    }

    @Test
    @DisplayName("Hero of Bladehold attack trigger puts both triggers on stack")
    void attackPutsTriggersOnStack() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));

        // Both token creation trigger and battle cry trigger should be on the stack
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack).allSatisfy(entry -> {
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(entry.getCard().getName()).isEqualTo("Hero of Bladehold");
        });
    }

    @Test
    @DisplayName("Battle cry gives +1/+0 to other attacking creatures")
    void battleCryBoostsOtherAttackers() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        Permanent skyhunter = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        skyhunter.setSummoningSick(false);

        declareAttackers(List.of(0, 1));

        // The token ability resolves first, then battle cry (its controller may order them either way).
        harness.passBothPriorities();
        harness.passBothPriorities();

        // Skyhunter should get +1/+0 from battle cry
        assertThat(PermanentGrants.powerBoostOf(gd, skyhunter)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, skyhunter)).isEqualTo(0);
    }

    @Test
    @DisplayName("Battle cry does not boost Hero of Bladehold itself")
    void battleCryDoesNotBoostSelf() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));

        // Resolve battle cry trigger
        harness.passBothPriorities();

        // Hero should NOT get its own battle cry boost
        assertThat(PermanentGrants.powerBoostOf(gd, hero)).isEqualTo(0);
    }

    @Test
    @DisplayName("Soldier tokens are white creature tokens")
    void soldierTokensAreWhiteCreatures() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));

        // Resolve both triggers
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        battlefield.stream()
                .filter(p -> p.getCard().isToken() && p.getCard().getName().equals("Soldier"))
                .forEach(token -> {
                    assertThat(token.getCard().getColor()).isEqualTo(com.github.laxika.magicalvibes.model.CardColor.WHITE);
                    assertThat(token.getCard().getType()).isEqualTo(com.github.laxika.magicalvibes.model.CardType.CREATURE);
                    assertThat(token.getCard().getSubtypes()).contains(com.github.laxika.magicalvibes.model.CardSubtype.SOLDIER);
                });
    }

    @Test
    @DisplayName("Controller can choose the order of the simultaneous attack triggers")
    void controllerChoosesAttackTriggerOrder() {
        harness.setAutoOrderTriggers(player1, false);
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice)
                .as("The controller must be allowed to put battle cry below token creation")
                .isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).hasSize(2);
    }

    @Test
    @DisplayName("Putting battle cry on the stack first lets it boost the Soldier tokens")
    void battleCryFirstBoostsTokens() {
        harness.setAutoOrderTriggers(player1, false);
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));
        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.toLowerCase().contains("battle cry")).findFirst().orElseThrow());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList();
        assertThat(tokens).hasSize(2)
                .allSatisfy(token -> assertThat(PermanentGrants.powerBoostOf(gd, token)).isEqualTo(1));
    }

    @Test
    @DisplayName("Putting token creation on the stack first leaves the Soldier tokens unboosted")
    void tokenCreationFirstLeavesTokensUnboosted() {
        harness.setAutoOrderTriggers(player1, false);
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));
        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> !option.toLowerCase().contains("battle cry")).findFirst().orElseThrow());

        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList();
        assertThat(tokens).hasSize(2)
                .allSatisfy(token -> assertThat(PermanentGrants.powerBoostOf(gd, token)).isZero());
    }

    @Test
    @DisplayName("A player who lets the game order triggers is not asked")
    void autoOrderingSkipsPrompt() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Battle cry does not boost creatures that are not attacking")
    void battleCryDoesNotBoostNonattackers() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);
        Permanent ownNonattacker = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new LeoninSkyhunter());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, ownNonattacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownNonattacker)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, opposingCreature)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingCreature)).isZero();
    }

    @Test
    @DisplayName("Attack abilities still resolve after Hero of Bladehold leaves the battlefield")
    void attackTriggersResolveWithoutHero() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);
        Permanent otherAttacker = harness.addToBattlefieldAndReturn(player1, new LeoninSkyhunter());
        otherAttacker.setSummoningSick(false);

        declareAttackers(List.of(0, 1));
        gd.playerBattlefields.get(player1.getId()).remove(hero);
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);
        assertThat(PermanentGrants.powerBoostOf(gd, otherAttacker)).isEqualTo(1);

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList();
        assertThat(tokens).hasSize(2).allSatisfy(token -> {
            assertThat(token.isTapped()).isTrue();
            assertThat(token.isAttacking()).isTrue();
            assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
            assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), token.getId())).isFalse();
            // The token ability resolved first, so battle cry gave the tokens +1/+0 too (Hero of Bladehold's ruling).
            assertThat(PermanentGrants.powerBoostOf(gd, token)).isEqualTo(1);
        });
    }

    @Test
    @CardUsed({InvasionOfZendikar.class, AwakenedSkyclave.class})
    @DisplayName("Soldier tokens can attack a battle protected by the defending player")
    void tokensCanAttackDefendingPlayersBattle() {
        Permanent hero = harness.addToBattlefieldAndReturn(player1, new HeroOfBladehold());
        hero.setSummoningSick(false);
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfZendikar());
        battle.setProtectorPlayerId(player2.getId());
        battle.setCounterCount(CounterType.DEFENSE, 3);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).as("Each Soldier may attack the protected battle").isNotNull();
        assertThat(choice.validIds()).contains(battle.getId());
    }
}
