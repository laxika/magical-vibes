package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ManaPoolTest {

    @Nested
    @DisplayName("Adding and reading mana")
    class AddAndRead {

        @Test
        @DisplayName("Counts mana per color and in total across expiries")
        void countsPerColorAndTotal() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED);
            pool.add(ManaColor.RED, 2);
            pool.addPersistentMana(ManaColor.RED, 1);
            pool.addManaUntilEndOfCombat(ManaColor.GREEN, 2);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(4);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.get(ManaColor.BLUE)).isZero();
            assertThat(pool.getTotal()).isEqualTo(6);
            assertThat(pool.get(ManaColor.RED, ManaExpiry.STEP)).isEqualTo(3);
            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
            assertThat(pool.getPersistentMana(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN, ManaExpiry.END_OF_COMBAT)).isEqualTo(2);
        }

        @Test
        @DisplayName("Keeps equal units together in the order they first arrived")
        void groupsEqualUnitsInArrivalOrder() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.BLUE, 1);
            pool.add(ManaColor.RED);
            pool.addPersistentMana(ManaColor.BLUE, 2);

            assertThat(pool.getUnits()).containsExactly(
                    Map.entry(new ManaUnit(ManaColor.BLUE, ManaExpiry.END_OF_TURN), 3),
                    Map.entry(ManaUnit.plain(ManaColor.RED), 1));
        }
    }

    @Nested
    @DisplayName("Spending mana")
    class Spending {

        @Test
        @DisplayName("Spends mana of the asked color only")
        void spendsOnlyTheColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.add(ManaColor.GREEN);

            pool.remove(ManaColor.RED);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("Spends mana that empties at the end of the step before longer-lasting mana")
        void spendsStepManaFirst() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.RED, 1);
            pool.addManaUntilEndOfCombat(ManaColor.RED, 1);
            pool.add(ManaColor.RED);

            pool.remove(ManaColor.RED);

            assertThat(pool.get(ManaColor.RED, ManaExpiry.STEP)).isZero();
            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);
            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Spends mana lasting until end of combat before mana lasting until end of turn")
        void spendsCombatManaBeforeTurnMana() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.RED, 1);
            pool.addManaUntilEndOfCombat(ManaColor.RED, 1);

            pool.remove(ManaColor.RED);

            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isZero();
            assertThat(pool.getPersistentMana(ManaColor.RED)).isEqualTo(1);
        }

        @Test
        @DisplayName("Refuses to spend mana of a color the pool doesn't hold")
        void refusesToSpendMissingMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN);

            assertThatThrownBy(() -> pool.remove(ManaColor.RED)).isInstanceOf(IllegalStateException.class);
            assertThat(pool.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("Paying a cost leaves the longest-lasting mana in the pool")
        void payingKeepsLongestLastingMana() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.GREEN, 2);
            pool.add(ManaColor.GREEN, 2);

            new ManaCost("{1}{G}").pay(pool);

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getPersistentMana(ManaColor.GREEN)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Mana emptying")
    class Emptying {

        private ManaPool poolWithEveryExpiry() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.addManaUntilEndOfCombat(ManaColor.RED, 3);
            pool.addPersistentMana(ManaColor.RED, 4);
            return pool;
        }

        @Test
        @DisplayName("A step ending empties only mana that lasts until the end of the step")
        void stepEndEmptiesStepMana() {
            ManaPool pool = poolWithEveryExpiry();

            assertThat(pool.drainNonPersistent()).isTrue();

            assertThat(pool.get(ManaColor.RED, ManaExpiry.STEP)).isZero();
            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(3);
            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(4);
        }

        @Test
        @DisplayName("Combat ending empties mana that lasts until end of combat but keeps mana lasting until end of turn")
        void combatEndEmptiesCombatMana() {
            ManaPool pool = poolWithEveryExpiry();

            pool.clearCombatMana();
            pool.drainNonPersistent();

            assertThat(pool.get(ManaColor.RED)).isEqualTo(4);
            assertThat(pool.getPersistentMana(ManaColor.RED)).isEqualTo(4);
        }

        @Test
        @DisplayName("The turn ending empties every mana")
        void turnEndEmptiesEverything() {
            ManaPool pool = poolWithEveryExpiry();

            pool.clearCombatMana();
            pool.clearPersistentMana();
            pool.drainNonPersistent();

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Reports nothing drained when only longer-lasting mana is in the pool")
        void reportsNothingDrained() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.BLUE, 1);

            assertThat(pool.drainNonPersistent()).isFalse();
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Mana of a protected color doesn't empty")
        void protectedColorStays() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            pool.add(ManaColor.RED, 1);

            pool.drainNonPersistent(Set.of(ManaColor.GREEN));

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.get(ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("Converting emptying mana to colorless leaves longer-lasting mana its color")
        void convertsOnlyEmptyingMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.addPersistentMana(ManaColor.RED, 1);

            pool.convertNonPersistentManaToColorless(Set.of());

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getPersistentMana(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Converting emptying mana to a color leaves longer-lasting mana and the chosen color alone")
        void convertsToChosenColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.add(ManaColor.GREEN, 1);
            pool.addManaUntilEndOfCombat(ManaColor.RED, 1);

            pool.convertNonPersistentManaTo(ManaColor.GREEN, Set.of());

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.get(ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(3);
        }

        @Test
        @DisplayName("Losing all mana removes mana of every expiry")
        void clearRemovesEveryExpiry() {
            ManaPool pool = poolWithEveryExpiry();

            pool.clear();

            assertThat(pool.getTotal()).isZero();
            assertThat(pool.getPersistentMana(ManaColor.RED)).isZero();
            assertThat(pool.getUnits()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Copying and moving mana")
    class CopyingAndMoving {

        @Test
        @DisplayName("A copied pool keeps every unit and changes independently of the original")
        void copyIsIndependent() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 2);
            pool.addPersistentMana(ManaColor.WHITE, 1);

            ManaPool copy = new ManaPool(pool);
            copy.remove(ManaColor.WHITE);
            copy.clearPersistentMana();
            copy.drainNonPersistent();

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(3);
            assertThat(pool.getPersistentMana(ManaColor.WHITE)).isEqualTo(1);
            assertThat(copy.getTotal()).isZero();
        }

        @Test
        @DisplayName("Mana moved to another pool keeps how long it lasts (CR 106.13)")
        void addManaFromKeepsExpiry() {
            ManaPool source = new ManaPool();
            source.add(ManaColor.BLACK, 1);
            source.addPersistentMana(ManaColor.BLACK, 2);
            source.addManaUntilEndOfCombat(ManaColor.RED, 1);
            ManaPool recipient = new ManaPool();
            recipient.add(ManaColor.BLACK, 1);

            recipient.addManaFrom(source);

            assertThat(recipient.get(ManaColor.BLACK, ManaExpiry.STEP)).isEqualTo(2);
            assertThat(recipient.getPersistentMana(ManaColor.BLACK)).isEqualTo(2);
            assertThat(recipient.get(ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);
            recipient.drainNonPersistent();
            assertThat(recipient.getTotal()).isEqualTo(3);
        }
    }
}
