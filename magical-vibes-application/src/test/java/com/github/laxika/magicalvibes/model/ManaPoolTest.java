package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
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

        @Test
        @DisplayName("Spends one unit of the color that matches the filter")
        void removeMatchingSpendsTheMatchingUnit() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1);
            pool.addSnowMana(ManaColor.GREEN, 1);

            pool.removeMatching(ManaColor.GREEN, unit -> unit.has(ManaSourceTrait.SNOW));

            assertThat(pool.getSnowMana(ManaColor.GREEN)).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Holds mana usable only for colorless spells or colorless permanents' abilities apart from plain mana")
        void holdsColorlessSpellOrPermanentAbilityMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColorlessSpellsOrPermanentAbilities().applyTo(pool, ManaColor.COLORLESS, 2);

            assertThat(pool.getColorlessSpellOrPermanentAbilityMana()).isEqualTo(2);
            assertThat(pool.get(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getTotalAllMana()).isEqualTo(2);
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
    @DisplayName("Restricted mana and mana riders")
    class RestrictionsAndRiders {

        private final ManaRestriction legendary = new ManaRestriction.LegendarySpells();
        private final ManaRider riot = new ManaRider.Riot();

        @Test
        @DisplayName("Restricted mana is kept apart from the mana any payment can spend")
        void restrictedUnitsAreNotSpentAsUnrestrictedMana() {
            ManaPool pool = new ManaPool();
            legendary.applyTo(pool, ManaColor.BLUE, 1);
            pool.add(ManaColor.BLUE, 1);

            pool.remove(ManaColor.BLUE);

            assertThat(pool.get(ManaColor.BLUE)).isZero();
            assertThat(pool.getLegendarySpellOnlyMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getUnitRestrictions()).containsExactly(legendary);
        }

        @Test
        @DisplayName("Mana for legendary spells that can't be countered is one restriction with a can't-be-countered rider")
        void uncounterableLegendaryManaCarriesRider() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.LegendarySpellsUncounterable().applyTo(pool, ManaColor.COLORLESS, 2);

            assertThat(pool.getLegendarySpellOnlyColorless()).isEqualTo(2);
            assertThat(pool.getRiderManaTotal(new ManaRider.CantBeCountered(false))).isEqualTo(2);
            assertThat(pool.getUnitRestrictions()).containsExactly(legendary);
        }

        @Test
        @DisplayName("Restricted mana keeps the provenance of the source that produced it")
        void restrictedUnitsKeepProvenance() {
            ManaPool pool = new ManaPool();
            legendary.applyTo(pool, ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.CREATURE));

            assertThat(pool.getUnits()).containsOnlyKeys(new ManaUnit(ManaColor.GREEN, legendary, Set.of(),
                    ManaProvenance.of(ManaSourceTrait.CREATURE), ManaExpiry.STEP));
        }

        @Test
        @DisplayName("A rider goes on mana already in the pool that doesn't carry it, up to the amount asked")
        void addRiderTagsUnitsWithoutIt() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 3);

            pool.addRider(ManaColor.RED, 2, riot);
            pool.addRider(ManaColor.RED, 2, riot);

            assertThat(pool.getRiderMana(riot, ManaColor.RED)).isEqualTo(3);
            assertThat(pool.getRiders()).containsExactly(riot);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(3);
        }

        @Test
        @DisplayName("Mana whose riders don't fire is spent last, and mana whose rider fires first")
        void spendOrderFollowsFiringRiders() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            pool.addRider(ManaColor.RED, 1, riot);
            pool.add(ManaColor.RED, 1);

            pool.remove(ManaColor.RED);
            assertThat(pool.getRiderMana(riot, ManaColor.RED)).isEqualTo(1);

            pool.add(ManaColor.RED, 1);
            pool.setFiringRiders(Set.of(riot));
            pool.remove(ManaColor.RED);
            assertThat(pool.getRiderMana(riot, ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("Setting the firing riders returns the ones set before")
        void setFiringRidersReturnsPrevious() {
            ManaPool pool = new ManaPool();

            assertThat(pool.setFiringRiders(Set.of(riot))).isEmpty();
            assertThat(pool.setFiringRiders(null)).containsExactly(riot);
            assertThat(pool.getFiringRiders()).isEmpty();
        }

        @Test
        @DisplayName("Spent copy-rider mana is counted per rider until claimed or discarded")
        void spentCopyRiderManaIsCountedUntilClaimed() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 3);
            pool.addRider(ManaColor.BLUE, 3, new ManaRider.Copy(ManaCopyRider.SPELL_OR_ABILITY));

            pool.remove(ManaColor.BLUE);
            pool.remove(ManaColor.BLUE);

            assertThat(pool.takeSpentCopyGrantingMana(ManaCopyRider.INSTANT_OR_SORCERY_SPELL)).isZero();
            assertThat(pool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY)).isEqualTo(2);
            assertThat(pool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY)).isZero();
            pool.remove(ManaColor.BLUE);
            pool.discardSpentCopyGrantingMana();
            assertThat(pool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY)).isZero();
        }

        @Test
        @DisplayName("Rider mana spent on a spell's payment is kept, once per unit, until the spell claims it")
        void spentSpellRiderManaIsKeptUntilClaimed() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.addRider(ManaColor.RED, 2, riot);
            pool.addRider(ManaColor.RED, 2, new ManaRider.CantBeCountered(false));
            ManaUnit riderUnit = pool.getUnits().keySet().iterator().next();

            pool.openPayment(new ManaPool.OpenPayment(null, null, true));
            pool.remove(ManaColor.RED);
            ManaPool copy = new ManaPool(pool);

            assertThat(pool.takeSpentSpellRiderMana().units()).containsExactly(Map.entry(riderUnit, 1));
            assertThat(pool.takeSpentSpellRiderMana().units()).isEmpty();
            assertThat(copy.takeSpentSpellRiderMana().units()).containsExactly(Map.entry(riderUnit, 1));
        }

        @Test
        @DisplayName("Rider mana spent on a payment that isn't a spell's is not kept for a spell")
        void spentRiderManaOutsideSpellPaymentIsNotKept() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            pool.addRider(ManaColor.RED, 1, riot);

            pool.openPayment(new ManaPool.OpenPayment(null, null));
            pool.remove(ManaColor.RED);

            assertThat(pool.takeSpentSpellRiderMana().units()).isEmpty();
        }

        @Test
        @DisplayName("Mana that becomes colorless keeps its restriction and riders")
        void colorChangeKeepsRestrictionAndRiders() {
            ManaPool pool = new ManaPool();
            legendary.applyTo(pool, ManaColor.WHITE, 1);
            pool.add(ManaColor.RED, 1);
            pool.addRider(ManaColor.RED, 1, riot);

            pool.convertNonPersistentManaToColorless(Set.of());

            assertThat(pool.getLegendarySpellOnlyColorless()).isEqualTo(1);
            assertThat(pool.getRiderMana(riot, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getTotalAllMana()).isEqualTo(2);
        }

        @Test
        @DisplayName("Restricted mana and mana with riders empty from the pool like any other mana")
        void restrictedAndRiderManaDrain() {
            ManaPool pool = new ManaPool();
            legendary.applyTo(pool, ManaColor.WHITE, 1);
            pool.addSubtypeCreatureMana(CardSubtype.ELF, ManaColor.GREEN, 1, true);
            pool.add(ManaColor.RED, 1);
            pool.addRider(ManaColor.RED, 1, riot);

            assertThat(pool.drainNonPersistent()).isTrue();

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(pool.getUnitRestrictions()).isEmpty();
            assertThat(pool.getRiders()).isEmpty();
        }

        @Test
        @DisplayName("Mana for creature spells of a type is counted only for that type")
        void subtypeCreatureManaIsCountedPerSubtype() {
            ManaPool pool = new ManaPool();
            pool.addSubtypeCreatureMana(CardSubtype.ELF, ManaColor.GREEN, 2);

            assertThat(pool.getSubtypeCreatureManaForColor(Set.of(CardSubtype.ELF), ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getSubtypeCreatureManaTotal(Set.of(CardSubtype.GOBLIN))).isZero();
            assertThat(pool.getRiders()).isEmpty();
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

            new ManaCost("{L}").pay(pool);
            pool.removeCreatureMana(ManaColor.GREEN, 1);

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(2);
            assertThat(pool.getLegendarySourceManaTotal()).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getCreatureManaTotal()).isZero();
            assertThat(new ManaCost("{L}").canPay(pool)).isFalse();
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
        @DisplayName("Restricting the mana added since a snapshot keeps each unit's source")
        void restrictingAddedManaKeepsItsSource() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            Map<ManaUnit, Integer> before = Map.copyOf(pool.getUnits());
            pool.add(ManaColor.RED, 2, ManaProvenance.of(ManaSourceTrait.BASIC_LAND));

            pool.restrictAddedSince(before, new ManaRestriction.Spells());

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getSpellOnlyMana(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getUnits()).containsEntry(new ManaUnit(ManaColor.RED, new ManaRestriction.Spells(),
                    Set.of(), ManaProvenance.of(ManaSourceTrait.BASIC_LAND), ManaExpiry.STEP), 2);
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
            ManaSpendContext whiteAsRed = ManaSpendContext.NONE.withPermissions(
                    new ManaSpendPermissions(true, false, false, AnyManaSpending.NONE, false, false));

            ManaPayment payment = new ManaCost("{R}").pay(pool, whiteAsRed, 0, 0);

            assertThat(payment.units()).containsExactly(Map.entry(ManaUnit.of(ManaColor.WHITE, treasure), 1));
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

    @Nested
    @DisplayName("Restricted mana a payment may spend")
    class PaymentAcceptance {

        @Test
        @DisplayName("Spell-only and ability-only mana count only toward all the pool's mana")
        void restrictedManaLeftOutOfPlainTotals() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1);
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 2);
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.RED, 3);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getSpellOnlyMana(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getAbilityOnlyMana(ManaColor.RED)).isEqualTo(3);
            assertThat(pool.getTotalAllMana()).isEqualTo(6);
        }

        @Test
        @DisplayName("With no payment open, restricted mana pays every payment of a kind it accepts")
        void acceptsByPurposeWithoutOpenPayment() {
            ManaPool pool = new ManaPool();

            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.SPELL),
                    new ManaRestriction.Spells())).isTrue();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.OTHER),
                    new ManaRestriction.Spells())).isFalse();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.COMBAT_COST),
                    new ManaRestriction.Spells())).isFalse();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.COMBAT_COST),
                    new ManaRestriction.SpellsProhibited())).isTrue();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.OTHER),
                    new ManaRestriction.SpellsProhibited())).isFalse();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY),
                    new ManaRestriction.Spells())).isFalse();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY),
                    new ManaRestriction.LandAbilities())).isFalse();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.SPECIAL_ACTION),
                    new ManaRestriction.SpellsProhibited())).isTrue();
        }

        @Test
        @DisplayName("An open payment decides alone, unless the payment's context accepts the restriction")
        void openPaymentDecides() {
            ManaPool pool = new ManaPool();
            pool.openPayment(new ManaPool.OpenPayment(Set.of(new ManaRestriction.LandAbilities()), null));
            ManaSpendContext ability = ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY);

            assertThat(pool.accepts(ability, new ManaRestriction.LandAbilities())).isTrue();
            assertThat(pool.accepts(ability, new ManaRestriction.Abilities())).isFalse();
            assertThat(pool.accepts(ability.acceptingRestrictions(Set.of(new ManaRestriction.Abilities())),
                    new ManaRestriction.Abilities())).isTrue();
        }

        @Test
        @DisplayName("An open payment that judged no restrictions leaves them to the payment's kind")
        void openPaymentWithoutJudgedRestrictions() {
            ManaPool pool = new ManaPool();
            pool.openPayment(new ManaPool.OpenPayment(null, ManaSpendPermissions.snowManaAsAnyColor()));

            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.SPELL),
                    new ManaRestriction.Spells())).isTrue();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY),
                    new ManaRestriction.Spells())).isFalse();
        }

        @Test
        @DisplayName("Opening a payment returns the one open before, and its permissions are the pool's open ones")
        void openPaymentReturnsPrevious() {
            ManaPool pool = new ManaPool();
            ManaPool.OpenPayment first = new ManaPool.OpenPayment(null, ManaSpendPermissions.snowManaAsAnyColor());

            assertThat(pool.getOpenPermissions()).isEqualTo(ManaSpendPermissions.NONE);
            assertThat(pool.openPayment(first)).isNull();
            assertThat(pool.getOpenPermissions()).isEqualTo(ManaSpendPermissions.snowManaAsAnyColor());
            assertThat(pool.openPayment(null)).isEqualTo(first);
            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("A special action's payment keeps the permissions of the payment open before it")
        void specialActionKeepsOpenPermissions() {
            ManaPool pool = new ManaPool();
            pool.openPayment(new ManaPool.OpenPayment(Set.of(), ManaSpendPermissions.blueManaAsAnyColor()));

            ManaPool.SpecialActionManaState state = pool.promoteSpecialActionMana();

            assertThat(pool.getOpenPermissions()).isEqualTo(ManaSpendPermissions.blueManaAsAnyColor());
            pool.restorePromotedSpecialActionMana(state);
            assertThat(pool.getOpenPayment().accepted()).isEmpty();
        }

        @Test
        @DisplayName("Mana restricted to costs of a shape pays a cost of that shape even while another payment is open")
        void acceptsByCostShape() {
            ManaPool pool = new ManaPool();
            pool.openPayment(new ManaPool.OpenPayment(Set.of(), null));
            ManaSpendContext ability = ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY);
            ManaSpendContext.CostShape withX = new ManaSpendContext.CostShape(true, false);
            ManaSpendContext.CostShape upkeep = new ManaSpendContext.CostShape(false, true);

            assertThat(pool.accepts(ability, new ManaRestriction.XCosts())).isFalse();
            assertThat(pool.accepts(ability.withCost(withX), new ManaRestriction.XCosts())).isTrue();
            assertThat(pool.accepts(ability.withCost(withX), new ManaRestriction.CumulativeUpkeepCosts())).isFalse();
            assertThat(pool.accepts(ManaSpendContext.of(ManaSpendContext.Purpose.RESOLUTION_COST).withCost(upkeep),
                    new ManaRestriction.CumulativeUpkeepCosts())).isTrue();
        }

        @Test
        @DisplayName("Kicked, {X}, cumulative upkeep and colored-cost mana are units left out of the plain totals")
        void costShapeManaIsRestrictedUnits() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.KickedCosts().applyTo(pool, ManaColor.GREEN, 2);
            new ManaRestriction.KickedOrInstantSorceryCosts().applyTo(pool, ManaColor.BLUE, 1);
            new ManaRestriction.XCosts().applyTo(pool, ManaColor.COLORLESS, 4);
            new ManaRestriction.XSpellCosts().applyTo(pool, ManaColor.GREEN, 1);
            new ManaRestriction.CumulativeUpkeepCosts().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.ColoredCosts().applyTo(pool, ManaColor.WHITE, 1);

            assertThat(pool.getTotal()).isZero();
            assertThat(pool.getKickedOnlyMana(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getKickedOrInstantSorceryOnlyManaTotal()).isEqualTo(1);
            assertThat(pool.getXCostOnlyColorless()).isEqualTo(4);
            assertThat(pool.getXSpellOnlyMana(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getCumulativeUpkeepOnlyColorless()).isEqualTo(1);
            assertThat(pool.getColoredCostOnlyMana(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.getTotalAllMana()).isEqualTo(10);

            ManaPool copy = new ManaPool(pool);
            pool.clear();

            assertThat(copy.getXCostOnlyColorless()).isEqualTo(4);
            assertThat(copy.getKickedOnlyManaTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("Lists the restrictions in the pool that accept every payment of a kind")
        void acceptedByEveryPurpose() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.PowerUpAbilities().applyTo(pool, ManaColor.RED, 1);

            assertThat(pool.acceptedByEvery(ManaSpendContext.Purpose.ABILITY))
                    .containsExactly(new ManaRestriction.Abilities());
            assertThat(pool.acceptedByEvery(ManaSpendContext.Purpose.SPELL))
                    .containsExactly(new ManaRestriction.Spells());
        }

        @Test
        @DisplayName("Spell-only mana can't pay a special action, while mana barred from spells can")
        void specialActionSpendsOnlyManaItAccepts() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);

            assertThat(new ManaCost("{1}").canPayForSpecialAction(pool)).isFalse();

            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaCost("{1}").payForSpecialAction(pool);

            assertThat(pool.getSpellOnlyMana(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getSpellProhibitedMana(ManaColor.COLORLESS)).isZero();
            assertThat(pool.getOpenPayment()).isNull();
        }

        @Test
        @DisplayName("Face-down, Room and face-up mana are restricted units kept out of the plain totals")
        void faceDownAndRoomManaAreRestrictedUnits() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.FaceDownSpellsOrTurnFaceUp().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.FaceDownSpellsOrTurnCreaturesFaceUp().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.EnchantmentOrRoomUnlockOrTurnFaceUp().applyTo(pool, ManaColor.BLUE, 1);
            new ManaRestriction.RoomSpellsOrUnlocks().applyTo(pool, ManaColor.RED, 2);
            new ManaRestriction.TurnPermanentsFaceUp().applyTo(pool, ManaColor.GREEN, 2);

            assertThat(pool.get(ManaColor.RED)).isZero();
            assertThat(pool.getFaceDownSpellsOrTurnFaceUpMana(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getFaceDownSpellsOrTurnFaceUpMana(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getEnchantmentOrRoomUnlockOrTurnFaceUpMana(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getRoomSpellsOrUnlocksMana(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getTurnPermanentsFaceUpManaTotal()).isEqualTo(2);
            assertThat(pool.getTotalAllMana()).isEqualTo(7);
            assertThat(new ManaPool(pool).getRoomSpellsOrUnlocksManaTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("A special action spends face-up-only mana only once the payment for turning face up is open")
        void faceUpManaNeedsTheTurnFaceUpPayment() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.TurnPermanentsFaceUp().applyTo(pool, ManaColor.GREEN, 2);

            assertThat(new ManaCost("{2}").canPayForSpecialAction(pool)).isFalse();

            pool.openPayment(new ManaPool.OpenPayment(Set.of(new ManaRestriction.TurnPermanentsFaceUp()), null));
            new ManaCost("{1}{G}").pay(pool, 0);

            assertThat(pool.getTurnPermanentsFaceUpManaTotal()).isZero();
        }

        @Test
        @DisplayName("Spell-only mana can't pay a cost paid while a spell or ability resolves")
        void resolutionCostRejectsSpellOnlyMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);

            assertThat(new ManaCost("{1}").canPayResolutionCost(pool)).isFalse();
        }
    }

    @Nested
    @DisplayName("Mana restricted by a spell's characteristics")
    class SpellCharacteristicRestrictions {

        @Test
        @DisplayName("Monocolored-spell mana is restricted to spells of the mana's own color")
        void monocoloredManaKeepsItsColor() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.MonocoloredSpells().applyTo(pool, ManaColor.RED, 2);
            new ManaRestriction.MonocoloredSpells().applyTo(pool, ManaColor.COLORLESS, 1);

            assertThat(pool.getUnitRestrictions()).containsExactlyInAnyOrder(
                    new ManaRestriction.MonocoloredSpells(CardColor.RED), new ManaRestriction.MonocoloredSpells());
            assertThat(pool.getMonocoloredSpellOnlyMana(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.get(ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("Instant-and-sorcery mana counts only its own units, not foretell-or-instant/sorcery mana")
        void instantSorceryManaCountsOnlyItsUnits() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))
                    .applyTo(pool, ManaColor.RED, 2);
            new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))
                    .applyTo(pool, ManaColor.RED, 4);
            new ManaRestriction.ForetellOrInstantSorcery().applyTo(pool, ManaColor.RED, 1);

            assertThat(pool.getInstantSorceryOnlyColored(ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getInstantSorceryOnlyColoredTotal()).isEqualTo(2);
            assertThat(pool.getForetellOrInstantSorceryOnlyColored(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getRestrictedRed()).isEqualTo(4);
        }

        @Test
        @DisplayName("Cast-zone mana views count only the units of their own restriction")
        void castZoneManaViewsCountTheirUnits() {
            ManaPool pool = new ManaPool();
            UUID exiledCard = UUID.randomUUID();
            new ManaRestriction.FlashbackSpellsFromGraveyard().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.GraveyardSpells().applyTo(pool, ManaColor.COLORLESS, 2);
            new ManaRestriction.NonHandSpells().applyTo(pool, ManaColor.WHITE, 1);
            new ManaRestriction.NonHandSpellsOnly().applyTo(pool, ManaColor.WHITE, 1);
            new ManaRestriction.NonOwnedSpells().applyTo(pool, ManaColor.BLACK, 1);
            new ManaRestriction.NonStartingDeckSpells().applyTo(pool, ManaColor.GREEN, 1);
            new ManaRestriction.ExiledSpells().applyTo(pool, ManaColor.BLUE, 1);
            new ManaRestriction.ExiledCardSpell(exiledCard).applyTo(pool, ManaColor.BLUE, 2);
            new ManaRestriction.DisturbOrInstantSorcery().applyTo(pool, ManaColor.BLUE, 1);

            assertThat(pool.getFlashbackOnlyMana(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getFlashbackOnlyManaTotal()).isEqualTo(1);
            assertThat(pool.getGraveyardOnlyMana(ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getNonHandSpellOnlyMana(ManaColor.WHITE)).isEqualTo(2);
            assertThat(pool.getNonHandSpellOnlyManaTotal()).isEqualTo(2);
            assertThat(pool.getNonOwnedSpellOnlyManaTotal()).isEqualTo(1);
            assertThat(pool.getOutsideStartingDeckSpellOnlyMana(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getExiledSpellOnlyManaTotal()).isEqualTo(1);
            assertThat(pool.getExiledCardOnlyMana(exiledCard)).containsEntry(ManaColor.BLUE, 2);
            assertThat(pool.getDisturbOrInstantSorceryOnlyColored(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.BLUE)).isZero();
        }

        @Test
        @DisplayName("A copy keeps cast-zone mana units independent of the original")
        void copyKeepsCastZoneMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.GraveyardSpells().applyTo(pool, ManaColor.RED, 2);

            ManaPool copy = new ManaPool(pool);
            new ManaRestriction.GraveyardSpells().applyTo(copy, ManaColor.RED, 1);

            assertThat(pool.getGraveyardOnlyMana(ManaColor.RED)).isEqualTo(2);
            assertThat(copy.getGraveyardOnlyMana(ManaColor.RED)).isEqualTo(3);
        }

        @Test
        @DisplayName("A copy keeps creature-spell mana with the creature provenance of its source")
        void copyKeepsCreatureSpellManaProvenance() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.CreatureSpells().applyTo(pool, ManaColor.GREEN, 2,
                    ManaProvenance.of(ManaSourceTrait.CREATURE));

            ManaPool copy = new ManaPool(pool);

            assertThat(copy.getCreatureSpellOnlyMana(ManaColor.GREEN)).isEqualTo(2);
            assertThat(copy.getUnits().keySet()).allMatch(unit -> unit.has(ManaSourceTrait.CREATURE));
        }
    }

    @Nested
    @DisplayName("Mana restricted by subtype")
    class SubtypeRestrictions {

        @Test
        @DisplayName("Party mana is counted for each of the four party types and survives a copy")
        void partyManaIsCountedForEachPartyType() {
            ManaPool pool = new ManaPool();
            pool.addSubtypeSpellOrAbilityMana(
                    Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD),
                    ManaColor.BLUE, 1);

            ManaPool copy = new ManaPool(pool);

            assertThat(copy.getSubtypeSpellOrAbilityManaForColor(Set.of(CardSubtype.WIZARD), ManaColor.BLUE))
                    .isEqualTo(1);
            assertThat(copy.getSubtypeSpellOrAbilityManaTotal(Set.of(CardSubtype.ROGUE))).isEqualTo(1);
            assertThat(copy.getSubtypeSpellOrAbilityManaTotal(Set.of(CardSubtype.GOBLIN))).isZero();
            assertThat(copy.get(ManaColor.BLUE)).isZero();
        }

        @Test
        @DisplayName("Colorless Eldrazi mana and Equipment mana are counted with their subtype's spell-or-ability mana")
        void colorlessSubtypeAndEquipmentManaAreSubtypeMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColorlessSubtypeSpellsOrAbilities(CardSubtype.ELDRAZI)
                    .applyTo(pool, ManaColor.COLORLESS, 2);
            new ManaRestriction.EquipmentSpellsOrEquipAbilities().applyTo(pool, ManaColor.WHITE, 1);

            assertThat(pool.getColorlessSubtypeSpellOrAbilityMana(CardSubtype.ELDRAZI)).isEqualTo(2);
            assertThat(pool.getSubtypeSpellOrAbilityManaForColor(Set.of(CardSubtype.ELDRAZI), ManaColor.COLORLESS))
                    .isEqualTo(2);
            assertThat(pool.getSubtypeSpellOrAbilityManaTotal(Set.of(CardSubtype.EQUIPMENT))).isEqualTo(1);
            assertThat(pool.getTotalAllMana()).isEqualTo(3);
        }

        @Test
        @DisplayName("Mana of the chosen type or for legendary creature spells takes the source's chosen type")
        void subtypeOrLegendaryManaTakesTheChosenType() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.SubtypeOrLegendaryCreatureSpells(null)
                    .applyTo(pool, ManaColor.GREEN, 1, CardSubtype.ELF);

            assertThat(pool.getUnitRestrictions())
                    .containsExactly(new ManaRestriction.SubtypeOrLegendaryCreatureSpells(CardSubtype.ELF));
            assertThat(pool.getSubtypeOrLegendaryCreatureManaForColor(Set.of(CardSubtype.ELF), ManaColor.GREEN))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("Mana from a source with no chosen type is still added, for legendary creature spells only")
        void subtypeOrLegendaryManaWithoutAChosenTypeIsAdded() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.SubtypeOrLegendaryCreatureSpells(null)
                    .applyTo(pool, ManaColor.GREEN, 1, (CardSubtype) null);

            assertThat(pool.getTotalAllMana()).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isZero();
        }

        @Test
        @DisplayName("Spell-only subtype mana is counted for any of its subtypes")
        void subtypeSpellOnlyManaIsCountedForAnyOfItsSubtypes() {
            ManaPool pool = new ManaPool();
            pool.addSubtypeSpellOnlyMana(Set.of(CardSubtype.AURA, CardSubtype.EQUIPMENT), ManaColor.WHITE, 2);

            assertThat(pool.getSubtypeSpellOnlyManaForColor(Set.of(CardSubtype.EQUIPMENT), ManaColor.WHITE))
                    .isEqualTo(2);
            assertThat(pool.getSubtypeSpellOnlyManaTotal(Set.of(CardSubtype.VEHICLE))).isZero();
        }
    }

    @Nested
    @DisplayName("Artifact, Powerstone and Myr restricted mana")
    class ArtifactRestrictedMana {

        @Test
        @DisplayName("Each restriction is its own unit, outside the mana any payment may spend")
        void restrictionsAreUnits() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ArtifactSpells().applyTo(pool, ManaColor.COLORLESS, 2);
            new ManaRestriction.ArtifactSpellsOnly().applyTo(pool, ManaColor.COLORLESS, 3);
            new ManaRestriction.ArtifactAbilities(true).applyTo(pool, ManaColor.BLUE, 2);
            new ManaRestriction.ArtifactSpellsOrAbilities().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.MYR).applyTo(pool, ManaColor.COLORLESS, 2);

            assertThat(pool.getArtifactOnlyColorless()).isEqualTo(2);
            assertThat(pool.getArtifactSpellOnlyColorless()).isEqualTo(3);
            assertThat(pool.getArtifactAbilityOnlyMana(ManaColor.BLUE)).isEqualTo(2);
            assertThat(pool.getArtifactSpellOrAbilityOnlyMana(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getMyrOnlyColorless()).isEqualTo(2);
            assertThat(pool.getTotal()).isZero();
            assertThat(pool.getTotalAllMana()).isEqualTo(10);
        }

        @Test
        @DisplayName("Powerstone mana carries the nonartifact-spell restriction, as Hydraulic Helper's mana does")
        void powerstoneManaSharesTheRestriction() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.NonartifactSpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);

            assertThat(pool.getUnitRestrictions()).containsExactly(new ManaRestriction.NonartifactSpellsProhibited());
            assertThat(pool.getPowerstoneOnlyColorless()).isEqualTo(2);
        }

        @Test
        @DisplayName("Karn's Powerstone mana lasts until end of turn, a Powerstone token's until the step ends")
        void persistentPowerstoneManaLastsTheTurn() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 2);

            pool.drainNonPersistent();

            assertThat(pool.getPowerstoneOnlyColorless()).isEqualTo(2);
            assertThat(pool.getPersistentPowerstoneOnlyColorless()).isEqualTo(2);

            pool.clearPersistentMana();
            pool.drainNonPersistent();

            assertThat(pool.getPowerstoneOnlyColorless()).isZero();
        }

        @Test
        @DisplayName("A payment spends the Powerstone mana that drains sooner and keeps Karn's")
        void paymentKeepsPersistentPowerstoneMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            pool.openPayment(new ManaPool.OpenPayment(pool.acceptedByEvery(ManaSpendContext.Purpose.ABILITY), null));

            new ManaCost("{1}").pay(pool);

            assertThat(pool.getPersistentPowerstoneOnlyColorless()).isEqualTo(1);
            assertThat(pool.getPowerstoneOnlyColorless()).isEqualTo(1);
        }

        @Test
        @DisplayName("A copy and a merge keep the restriction and the expiry")
        void copyAndMergeKeepRestrictionAndExpiry() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.ArtifactSpells(true).applyTo(pool, ManaColor.BLUE, 1);

            ManaPool copy = new ManaPool(pool);
            ManaPool merged = new ManaPool();
            merged.addManaFrom(pool);

            for (ManaPool result : List.of(copy, merged)) {
                assertThat(result.getPersistentPowerstoneOnlyColorless()).isEqualTo(1);
                assertThat(result.getArtifactOnlyMana(ManaColor.BLUE)).isEqualTo(1);
                assertThat(result.getUnitRestrictions()).contains(new ManaRestriction.ArtifactSpells(true));
            }
        }
    }
}
