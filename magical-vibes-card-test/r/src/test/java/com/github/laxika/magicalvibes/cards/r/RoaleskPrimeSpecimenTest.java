package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RoaleskPrimeSpecimen.class, DogWalker.class, ThayanEvokers.class})
class RoaleskPrimeSpecimenTest extends BaseCardTest {

    @Test
    @DisplayName("Paying X conjures a random creature card with mana value X and cloaks it")
    void paysXToConjureAndCloakAnExactManaValueCreature() {
        harness.addToBattlefield(player1, new RoaleskPrimeSpecimen());
        Permanent dogWalker = castFaceDownDogWalker();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dogWalker));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 2);

        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isCloaked)
                .findFirst()
                .orElseThrow();
        assertThat(cloaked.getCard().getManaValue()).isEqualTo(2);
        assertThat(cloaked.getCard().isConjured()).isTrue();
        assertThat(cloaked.isFaceDown()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The creature card is conjured into the hand first, then cloaked from the hand")
    void conjuresIntoHandThenCloaksFromHand() {
        harness.addToBattlefield(player1, new RoaleskPrimeSpecimen());
        Permanent dogWalker = castFaceDownDogWalker();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dogWalker));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);

        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isCloaked)
                .findFirst()
                .orElseThrow();
        assertThat(cloaked.getEnteredFromZone()).isEqualTo(Zone.HAND);
        assertThat(gameLogContains("conjures a card into their hand")).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Choosing X = 0 conjures and cloaks nothing")
    void choosingZeroConjuresNothing() {
        harness.addToBattlefield(player1, new RoaleskPrimeSpecimen());
        Permanent dogWalker = castFaceDownDogWalker();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dogWalker));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(Permanent::isCloaked);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("The cloaked creature gains a {G/U} ability that turns it face up")
    void cloakedCreatureCanTurnFaceUpForHybridMana() {
        harness.addToBattlefield(player1, new RoaleskPrimeSpecimen());
        Permanent dogWalker = castFaceDownDogWalker();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dogWalker));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);

        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isCloaked)
                .findFirst()
                .orElseThrow();
        assertThat(gs.getEffectiveActivatedAbilities(gd, dogWalker))
                .noneMatch(ability -> "{G/U}: Turn this creature face up.".equals(ability.getDescription()));
        int cloakedIndex = gd.playerBattlefields.get(player1.getId()).indexOf(cloaked);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, cloakedIndex, 0, null, null);
        harness.passBothPriorities();

        assertThat(cloaked.isFaceDown()).isFalse();
    }

    private Permanent castFaceDownDogWalker() {
        harness.setHand(player1, java.util.List.of(new DogWalker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return findPermanents(player1, "Dog Walker").stream()
                .filter(Permanent::isFaceDown)
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("Conjuring the creature card triggers conjure abilities")
    void conjuringTheCloakedCreatureTriggersConjureAbilities() {
        harness.addToBattlefield(player1, new RoaleskPrimeSpecimen());
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Permanent dogWalker = castFaceDownDogWalker();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dogWalker));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 2);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(Permanent::isCloaked);
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The cloaked creature's turn-face-up ability ends once it is face up (for as long as it remains face down)")
    void turnFaceUpAbilityEndsOnceFaceUp() {
        harness.addToBattlefield(player1, new RoaleskPrimeSpecimen());
        Permanent dogWalker = castFaceDownDogWalker();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dogWalker));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleXValueChosen(player1, 1);
        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isCloaked)
                .findFirst()
                .orElseThrow();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(cloaked), 0, null, null);
        harness.passBothPriorities();

        assertThat(cloaked.isFaceDown()).isFalse();
        assertThat(gs.getEffectiveActivatedAbilities(gd, cloaked))
                .noneMatch(ability -> "{G/U}: Turn this creature face up.".equals(ability.getDescription()));
    }
}
