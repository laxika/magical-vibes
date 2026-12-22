package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelMyr;
import com.github.laxika.magicalvibes.cards.d.DrudgeSkeletons;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({Avenge.class, DarksteelMyr.class, DrudgeSkeletons.class, FountainOfYouth.class, GrizzlyBears.class,
        JaceBeleren.class, RaiseTheAlarm.class, RestInPeace.class})
class AvengeTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys all creatures and gains one life for each creature destroyed")
    void destroysAllCreaturesAndGainsLife() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Fountain of Youth");
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Costs two less after a player attacked the caster during that player's last turn")
    void costsLessAfterBeingAttackedLastTurn() {
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(player2, List.of(0));
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);

        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Cannot use the reduced cost when no player attacked the caster last turn")
    void requiresFullCostWithoutRecentAttack() {
        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Regenerated creatures survive and do not contribute to life gained")
    void doesNotGainLifeForRegeneratedCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new DrudgeSkeletons());
        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Drudge Skeletons");
        assertThat(findPermanent(player2, "Drudge Skeletons").isTapped()).isTrue();
        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An empty battlefield grants no life")
    void gainsNoLifeWithoutCreatures() {
        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The discount expires when the attacker completes another turn without attacking")
    void discountExpiresAfterTurnWithoutAttack() {
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(player2, List.of(0));
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({Avenge.class, GrizzlyBears.class, JaceBeleren.class})
    @DisplayName("An attack on the caster's planeswalker doesn't earn the discount")
    void planeswalkerAttackDoesNotReduceCost() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        addCreatureReady(player2, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player2, List.of(0), Map.of(0, jace.getId()));
        harness.forceStep(TurnStep.CLEANUP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Avenge()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({Avenge.class, DarksteelMyr.class, GrizzlyBears.class})
    @DisplayName("An indestructible creature survives and does not contribute to life gained")
    void doesNotGainLifeForIndestructibleCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new DarksteelMyr());

        harness.castFromHand(player1, new Avenge(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Darksteel Myr");
        harness.assertLife(player1, 21);
    }

    @Test
    @CardUsed({Avenge.class, RaiseTheAlarm.class})
    @DisplayName("Destroyed creature tokens each contribute to life gained")
    void gainsLifeForDestroyedTokens() {
        harness.castFromHand(player1, new RaiseTheAlarm(), "{1}{W}");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Soldier");

        harness.castFromHand(player1, new Avenge(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Soldier");
        harness.assertLife(player1, 22);
    }

    @Test
    @CardUsed({Avenge.class, GrizzlyBears.class, RestInPeace.class})
    @DisplayName("A destroyed creature that is exiled instead of dying still contributes to life gained")
    void gainsLifeForDestroyedCreatureExiledInstead() {
        harness.addToBattlefield(player2, new RestInPeace());
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.castFromHand(player1, new Avenge(), "{4}{W}{W}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        harness.assertLife(player1, 21);
    }
}
