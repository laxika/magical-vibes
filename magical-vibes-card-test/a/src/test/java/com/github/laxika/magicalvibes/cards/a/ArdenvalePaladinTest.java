package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArdenvalePaladin.class, DoubleMajor.class})
class ArdenvalePaladinTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter when at least three white mana is spent")
    void entersWithCounterWhenThreeWhiteManaIsSpent() {
        harness.setHand(player1, List.of(new ArdenvalePaladin()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Ardenvale Paladin");
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not enter with a counter when fewer than three white mana is spent")
    void doesNotEnterWithCounterWhenFewerThanThreeWhiteManaIsSpent() {
        harness.setHand(player1, List.of(new ArdenvalePaladin()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Ardenvale Paladin");
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
    @Test
    @DisplayName("Two white mana is below the adamant threshold")
    void doesNotEnterWithCounterWhenTwoWhiteManaIsSpent() {
        harness.setHand(player1, List.of(new ArdenvalePaladin()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Ardenvale Paladin");
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Four white mana still gives exactly one counter without a triggered ability")
    void entersWithOneCounterWhenFourWhiteManaIsSpent() {
        harness.setHand(player1, List.of(new ArdenvalePaladin()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Ardenvale Paladin");
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("White mana added after casting does not satisfy adamant")
    void whiteManaInPoolDoesNotCountAsManaSpent() {
        harness.setHand(player1, List.of(new ArdenvalePaladin()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Ardenvale Paladin");
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Three mana of another color does not satisfy adamant")
    void threeManaOfAnotherColorDoesNotCount() {
        harness.setHand(player1, List.of(new ArdenvalePaladin()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent paladin = findPermanent(player1, "Ardenvale Paladin");
        assertThat(paladin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A copy of the spell enters without a counter while the original still gets its own")
    void copyOfTheSpellGetsNoCounter() {
        ArdenvalePaladin card = new ArdenvalePaladin();
        harness.setHand(player1, List.of(card, new DoubleMajor()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, card.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> paladins = findPermanents(player1, "Ardenvale Paladin");
        assertThat(paladins).hasSize(2);
        Permanent original = paladins.stream()
                .filter(permanent -> !permanent.getCard().isToken()).findFirst().orElseThrow();
        Permanent token = paladins.stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();
        assertThat(original.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }
}
