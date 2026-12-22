package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.ScornfulEgotist;
import com.github.laxika.magicalvibes.cards.t.TempleOfTheFalseGod;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AvenFarseer.class, ScornfulEgotist.class, TempleOfTheFalseGod.class})
class AvenFarseerTest extends BaseCardTest {

    @Test
    @DisplayName("Gets a +1/+1 counter when another creature is turned face up for its morph cost")
    void putsCounterOnItselfWhenAnotherCreatureTurnsFaceUp() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        harness.setHand(player1, List.of(new ScornfulEgotist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent faceDownEgotist = findPermanent(player1, "Scornful Egotist");
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(faceDownEgotist));
        resolveAllTriggers();

        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers when it is itself turned face up")
    void triggersWhenItTurnsFaceUp() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        farseer.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, farseer);
        resolveAllTriggers();

        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers when an opponent's permanent is turned face up and isn't a creature")
    void triggersForAnOpponentsFaceDownNoncreaturePermanent() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        Permanent faceDownTemple = harness.addToBattlefieldAndReturn(player2, new TempleOfTheFalseGod());
        faceDownTemple.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, faceDownTemple);
        resolveAllTriggers();

        assertThat(faceDownTemple.isFaceDown()).isFalse();
        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Each Farseer gets one counter for each permanent turned face up, as its triggers resolve")
    void eachFarseerGetsOneCounterForEachPermanentTurnedFaceUp() {
        Permanent ownFarseer = addCreatureReady(player1, new AvenFarseer());
        Permanent opposingFarseer = addCreatureReady(player2, new AvenFarseer());
        Permanent first = addCreatureReady(player1, new ScornfulEgotist());
        Permanent second = addCreatureReady(player2, new ScornfulEgotist());
        first.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        second.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, first);
        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, second);

        assertThat(ownFarseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(opposingFarseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        resolveAllTriggers();

        assertThat(ownFarseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(opposingFarseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Doesn't trigger for another permanent while it is face down")
    void faceDownFarseerDoesNotTriggerForAnotherPermanent() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        Permanent egotist = addCreatureReady(player2, new ScornfulEgotist());
        farseer.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, egotist);
        resolveAllTriggers();

        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The counter goes on the Farseer, not on the permanent turned face up")
    void turnedPermanentGetsNoCounter() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        Permanent egotist = addCreatureReady(player2, new ScornfulEgotist());
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, egotist);
        resolveAllTriggers();

        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(egotist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Still gets the counter if it is turned face down before the trigger resolves")
    void triggerResolvesAfterFarseerIsTurnedFaceDown() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        Permanent egotist = addCreatureReady(player2, new ScornfulEgotist());
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, egotist);
        farseer.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        resolveAllTriggers();

        assertThat(farseer.isFaceDown()).isTrue();
        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Still gets the counter if the permanent turned face up leaves before the trigger resolves")
    void triggerResolvesAfterTurnedPermanentLeavesTheBattlefield() {
        Permanent farseer = addCreatureReady(player1, new AvenFarseer());
        Permanent egotist = addCreatureReady(player2, new ScornfulEgotist());
        egotist.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, egotist);
        gd.playerBattlefields.get(player2.getId()).remove(egotist);
        gd.playerGraveyards.get(player2.getId()).add(egotist.getCard());
        resolveAllTriggers();

        assertThat(farseer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
