package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GazeOfGranite;
import com.github.laxika.magicalvibes.cards.m.MazeBehemoth;
import com.github.laxika.magicalvibes.cards.m.MazeGlider;
import com.github.laxika.magicalvibes.cards.m.MendingTouch;
import com.github.laxika.magicalvibes.cards.v.VorelOfTheHullClade;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AscendedLawmage.class, GazeOfGranite.class, MazeBehemoth.class, MazeGlider.class, MendingTouch.class,
        VorelOfTheHullClade.class})
class AscendedLawmageTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent can't target it with a spell")
    void opponentCannotTargetLawmage() {
        Permanent lawmage = addCreatureReady(player1, new AscendedLawmage());
        harness.setHand(player2, List.of(new MendingTouch()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, lawmage.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
    }

    @Test
    @DisplayName("Its controller can target it with a spell")
    void controllerCanTargetLawmage() {
        Permanent lawmage = addCreatureReady(player1, new AscendedLawmage());
        harness.setHand(player1, List.of(new MendingTouch()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, lawmage.getId());

        assertThat(gd.regenerationShieldCount(lawmage.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent can't target it with an activated ability")
    void opponentCannotTargetLawmageWithAbility() {
        Permanent vorel = addCreatureReady(player1, new VorelOfTheHullClade());
        Permanent lawmage = addCreatureReady(player2, new AscendedLawmage());
        lawmage.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, lawmage.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");

        assertThat(vorel.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(lawmage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Its controller can target it with an activated ability")
    void controllerCanTargetLawmageWithAbility() {
        addCreatureReady(player1, new VorelOfTheHullClade());
        Permanent lawmage = addCreatureReady(player1, new AscendedLawmage());
        lawmage.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, lawmage.getId());
        harness.passBothPriorities();

        assertThat(lawmage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Hexproof doesn't stop an opponent's spell that has no targets")
    void untargetedOpponentSpellDestroysLawmage() {
        addCreatureReady(player2, new AscendedLawmage());
        harness.setHand(player1, List.of(new GazeOfGranite()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveSorcery(player1, 0, 4);

        harness.assertNotOnBattlefield(player2, "Ascended Lawmage");
        harness.assertInGraveyard(player2, "Ascended Lawmage");
    }

    @Test
    @DisplayName("A creature without flying or reach can't block it")
    void groundCreatureCannotBlockLawmage() {
        addCreatureReady(player1, new AscendedLawmage());
        addCreatureReady(player2, new MazeBehemoth());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("flying");
    }

    @Test
    @DisplayName("A creature with flying can block it despite hexproof")
    void flyingCreatureCanBlockLawmageDespiteHexproof() {
        addCreatureReady(player1, new AscendedLawmage());
        Permanent blocker = addCreatureReady(player2, new MazeGlider());
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }
}
