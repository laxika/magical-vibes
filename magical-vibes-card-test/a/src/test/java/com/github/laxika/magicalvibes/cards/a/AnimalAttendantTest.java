package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaPool;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.d.DaruHealer;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnimalAttendant.class, DaruHealer.class, DoubleMajor.class, FugitiveWizard.class, GrizzlyBears.class})
class AnimalAttendantTest extends BaseCardTest {

    @Test
    @DisplayName("Its counter-granting mana records that a creature able to make more than one color produced it")
    void manaRecordsItsSourceTraits() {
        addCreatureReady(player1, new AnimalAttendant());

        activateAnimalAttendant(ManaColor.GREEN);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.MULTICOLORED, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A non-Human creature cast with its mana enters with an additional +1/+1 counter")
    void nonHumanCreatureSpellEntersWithAnAdditionalCounterWhenPaidWithItsMana() {
        addCreatureReady(player1, new AnimalAttendant());
        harness.addMana(player1, ManaColor.BLUE, 1);
        activateAnimalAttendant();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Human creature cast with its mana enters without an additional counter")
    void HumanCreatureSpellDoesNotGetAnAdditionalCounter() {
        addCreatureReady(player1, new AnimalAttendant());
        activateAnimalAttendant(ManaColor.BLUE);

        harness.setHand(player1, List.of(new FugitiveWizard()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent wizard = findPermanent(player1, "Fugitive Wizard");
        assertThat(wizard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A non-Human creature cast with other mana enters without an additional counter")
    void CreatureWithoutAnimalAttendantManaDoesNotGetAnAdditionalCounter() {
        addCreatureReady(player1, new AnimalAttendant());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Mana from two Attendants spent on one non-Human creature gives it two additional counters")
    void manaFromTwoAttendantsGrantsTwoAdditionalCounters() {
        addCreatureReady(player1, new AnimalAttendant());
        activateAnimalAttendant();
        addCreatureReady(player1, new AnimalAttendant());
        activateAnimalAttendant();
        harness.setHand(player1, List.of(new GrizzlyBears()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Grizzly Bears").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(2);
    }

    @Test
    @DisplayName("Mana spent on a Human doesn't give a counter to a non-Human creature cast later")
    void manaSpentOnAHumanDoesNotGrantCountersToALaterCreature() {
        addCreatureReady(player1, new AnimalAttendant());
        activateAnimalAttendant(ManaColor.BLUE);
        harness.setHand(player1, List.of(new FugitiveWizard(), new GrizzlyBears()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Fugitive Wizard").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
        assertThat(findPermanent(player1, "Grizzly Bears").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"WHITE", "BLUE", "BLACK", "RED", "GREEN"})
    @DisplayName("Taps for one mana of the chosen color without using the stack")
    void producesOneManaOfTheChosenColorAndTaps(ManaColor color) {
        Permanent attendant = addCreatureReady(player1, new AnimalAttendant());

        activateAnimalAttendant(color);

        assertThat(attendant.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A Human card cast face down with its mana is a non-Human creature spell, so it enters with the counter")
    void faceDownHumanEntersWithAnAdditionalCounter() {
        addCreatureReady(player1, new AnimalAttendant());
        activateAnimalAttendant();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new DaruHealer()));

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent healer = findPermanent(player1, "Daru Healer");
        assertThat(healer.isFaceDown()).isTrue();
        assertThat(healer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A copy of the creature spell its mana was spent on doesn't enter with the additional counter")
    void copyOfTheSpellDoesNotGetTheAdditionalCounter() {
        addCreatureReady(player1, new AnimalAttendant());
        activateAnimalAttendant();
        harness.addMana(player1, ManaColor.GREEN, 1);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears, new DoubleMajor()));

        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> bearsPermanents = findPermanents(player1, "Grizzly Bears");
        assertThat(bearsPermanents).hasSize(2);
        Permanent original = bearsPermanents.stream()
                .filter(permanent -> !permanent.getCard().isToken()).findFirst().orElseThrow();
        Permanent token = bearsPermanents.stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();
        assertThat(original.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void activateAnimalAttendant() {
        activateAnimalAttendant(ManaColor.GREEN);
    }

    private void activateAnimalAttendant(ManaColor color) {
        int sourceIndex = gd.playerBattlefields.get(player1.getId()).size() - 1;
        harness.activateAbility(player1, sourceIndex, null, null);
        harness.handleListChoice(player1, color.name());
    }
}
