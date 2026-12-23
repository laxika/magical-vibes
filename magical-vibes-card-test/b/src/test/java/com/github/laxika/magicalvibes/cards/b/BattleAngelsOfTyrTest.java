package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BattleAngelsOfTyr.class, Forest.class})
class BattleAngelsOfTyrTest extends BaseCardTest {

    @Test
    @DisplayName("Draws, creates a Treasure and gains 3 life when the damaged player leads in hand, lands and life")
    void combatDamageAppliesEachRiderWhenDamagedPlayerLeads() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addToBattlefield(player2, new Forest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 30);

        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(26);
    }

    @Test
    @DisplayName("Gives no reward when the damaged player leads in nothing")
    void combatDamageSkipsRidersWhenDamagedPlayerDoesNotLead() {
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Each condition is checked on its own: Treasure and life without the draw")
    void landAndLifeRewardsDoNotRequireTheHandReward() {
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player2, new Forest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 30);
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    @DisplayName("Conditions are checked as the ability resolves, not when the damage was dealt")
    void rewardsCompareStateAtResolutionRatherThanWhenDamageWasDealt() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);
        harness.resolveCombatDamage();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Forest()));
        harness.addToBattlefield(player2, new Forest());
        harness.setLife(player2, 30);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    @DisplayName("A damaged player tied with you in hand, lands and life gives no reward")
    void tieWithControllerPreventsEachReward() {
        harness.setHand(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 24);
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A third player tied with the damaged player prevents each reward")
    void tiedThirdPlayerPreventsEachReward() {
        Player thirdPlayer = harness.addOpponent("Charlie");
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        harness.setHand(thirdPlayer, List.of(new Forest()));
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(thirdPlayer, new Forest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 30);
        harness.setLife(thirdPlayer, 26);
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);
        angels.setAttackTarget(player2.getId());

        harness.resolveCombatDamage();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(26);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Myriad creates an attacking copy for the other opponent and exiles it at end of combat")
    void myriadCreatesAttackingCopyAndExilesItAtEndOfCombat() {
        Player thirdPlayer = harness.addOpponent("Charlie");
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });

        Permanent copy = findPermanents(player1, "Battle Angels of Tyr").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst().orElseThrow();
        assertThat(copy.isTapped()).isTrue();
        assertThat(copy.isAttacking()).isTrue();
        assertThat(copy.getAttackTarget()).isEqualTo(thirdPlayer.getId());

        harness.passUntil(TurnStep.END_OF_COMBAT);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(copy).contains(angels);
    }

    @Test
    @DisplayName("Draws only a card when the damaged player leads only in cards in hand")
    void handRewardDoesNotRequireTheOtherRewards() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());
        angels.setAttacking(true);

        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Myriad creates no copy when the defending player is the only opponent")
    void myriadCreatesNoCopyWithOneOpponent() {
        Permanent angels = addCreatureReady(player1, new BattleAngelsOfTyr());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(findPermanents(player1, "Battle Angels of Tyr")).containsExactly(angels);
    }

    @Test
    @DisplayName("A myriad copy's rewards look at the player that copy damaged")
    void myriadCopyChecksItsOwnDamagedPlayer() {
        Player thirdPlayer = harness.addOpponent("Charlie");
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setHand(thirdPlayer, List.of(new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.addToBattlefield(thirdPlayer, new Forest());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setLife(thirdPlayer, 30);
        addCreatureReady(player1, new BattleAngelsOfTyr());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        });
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> {
            resolveCombat();
            resolveAllTriggers();
        });

        harness.assertLife(player2, 16);
        harness.assertLife(thirdPlayer, 26);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        harness.assertLife(player1, 23);
    }
}
