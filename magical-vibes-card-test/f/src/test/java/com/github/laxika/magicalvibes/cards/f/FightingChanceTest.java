package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ChanceEncounter;
import com.github.laxika.magicalvibes.cards.c.CinderCrawler;
import com.github.laxika.magicalvibes.cards.e.EdgarKingOfFigaro;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.h.HighGround;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FightingChance.class, FurnaceBrood.class, CinderCrawler.class, HighGround.class, EdgarKingOfFigaro.class,
        ChanceEncounter.class})
class FightingChanceTest extends BaseCardTest {

    @Test
    @DisplayName("Flips independently for each blocking creature and prevents winning blockers' damage")
    void flipsForEachBlockingCreature() {
        Permanent firstAttacker = addCreatureReady(player1, new FurnaceBrood());
        firstAttacker.setAttacking(true);
        Permanent secondAttacker = addCreatureReady(player1, new FurnaceBrood());
        secondAttacker.setAttacking(true);
        addCreatureReady(player2, new CinderCrawler());
        addCreatureReady(player2, new CinderCrawler());
        prepareSpell();

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)));
        harness.castAndResolveInstant(player1, 0);

        List<String> flips = fightingChanceFlipLogs();
        long losses = flips.stream().filter(log -> log.contains(" loses the coin flip")).count();
        assertThat(flips).hasSize(2);

        resolveCombat();

        assertThat(firstAttacker.getMarkedDamage() + secondAttacker.getMarkedDamage())
                .isEqualTo(losses);
    }

    @Test
    @DisplayName("Flips once when one blocking creature blocks multiple attackers")
    void flipsOncePerBlockingCreature() {
        harness.addToBattlefield(player2, new HighGround());
        Permanent firstAttacker = addCreatureReady(player1, new FurnaceBrood());
        firstAttacker.setAttacking(true);
        Permanent secondAttacker = addCreatureReady(player1, new FurnaceBrood());
        secondAttacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new CinderCrawler());
        prepareSpell();

        prepareDeclareBlockers();
        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(blockerIndex, 0),
                new BlockerAssignment(blockerIndex, 1)));
        harness.castAndResolveInstant(player1, 0);

        assertThat(fightingChanceFlipLogs()).hasSize(1);
    }

    @Test
    @DisplayName("A combat with no blockers produces no coin flips")
    void noBlockersNoFlips() {
        addCreatureReady(player1, new FurnaceBrood()).setAttacking(true);
        prepareSpell();

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.castAndResolveInstant(player1, 0);

        assertThat(gameLogContains("coin flip for Fighting Chance")).isFalse();
    }

    @Test
    @DisplayName("The defender can cast it, and only blockers' outgoing combat damage is prevented")
    void defenderCastingDoesNotPreventIncomingDamageOrFlipForIdleCreatures() {
        Permanent attacker = addCreatureReady(player1, new CinderCrawler());
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new CinderCrawler());
        addCreatureReady(player2, new CinderCrawler());
        harness.setHand(player2, List.of(new FightingChance()));
        harness.addMana(player2, ManaColor.RED, 1);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.castAndResolveInstant(player2, 0);

        List<String> flips = fightingChanceFlipLogs();
        assertThat(flips).hasSize(1);
        boolean won = flips.getFirst().contains(" wins the coin flip");

        resolveCombat();

        assertThat(attacker.getMarkedDamage()).isEqualTo(won ? 0 : 1);
        assertThat(blocker.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Its coins are one set of flips, so Edgar, King of Figaro wins every one and every blocker is stopped")
    void edgarWinsEveryFlipOfTheSet() {
        harness.addToBattlefield(player1, new EdgarKingOfFigaro());
        Permanent encounter = harness.addToBattlefieldAndReturn(player1, new ChanceEncounter());
        Permanent firstAttacker = addCreatureReady(player1, new FurnaceBrood());
        firstAttacker.setAttacking(true);
        Permanent secondAttacker = addCreatureReady(player1, new FurnaceBrood());
        secondAttacker.setAttacking(true);
        Permanent firstBlocker = addCreatureReady(player2, new CinderCrawler());
        Permanent secondBlocker = addCreatureReady(player2, new CinderCrawler());
        prepareSpell();

        prepareDeclareBlockers();
        List<Permanent> defenders = gd.playerBattlefields.get(player2.getId());
        List<Permanent> attackers = gd.playerBattlefields.get(player1.getId());
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(defenders.indexOf(firstBlocker), attackers.indexOf(firstAttacker)),
                new BlockerAssignment(defenders.indexOf(secondBlocker), attackers.indexOf(secondAttacker))));
        harness.castAndResolveInstant(player1, 0);
        resolveAllTriggers();

        assertThat(fightingChanceFlipLogs()).hasSize(2).allMatch(log -> log.contains(" wins the coin flip"));
        assertThat(encounter.getCounterCount(CounterType.LUCK)).isEqualTo(2);

        resolveCombat();

        assertThat(firstAttacker.getMarkedDamage()).isZero();
        assertThat(secondAttacker.getMarkedDamage()).isZero();
    }

    private List<String> fightingChanceFlipLogs() {
        return gd.gameLog.stream()
                .map(GameLogEntry::plainText)
                .filter(log -> log.contains("coin flip for Fighting Chance"))
                .toList();
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new FightingChance()));
        harness.addMana(player1, ManaColor.RED, 1);
    }
}
