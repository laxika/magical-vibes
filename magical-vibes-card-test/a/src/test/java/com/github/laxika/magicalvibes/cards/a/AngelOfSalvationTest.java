package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BladeOfTheSixthPride;
import com.github.laxika.magicalvibes.cards.b.BlossomingCalm;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.SproutSwarm;
import com.github.laxika.magicalvibes.cards.v.VeilstoneAmulet;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelOfSalvation.class, BladeOfTheSixthPride.class, ArcBlade.class,
        SproutSwarm.class, VeilstoneAmulet.class, BlossomingCalm.class, JaceBeleren.class})
class AngelOfSalvationTest extends BaseCardTest {

    @Test
    @DisplayName("Divides the prevention between a player and a creature")
    void etbPreventionIsDividedBetweenPlayerAndCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BladeOfTheSixthPride());
        harness.declareDivision(Map.of(player2.getId(), 2, creature.getId(), 3));

        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade(), new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 10);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.castAndResolveSorcery(player1, 0, creature.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        assertThat(creature.getMarkedDamage()).isEqualTo(0);
    }

    @Test
    @DisplayName("Damage to a creature that wasn't targeted is not prevented")
    void etbPreventionDoesNotProtectUnassignedTargets() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BladeOfTheSixthPride());
        harness.declareDivision(Map.of(player2.getId(), 5));

        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castAndResolveSorcery(player1, 0, creature.getId());

        harness.assertInGraveyard(player2, "Blade of the Sixth Pride");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Asks for targets as the enters ability is put on the stack")
    void etbAsksForTargetsAndDivisionWhenNoneWasSupplied() {
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Its controller may choose no targets, and no damage is prevented")
    void etbMayChooseZeroTargets() {
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.setHand(player1, List.of(new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Targets and amounts chosen through the prompts each get their announced prevention")
    void etbPreventionGoesToTheChosenTargetsInTheAnnouncedDivision() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BladeOfTheSixthPride());

        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId(), creature.getId()));
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "3");
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade(), new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 10);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.castAndResolveSorcery(player1, 0, creature.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        assertThat(creature.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A single target gets all 5 of the prevention")
    void singleChosenTargetGetsAllTheAnnouncedPrevention() {
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade(), new ArcBlade(), new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 15);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("The prevention is used up across successive damage events")
    void preventionIsConsumedAcrossSuccessiveDamageEvents() {
        harness.declareDivision(Map.of(player2.getId(), 5));
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade(), new ArcBlade(), new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 15);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.assertLife(player2, 20);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.assertLife(player2, 20);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Two enters abilities on the stack together keep their own divisions")
    void overlappingAngelTriggersKeepTheirOwnDivisions() {
        harness.declareDivision(Map.of(player1.getId(), 5));
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();

        harness.declareDivision(Map.of(player2.getId(), 5));
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade(), new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 10);
        harness.castAndResolveSorcery(player1, 0, player1.getId());
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A creature that becomes an illegal target in response gets no prevention")
    void targetThatBecomesIllegalGetsNoPrevention() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BladeOfTheSixthPride());
        harness.addToBattlefield(player2, new VeilstoneAmulet());
        harness.declareDivision(Map.of(creature.getId(), 3, player2.getId(), 2));
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();

        harness.castFromHand(player2, new SproutSwarm(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        addCreatureReady(player1, new BladeOfTheSixthPride());
        declareAttackersAndPrepareBlockers(List.of(1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat();

        harness.assertInGraveyard(player2, "Blade of the Sixth Pride");
    }

    @Test
    @CardUsed({AngelOfSalvation.class, BladeOfTheSixthPride.class, BlossomingCalm.class})
    @DisplayName("A targeted opponent who gains hexproof in response gets no prevention while the other target still does")
    void playerThatGainsHexproofInResponseGetsNoPrevention() {
        harness.declareDivision(Map.of(player2.getId(), 4, player1.getId(), 1));
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();

        harness.castFromHand(player2, new BlossomingCalm(), "{W}");
        harness.passBothPriorities();
        harness.assertLife(player2, 22);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();

        addCreatureReady(player1, new BladeOfTheSixthPride());
        declareAttackers(List.of(1));
        resolveCombat();

        harness.assertLife(player2, 19);
    }

    @Test
    @CardUsed({AngelOfSalvation.class, ArcBlade.class, JaceBeleren.class})
    @DisplayName("A planeswalker can be one of the targets and keeps its loyalty when the damage is prevented")
    void preventionCanBeAssignedToPlaneswalker() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        harness.declareDivision(Map.of(jace.getId(), 3, player2.getId(), 2));
        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcBlade(), new ArcBlade()));
        harness.addMana(player1, ManaColor.RED, 10);
        harness.castAndResolveSorcery(player1, 0, jace.getId());
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);

        harness.castAndResolveSorcery(player1, 0, jace.getId());
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Can be cast during an opponent's turn")
    void canCastDuringOpponentsTurnWithFlash() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new AngelOfSalvation(), "{6}{W}{W}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(AngelOfSalvation.class);
    }

    @Test
    @DisplayName("Tapping a white creature for convoke pays for one white mana")
    void castsWithConvoke() {
        Permanent convoker = harness.addToBattlefieldAndReturn(player1, new BladeOfTheSixthPride());
        convoker.setSummoningSick(false);

        harness.setHand(player1, List.of(new AngelOfSalvation()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.addMana(player1, ManaColor.WHITE, 1);
        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(convoker.getId()))
                .build());

        assertThat(convoker.isTapped()).isTrue();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Angel of Salvation");
    }

    @Test
    @DisplayName("A summoning sick creature can be tapped for convoke")
    void summoningSickCreatureCanConvoke() {
        Permanent convoker = harness.addToBattlefieldAndReturn(player1, new BladeOfTheSixthPride());
        convoker.setSummoningSick(true);
        harness.setHand(player1, List.of(new AngelOfSalvation()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.addMana(player1, ManaColor.WHITE, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(convoker.getId()))
                .build());
        harness.passBothPriorities();

        assertThat(convoker.isTapped()).isTrue();
        harness.assertOnBattlefield(player1, "Angel of Salvation");
    }

    @Test
    @DisplayName("Deals its combat damage to the defending player past a creature without flying")
    void flyingAllowsAttackingOverGroundCreature() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AngelOfSalvation());
        harness.addToBattlefield(player2, new BladeOfTheSixthPride());

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }
}
