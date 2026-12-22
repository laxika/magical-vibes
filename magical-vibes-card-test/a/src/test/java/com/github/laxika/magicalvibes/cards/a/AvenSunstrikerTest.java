package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BreakOpen;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenSunstriker.class, BreakOpen.class, SoulSummons.class})
class AvenSunstrikerTest extends BaseCardTest {

    @Test
    @DisplayName("Turned face up for its megamorph cost, it gets a +1/+1 counter without using the stack")
    void megamorphPutsPlusOneCounterOnItWhenTurnedFaceUp() {
        harness.setHand(player1, List.of(new AvenSunstriker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent aven = findPermanent(player1, "Aven Sunstriker");
        assertThat(aven.isFaceDown()).isTrue();
        assertThat(aven.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aven));

        assertThat(aven.isFaceDown()).isFalse();
        assertThat(aven.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Turned face up by a spell, it gets no megamorph counter")
    void turningFaceUpWithSpellDoesNotGrantMegamorphCounter() {
        Permanent aven = faceDown(player2, new AvenSunstriker());
        harness.setHand(player1, List.of(new BreakOpen()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, aven.getId());

        assertThat(aven.isFaceDown()).isFalse();
        assertThat(aven.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Manifested and turned face up for its mana cost, it gets no megamorph counter")
    void manifestedAvenGetsNoCounterWhenTurnedFaceUpForItsManaCost() {
        harness.setLibrary(player1, List.of(new AvenSunstriker()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();

        Permanent aven = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isManifested)
                .findFirst().orElseThrow();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aven));

        assertThat(aven.isFaceDown()).isFalse();
        assertThat(aven.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Cast face up, it gets no megamorph counter")
    void castingFaceUpDoesNotGrantMegamorphCounter() {
        harness.setHand(player1, List.of(new AvenSunstriker()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent aven = findPermanent(player1, "Aven Sunstriker");
        assertThat(aven.isFaceDown()).isFalse();
        assertThat(aven.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Face up, it deals its damage in both combat damage steps")
    void faceUpCreatureDealsBothCombatDamageSteps() {
        addCreatureReady(player1, new AvenSunstriker());
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Face down, it has no double strike and deals 2 combat damage once")
    void faceDownCreatureDealsOnlyRegularCombatDamage() {
        faceDown(player1, new AvenSunstriker());
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Megamorphed after attacking face down, it deals 2 damage in each of the two combat damage steps")
    void megamorphedWhileAttackingDealsDoubleStrikeDamageWithItsCounter() {
        Permanent aven = faceDown(player1, new AvenSunstriker());
        harness.setLife(player2, 20);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.turnFaceUp(player1, 0);
        resolveCombat();

        assertThat(aven.isFaceDown()).isFalse();
        assertThat(aven.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("A creature without flying or reach can block it only while it is face down")
    void groundCreatureCannotBlockUntilAttackerIsFaceDown() {
        Permanent attacker = addCreatureReady(player1, new AvenSunstriker());
        Permanent blocker = faceDown(player2, new AvenSunstriker());

        assertThat(bls.canBlockAttacker(gd, blocker, attacker,
                gd.playerBattlefields.get(player2.getId()))).isFalse();

        attacker.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        assertThat(bls.canBlockAttacker(gd, blocker, attacker,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
    }
}
