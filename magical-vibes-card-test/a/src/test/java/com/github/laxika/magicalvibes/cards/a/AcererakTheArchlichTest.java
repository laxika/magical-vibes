package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.cards.d.DireWolfProwler;
import com.github.laxika.magicalvibes.cards.p.PowerWordKill;
import com.github.laxika.magicalvibes.cards.s.Stifle;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Dungeon;
import com.github.laxika.magicalvibes.model.DungeonProgress;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcererakTheArchlich.class, DireWolfProwler.class, PowerWordKill.class, Stifle.class})
class AcererakTheArchlichTest extends BaseCardTest {

    @Test
    @DisplayName("Returns to its owner's hand and ventures when its controller has not completed a dungeon")
    void returnsAndVenturesBeforeDungeonCompletion() {
        castAcererak(player1);

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card instanceof AcererakTheArchlich);
        assertThat(KeywordActionHistory.ventured(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Does not trigger when its controller has completed Tomb of Annihilation")
    void doesNotTriggerAfterDungeonCompletion() {
        gd.recordCompletedDungeon(player1.getId(), Dungeon.TOMB_OF_ANNIHILATION);
        castAcererak(player1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof AcererakTheArchlich);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player1.getId());
    }

    @Test
    @DisplayName("Creates a Zombie when the opponent declines to sacrifice a creature")
    void opponentDeclinesSacrifice() {
        addAttackingAcererak();
        addCreatureReady(player2, new DireWolfProwler());

        resolveAttackTrigger();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(countPermanents(player1, "Zombie")).isEqualTo(1);
        assertThat(countPermanents(player2, "Dire Wolf Prowler")).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrificing the opponent's only creature prevents the Zombie")
    void opponentSacrificesOnlyCreature() {
        addAttackingAcererak();
        addCreatureReady(player2, new DireWolfProwler());

        resolveAttackTrigger();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(countPermanents(player1, "Zombie")).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Lets the opponent choose which creature to sacrifice")
    void opponentChoosesCreatureToSacrifice() {
        addAttackingAcererak();
        addCreatureReady(player2, new DireWolfProwler());
        Permanent otherCreature = addCreatureReady(player2, new DireWolfProwler());

        resolveAttackTrigger();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, otherCreature.getId());

        assertThat(countPermanents(player1, "Zombie")).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Completing Lost Mine does not prevent Acererak from returning and venturing")
    void completingAnotherDungeonDoesNotSatisfyTombCondition() {
        gd.recordCompletedDungeon(player1.getId(), Dungeon.LOST_MINE_OF_PHANDELVER);
        castAcererak(player1);

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card instanceof AcererakTheArchlich);
        assertThat(KeywordActionHistory.ventured(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Venture asks the controller to choose a dungeon instead of forcing Lost Mine")
    void controllerChoosesDungeonWhenNotInOne() {
        castAcererak(player1);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card instanceof AcererakTheArchlich);
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player1.getId());
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Venture asks for a room choice at the Lost Mine entrance")
    void controllerChoosesNextRoomAtBranch() {
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 0));
        castAcererak(player1);

        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 0));
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @DisplayName("Creates a Zombie automatically when the opponent controls no creatures")
    void createsZombieWhenOpponentHasNoCreature() {
        addAttackingAcererak();

        resolveAttackTrigger();

        assertThat(countPermanents(player1, "Zombie")).isEqualTo(1);
        assertThat(countPermanents(player2, "Zombie")).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Completing Tomb before the enter trigger resolves prevents both return and venture")
    void rechecksTombCompletionOnResolution() {
        castAcererak(player1);
        harness.passBothPriorities();
        gd.recordCompletedDungeon(player1.getId(), Dungeon.TOMB_OF_ANNIHILATION);

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof AcererakTheArchlich);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(KeywordActionHistory.ventured(gd.turnHistory(), player1.getId())).isFalse();
    }

    private void castAcererak(Player player) {
        harness.castFromHand(player, new AcererakTheArchlich(), "{2}{B}");
    }

    @Test
    @DisplayName("Still ventures when Acererak left the battlefield before the enter trigger resolves (ruling)")
    void venturesWhenAcererakIsGone() {
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 1));
        castAcererak(player1);
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new PowerWordKill()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Acererak the Archlich"));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Acererak the Archlich");

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Acererak the Archlich");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 2));
    }

    @Test
    @DisplayName("Venturing into Throne of the Dead Three puts a revealed creature onto the battlefield with three +1/+1 counters and hexproof")
    void throneOfTheDeadThreePutsCreatureOntoBattlefield() {
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.UNDERCITY, 7));
        DireWolfProwler prowler = new DireWolfProwler();
        harness.setLibrary(player1, List.of(prowler));
        castAcererak(player1);

        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(prowler.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.getCard()).isInstanceOf(DireWolfProwler.class);
            assertThat(permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
            assertThat(gqs.hasKeyword(gd, permanent, Keyword.HEXPROOF)).isTrue();
        });
    }

    @Test
    @DisplayName("Throne of the Dead Three puts nothing onto the battlefield when no creature card is among the top ten, and completes the dungeon")
    void throneOfTheDeadThreeWithoutCreature() {
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.UNDERCITY, 7));
        harness.setLibrary(player1, List.of(new Stifle(), new PowerWordKill()));
        castAcererak(player1);

        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.completedDungeonsByPlayer.get(player1.getId())).contains(Dungeon.UNDERCITY);
    }

    @Test
    @DisplayName("Throne of the Dead Three puts only one of several creature cards onto the battlefield, with hexproof until its controller's next turn")
    void throneOfTheDeadThreeHexproofEndsAtNextTurn() {
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.UNDERCITY, 7));
        DireWolfProwler prowler = new DireWolfProwler();
        harness.setLibrary(player1, List.of(prowler, new DireWolfProwler(), new Stifle(), new Stifle()));
        harness.setLibrary(player2, List.of(new Stifle(), new Stifle()));
        castAcererak(player1);

        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(prowler.getId()));

        Permanent put = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(gqs.hasKeyword(gd, put, Keyword.HEXPROOF)).isTrue();
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);
        assertThat(gqs.hasKeyword(gd, put, Keyword.HEXPROOF)).isFalse();
        assertThat(put.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Countering the bottom room's ability still completes the dungeon")
    void counteringBottomRoomAbilityStillCompletesDungeon() {
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 3));
        castAcererak(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playersWhoCompletedDungeon).doesNotContain(player1.getId());
        harness.setHand(player2, List.of(new Stifle()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castInstant(player2, 0, gd.stack.getLast().getTargetableId());
        harness.passBothPriorities();

        assertThat(gd.completedDungeonsByPlayer.get(player1.getId())).contains(Dungeon.TOMB_OF_ANNIHILATION);
        assertThat(countPermanents(player1, "The Atropal")).isZero();
    }

    private void addAttackingAcererak() {
        addCreatureReady(player1, new AcererakTheArchlich());
    }

    @Test
    @DisplayName("Fungi Cavern gives the target creature -4/-0 until the venturing player's next turn")
    void fungiCavernWeakensCreatureUntilVenturingPlayersNextTurn() {
        Permanent target = addCreatureReady(player2, new DireWolfProwler());
        int originalPower = gqs.getEffectivePower(gd, target);
        gd.playerDungeonProgress.put(player1.getId(), new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 2));
        castAcererak(player1);
        resolveAllTriggers();
        harness.handleListChoice(player1, "Fungi Cavern");
        harness.handlePermanentChosen(player1, target.getId());
        harness.inMutationScope(() -> harness.getStackResolutionService().resolveTopOfStack(gd));

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(originalPower - 4);
        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(originalPower - 4);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(originalPower);
    }

    @Test
    @DisplayName("Every opponent chooses first; the sacrifices and the Zombies come together after the last answer (ruling)")
    void sacrificesAndTokensComeTogetherAfterEveryOpponentChose() {
        Player player3 = harness.addOpponent("Charlie");
        addAttackingAcererak();
        addCreatureReady(player2, new DireWolfProwler());
        addCreatureReady(player3, new DireWolfProwler());

        resolveAttackTrigger();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(countPermanents(player2, "Dire Wolf Prowler")).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMayAbilityChosen(player3, false);

        assertThat(countPermanents(player2, "Dire Wolf Prowler")).isZero();
        assertThat(countPermanents(player3, "Dire Wolf Prowler")).isEqualTo(1);
        assertThat(countPermanents(player1, "Zombie")).isEqualTo(1);
    }

    private void resolveAttackTrigger() {
        declareAttackers(List.of(0));
        resolveAllTriggers();
    }
}
