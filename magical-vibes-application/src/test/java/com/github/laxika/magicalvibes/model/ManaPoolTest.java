package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

    @Nested
    @DisplayName("Mana provenance")
    class Provenance {

        private final ManaProvenance snow = ManaProvenance.of(ManaSourceTrait.SNOW);
        private final ManaProvenance treasure = ManaProvenance.of(ManaSourceTrait.TREASURE);

        @Test
        @DisplayName("Spending one of a snow green and a Treasure green leaves the other's source intact")
        void spendingOneUnitKeepsTheOthersSource() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1, snow);
            pool.add(ManaColor.GREEN, 1, treasure);

            ManaPayment spent = pool.recordSpending(() -> pool.remove(ManaColor.GREEN));

            assertThat(spent.total()).isEqualTo(1);
            assertThat(spent.count(ManaSourceTrait.SNOW) + spent.count(ManaSourceTrait.TREASURE)).isEqualTo(1);
            assertThat(pool.getSnowManaTotal() + pool.getTreasureManaTotal()).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Mana from a source with several traits counts for each and leaves with all of them")
        void unitCarriesSeveralTraits() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2, ManaProvenance.of(ManaSourceTrait.SNOW, ManaSourceTrait.ARTIFACT));

            assertThat(pool.getSnowMana(ManaColor.BLUE)).isEqualTo(2);
            assertThat(pool.getArtifactSourceManaTotal()).isEqualTo(2);

            ManaPayment spent = pool.recordSpending(() -> pool.remove(ManaColor.BLUE));

            assertThat(spent.count(ManaSourceTrait.SNOW)).isEqualTo(1);
            assertThat(spent.count(ManaSourceTrait.ARTIFACT)).isEqualTo(1);
            assertThat(pool.getSnowManaTotal()).isEqualTo(1);
            assertThat(pool.getArtifactSourceManaTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("Spends mana with a recorded source before mana without one")
        void spendsRecordedSourceFirst() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            pool.add(ManaColor.RED, 1, treasure);

            pool.remove(ManaColor.RED);

            assertThat(pool.getUnits()).containsExactly(Map.entry(ManaUnit.plain(ManaColor.RED), 1));
        }

        @Test
        @DisplayName("Spends mana from creatures and life-loss abilities after all other mana of the color")
        void spendsCreatureAndLifeLossManaLast() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));
            pool.addLifeLossAbilityMana(ManaColor.BLACK, 1);
            pool.add(ManaColor.BLACK, 1);

            pool.remove(ManaColor.BLACK);

            assertThat(pool.getCreatureMana(ManaColor.BLACK)).isEqualTo(1);
            assertThat(pool.getLifeLossAbilityMana(ManaColor.BLACK)).isEqualTo(1);
        }

        @Test
        @DisplayName("A payment keeping snow mana for later spends other mana of the color first")
        void keepsSnowManaForLater() {
            ManaPool pool = new ManaPool();
            pool.addSnowMana(ManaColor.GREEN, 1);
            pool.add(ManaColor.GREEN, 1);

            pool.keepingForLater(ManaSourceTrait.SNOW, () -> pool.remove(ManaColor.GREEN));

            assertThat(pool.getSnowMana(ManaColor.GREEN)).isEqualTo(1);
            pool.remove(ManaColor.GREEN);
            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Spending mana of a source trait takes only mana from such sources")
        void spendsOnlyMatchingSources() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 2);
            pool.add(ManaColor.WHITE, 1, ManaProvenance.of(ManaSourceTrait.LEGENDARY));
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));
            pool.add(ManaColor.GREEN, 1);

            pool.removeLegendarySourceMana(1);
            pool.removeCreatureMana(ManaColor.GREEN, 1);

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(2);
            assertThat(pool.getLegendarySourceManaTotal()).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getCreatureManaTotal()).isZero();
            assertThatThrownBy(() -> pool.removeLegendarySourceMana(1)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Recording a source on added mana marks only as many units as asked, newest first")
        void tagsNewestUnitsOnly() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.RED, 1);
            pool.add(ManaColor.RED, 1);

            pool.addCreatureMana(ManaColor.RED, 1);
            pool.addCreatureMana(ManaColor.BLUE, 1);

            assertThat(pool.getUnits()).containsExactly(
                    Map.entry(new ManaUnit(ManaColor.RED, ManaExpiry.END_OF_TURN), 1),
                    Map.entry(ManaUnit.of(ManaColor.RED, ManaProvenance.of(ManaSourceTrait.CREATURE)), 1));
            assertThat(pool.getCreatureManaTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("Records the producing permanent for a spell-cast trigger and reports what it produced")
        void tracksSpellCastTriggerSource() {
            UUID sourceId = UUID.randomUUID();
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 2);
            pool.addSpellCastTriggerMana(sourceId, ManaColor.COLORLESS, 1);

            assertThat(pool.getSpellCastTriggerManaTotals()).containsExactly(Map.entry(sourceId, 1));
            ManaPayment spent = pool.recordSpending(() -> pool.remove(ManaColor.COLORLESS));
            assertThat(spent.spellCastTriggerSources()).containsExactly(Map.entry(sourceId, 1));
            assertThat(pool.getSpellCastTriggerManaTotals()).isEmpty();
        }

        @Test
        @DisplayName("Converting snow mana to another color keeps its other sources")
        void convertSnowManaKeepsProvenance() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW, ManaSourceTrait.BASIC_LAND));

            assertThat(pool.convertSnowMana(ManaColor.GREEN, ManaColor.BLUE)).isTrue();

            assertThat(pool.getSnowMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getBasicLandMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isZero();
        }

        @Test
        @DisplayName("Emptying mana converted to colorless keeps its sources")
        void drainConversionKeepsProvenance() {
            ManaPool pool = new ManaPool();
            pool.addSnowMana(ManaColor.RED, 2);

            pool.convertNonPersistentManaToColorless(Set.of());

            assertThat(pool.getSnowMana(ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Emptying the pool removes mana whatever its source")
        void drainRemovesTaggedMana() {
            ManaPool pool = new ManaPool();
            pool.addSnowMana(ManaColor.RED, 1);
            pool.add(ManaColor.RED, 1, treasure);

            assertThat(pool.drainNonPersistent()).isTrue();

            assertThat(pool.getTotal()).isZero();
            assertThat(pool.getSnowManaTotal()).isZero();
            assertThat(pool.getTreasureManaTotal()).isZero();
        }

        @Test
        @DisplayName("Mana moved to another pool keeps what produced it (CR 106.13)")
        void addManaFromKeepsProvenance() {
            ManaPool source = new ManaPool();
            source.addSnowMana(ManaColor.BLACK, 1);
            ManaPool recipient = new ManaPool();

            recipient.addManaFrom(source);

            assertThat(recipient.getSnowMana(ManaColor.BLACK)).isEqualTo(1);
        }

        @Test
        @DisplayName("A copied pool keeps what produced its mana")
        void copyKeepsProvenance() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1, treasure);

            ManaPool copy = new ManaPool(pool);
            copy.remove(ManaColor.WHITE);

            assertThat(pool.getTreasureManaTotal()).isEqualTo(1);
            assertThat(copy.getTreasureManaTotal()).isZero();
        }

        @Test
        @DisplayName("Withheld spell-only mana comes back as the same units")
        void spellOnlyManaComesBackUnchanged() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1, ManaProvenance.of(ManaSourceTrait.BASIC_LAND));
            pool.addSpellOnlyMana(ManaColor.RED, 1);
            Map<ManaUnit, Integer> before = Map.copyOf(pool.getUnits());

            Map<ManaUnit, Integer> withheld = pool.withdrawSpellOnlyMana();
            assertThat(pool.getTotal()).isZero();
            pool.restoreSpellOnlyMana(withheld);

            assertThat(pool.getUnits()).isEqualTo(before);
        }

        @Test
        @DisplayName("A pool of only life-loss mana holds those units with their sources")
        void lifeLossPoolHoldsOnlyLifeLossMana() {
            ManaPool pool = new ManaPool();
            pool.addLifeLossAbilityMana(ManaColor.BLACK, 2);
            pool.add(ManaColor.BLACK, 3);

            ManaPool lifeLoss = pool.lifeLossAbilityManaPool();

            assertThat(lifeLoss.get(ManaColor.BLACK)).isEqualTo(2);
            assertThat(lifeLoss.getLifeLossAbilityMana(ManaColor.BLACK)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Spend logs")
    class SpendLogs {

        private final ManaProvenance treasure = ManaProvenance.of(ManaSourceTrait.TREASURE);

        @Test
        @DisplayName("Records only the units spent while the log is open")
        void recordsUnitsSpentWhileOpen() {
            ManaPool pool = new ManaPool();
            pool.addSnowMana(ManaColor.GREEN, 2);
            pool.remove(ManaColor.GREEN);

            pool.beginSpendLog();
            pool.remove(ManaColor.GREEN);
            ManaPayment payment = pool.endSpendLog();

            assertThat(payment.units()).containsExactly(
                    Map.entry(ManaUnit.of(ManaColor.GREEN, ManaProvenance.of(ManaSourceTrait.SNOW)), 1));
            assertThat(payment.countByColor(ManaSourceTrait.SNOW)).containsExactly(Map.entry(ManaColor.GREEN, 1));
        }

        @Test
        @DisplayName("Nested logs each record what was spent while they were open")
        void nestedLogs() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);

            pool.beginSpendLog();
            pool.remove(ManaColor.RED);
            ManaPayment inner = pool.recordSpending(() -> pool.remove(ManaColor.RED));
            ManaPayment outer = pool.endSpendLog();

            assertThat(inner.total()).isEqualTo(1);
            assertThat(outer.total()).isEqualTo(2);
            assertThatThrownBy(pool::endSpendLog).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Mana spent as though it were another color is recorded as the mana it is (CR 609.4b)")
        void convertedManaIsRecordedAsOriginal() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1, treasure);

            ManaPayment payment = pool.recordSpending(() -> {
                pool.convert(ManaColor.WHITE, ManaColor.RED);
                pool.remove(ManaColor.RED);
            });

            assertThat(payment.units()).containsExactly(Map.entry(ManaUnit.of(ManaColor.WHITE, treasure), 1));
        }

        @Test
        @DisplayName("Mana converted and converted back unspent is not recorded")
        void convertedBackManaIsNotRecorded() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1);

            ManaPayment payment = pool.recordSpending(() -> {
                pool.convert(ManaColor.WHITE, ManaColor.COLORLESS);
                pool.convert(ManaColor.COLORLESS, ManaColor.WHITE);
            });

            assertThat(payment.total()).isZero();
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Spending the units of a payment made from a copy removes exactly those units")
        void spendUnitsRemovesExactUnits() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 1);
            pool.add(ManaColor.BLUE, 1, treasure);
            ManaPool treasureOnly = pool.copyForTreasurePayment();

            ManaPayment payment = treasureOnly.recordSpending(() -> treasureOnly.remove(ManaColor.BLUE));
            pool.spendUnits(payment);

            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getTreasureManaTotal()).isZero();
            assertThatThrownBy(() -> pool.spendUnits(payment)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Treasure-only payment spends only Treasure mana and records it")
        void payWithTreasureManaSpendsTreasureUnits() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            pool.add(ManaColor.GREEN, 1, treasure);

            assertThat(pool.canPayWithTreasureMana(new ManaCost("{1}{G}"), 0)).isFalse();
            ManaPayment payment = pool.recordSpending(() -> pool.payWithTreasureMana(new ManaCost("{G}"), 0));

            assertThat(payment.count(ManaSourceTrait.TREASURE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getTreasureManaTotal()).isZero();
        }
    }
}
