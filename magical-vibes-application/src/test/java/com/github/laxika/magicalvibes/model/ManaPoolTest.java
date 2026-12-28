package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.testutil.ManaPools;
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
            pool.add(new ManaUnit(ManaColor.GREEN, ManaExpiry.END_OF_COMBAT), 2);

            assertThat(pool.get(ManaColor.RED)).isEqualTo(4);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.get(ManaColor.BLUE)).isZero();
            assertThat(pool.getTotal()).isEqualTo(6);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.STEP)).isEqualTo(3);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
            assertThat(ManaPools.manaLasting(pool, ManaColor.GREEN, ManaExpiry.END_OF_COMBAT)).isEqualTo(2);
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
            pool.add(new ManaUnit(ManaColor.RED, ManaExpiry.END_OF_COMBAT), 1);
            pool.add(ManaColor.RED);

            pool.remove(ManaColor.RED);

            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.STEP)).isZero();
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Spends mana lasting until end of combat before mana lasting until end of turn")
        void spendsCombatManaBeforeTurnMana() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.RED, 1);
            pool.add(new ManaUnit(ManaColor.RED, ManaExpiry.END_OF_COMBAT), 1);

            pool.remove(ManaColor.RED);

            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isZero();
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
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

            new ManaCost("{1}{G}").pay(pool, ManaSpendContext.NONE, 0);

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(ManaPools.manaLasting(pool, ManaColor.GREEN, ManaExpiry.END_OF_TURN)).isEqualTo(2);
        }

        @Test
        @DisplayName("Spends one unit of the color that matches the filter")
        void removeMatchingSpendsTheMatchingUnit() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1);
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

            pool.removeMatching(ManaColor.GREEN, unit -> unit.has(ManaSourceTrait.SNOW));

            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Holds mana usable only for colorless spells or colorless permanents' abilities apart from plain mana")
        void holdsColorlessSpellOrPermanentAbilityMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColorlessSpellsOrPermanentAbilities().applyTo(pool, ManaColor.COLORLESS, 2);

            assertThat(pool.getRestrictedMana(ManaRestriction.ColorlessSpellsOrPermanentAbilities.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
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
            pool.add(new ManaUnit(ManaColor.RED, ManaExpiry.END_OF_COMBAT), 3);
            pool.addPersistentMana(ManaColor.RED, 4);
            return pool;
        }

        @Test
        @DisplayName("A step ending empties only mana that lasts until the end of the step")
        void stepEndEmptiesStepMana() {
            ManaPool pool = poolWithEveryExpiry();

            assertThat(pool.drainNonPersistent(Set.of())).isTrue();

            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.STEP)).isZero();
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(3);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(4);
        }

        @Test
        @DisplayName("Combat ending empties mana that lasts until end of combat but keeps mana lasting until end of turn")
        void combatEndEmptiesCombatMana() {
            ManaPool pool = poolWithEveryExpiry();

            pool.clearCombatMana();
            pool.drainNonPersistent(Set.of());

            assertThat(pool.get(ManaColor.RED)).isEqualTo(4);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(4);
        }

        @Test
        @DisplayName("The turn ending empties every mana")
        void turnEndEmptiesEverything() {
            ManaPool pool = poolWithEveryExpiry();

            pool.clearCombatMana();
            pool.clearPersistentMana();
            pool.drainNonPersistent(Set.of());

            assertThat(pool.getTotal()).isZero();
        }

        @Test
        @DisplayName("Reports nothing drained when only longer-lasting mana is in the pool")
        void reportsNothingDrained() {
            ManaPool pool = new ManaPool();
            pool.addPersistentMana(ManaColor.BLUE, 1);

            assertThat(pool.drainNonPersistent(Set.of())).isFalse();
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

            pool.convertNonPersistentManaTo(ManaColor.COLORLESS, Set.of());

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isEqualTo(1);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Converting emptying mana to a color leaves longer-lasting mana and the chosen color alone")
        void convertsToChosenColor() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);
            pool.add(ManaColor.GREEN, 1);
            pool.add(new ManaUnit(ManaColor.RED, ManaExpiry.END_OF_COMBAT), 1);

            pool.convertNonPersistentManaTo(ManaColor.GREEN, Set.of());

            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(3);
        }

        @Test
        @DisplayName("Losing all mana removes mana of every expiry")
        void clearRemovesEveryExpiry() {
            ManaPool pool = poolWithEveryExpiry();

            pool.clear();

            assertThat(pool.getTotal()).isZero();
            assertThat(ManaPools.manaLasting(pool, ManaColor.RED, ManaExpiry.END_OF_TURN)).isZero();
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

            ManaPool copy = pool.copy();
            copy.remove(ManaColor.WHITE);
            copy.clearPersistentMana();
            copy.drainNonPersistent(Set.of());

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(3);
            assertThat(ManaPools.manaLasting(pool, ManaColor.WHITE, ManaExpiry.END_OF_TURN)).isEqualTo(1);
            assertThat(copy.getTotal()).isZero();
        }

        @Test
        @DisplayName("Mana moved to another pool keeps how long it lasts (CR 106.13)")
        void addManaFromKeepsExpiry() {
            ManaPool source = new ManaPool();
            source.add(ManaColor.BLACK, 1);
            source.addPersistentMana(ManaColor.BLACK, 2);
            source.add(new ManaUnit(ManaColor.RED, ManaExpiry.END_OF_COMBAT), 1);
            ManaPool recipient = new ManaPool();
            recipient.add(ManaColor.BLACK, 1);

            recipient.addManaFrom(source);

            assertThat(ManaPools.manaLasting(recipient, ManaColor.BLACK, ManaExpiry.STEP)).isEqualTo(2);
            assertThat(ManaPools.manaLasting(recipient, ManaColor.BLACK, ManaExpiry.END_OF_TURN)).isEqualTo(2);
            assertThat(ManaPools.manaLasting(recipient, ManaColor.RED, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);
            recipient.drainNonPersistent(Set.of());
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
            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getUnitRestrictions()).containsExactly(legendary);
        }

        @Test
        @DisplayName("Mana for legendary spells that can't be countered is one restriction with a can't-be-countered rider")
        void uncounterableLegendaryManaCarriesRider() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.LegendarySpellsUncounterable().applyTo(pool, ManaColor.COLORLESS, 2);

            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(ManaPools.riderManaTotal(pool, new ManaRider.CantBeCountered(false))).isEqualTo(2);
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
        @DisplayName("A production puts its riders on the mana added while it runs, not on mana already in the pool")
        void productionRidersGoOnlyOnManaItAdds() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2);

            pool.producing(ManaProduction.withRiders(Set.of(riot)), () -> {
                pool.add(ManaColor.RED, 1);
                pool.add(ManaUnit.plain(ManaColor.RED).withRider(new ManaRider.CantBeCountered(false)), 1);
            });
            pool.add(ManaColor.RED, 1);

            assertThat(pool.getUnits()).containsExactly(
                    Map.entry(ManaUnit.plain(ManaColor.RED), 3),
                    Map.entry(ManaUnit.plain(ManaColor.RED).withRider(riot), 1),
                    Map.entry(ManaUnit.plain(ManaColor.RED).withRider(new ManaRider.CantBeCountered(false))
                            .withRider(riot), 1));
        }

        @Test
        @DisplayName("A restricted production restricts the unrestricted mana it adds; restricted mana keeps its own")
        void productionRestrictionGoesOnlyOnUnrestrictedManaItAdds() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1);
            ManaRestriction spells = new ManaRestriction.Spells();

            pool.producing(ManaProduction.restrictedTo(spells), () -> {
                pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.BASIC_LAND));
                legendary.applyTo(pool, ManaColor.GREEN, 1);
            });

            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getUnits()).containsKeys(
                    new ManaUnit(ManaColor.GREEN, spells, Set.of(), ManaProvenance.of(ManaSourceTrait.BASIC_LAND),
                            ManaExpiry.STEP),
                    new ManaUnit(ManaColor.GREEN, legendary, Set.of(), ManaProvenance.NONE, ManaExpiry.STEP));
        }

        @Test
        @DisplayName("Mana whose riders don't fire is spent last, and mana whose rider fires first")
        void spendOrderFollowsFiringRiders() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 1);
            pool.add(ManaColor.RED, 1);

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE, 0);
            assertThat(ManaPools.riderMana(pool, riot, ManaColor.RED)).isEqualTo(1);

            pool.add(ManaColor.RED, 1);
            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withFiringRiders(Set.of(riot)), 0);
            assertThat(ManaPools.riderMana(pool, riot, ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("Spent copy-rider mana is counted per rider until claimed or discarded")
        void spentCopyRiderManaIsCountedUntilClaimed() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.BLUE).withRider(new ManaRider.Copy(ManaCopyRider.SPELL_OR_ABILITY)), 3);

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
        @DisplayName("Rider mana spent on a spell's payment is kept for that spell, once per unit, until it claims it")
        void spentSpellRiderManaIsKeptUntilClaimed() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot).withRider(new ManaRider.CantBeCountered(false)), 2);
            ManaUnit riderUnit = pool.getUnits().keySet().iterator().next();
            Card spell = new Card();

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.SPELL, spell), 0);
            ManaPool copy = pool.copy();

            assertThat(pool.takeSpentSpellRiderMana(UUID.randomUUID()).units()).isEmpty();
            assertThat(pool.takeSpentSpellRiderMana(spell.getId()).units()).containsExactly(Map.entry(riderUnit, 1));
            assertThat(pool.takeSpentSpellRiderMana(spell.getId()).units()).isEmpty();
            assertThat(copy.takeSpentSpellRiderMana(spell.getId()).units()).containsExactly(Map.entry(riderUnit, 1));
        }

        @Test
        @DisplayName("A spell claims the rider mana kept for each of its faces together")
        void spentSpellRiderManaIsClaimedForEveryFace() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 2);
            ManaUnit riderUnit = pool.getUnits().keySet().iterator().next();
            Card front = new Card();
            Card back = new Card();

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.SPELL, front), 0);
            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.SPELL, back), 0);

            assertThat(pool.takeSpentSpellRiderMana(front.getId(), null, back.getId()).units())
                    .containsExactly(Map.entry(riderUnit, 2));
        }

        @Test
        @DisplayName("Rider mana kept for a cast that won't claim it is forgotten, and a cleared pool keeps none")
        void spentSpellRiderManaIsForgotten() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 2);
            Card forgotten = new Card();
            Card cleared = new Card();

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.SPELL, forgotten), 0);
            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.SPELL, cleared), 0);
            pool.forgetSpentSpellRiderMana(forgotten.getId());

            assertThat(pool.takeSpentSpellRiderMana(forgotten.getId()).units()).isEmpty();
            pool.clear();
            assertThat(pool.takeSpentSpellRiderMana(cleared.getId()).units()).isEmpty();
        }

        @Test
        @DisplayName("Rider mana kept for a cast that never claimed it is forgotten as the step's mana empties")
        void spentSpellRiderManaIsForgottenAtStepEnd() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 1);
            Card spell = new Card();

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.SPELL, spell), 0);
            pool.drainNonPersistent(Set.of());

            assertThat(pool.takeSpentSpellRiderMana(spell.getId()).units()).isEmpty();
        }

        @Test
        @DisplayName("Rider mana spent on a payment that isn't a spell's is not kept for a spell")
        void spentRiderManaOutsideSpellPaymentIsNotKept() {
            ManaPool pool = new ManaPool();
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 1);
            Card source = new Card();

            new ManaCost("{R}").pay(pool, ManaSpendContext.NONE.withPurpose(ManaSpendContext.Purpose.ABILITY, source), 0);

            assertThat(pool.takeSpentSpellRiderMana(source.getId()).units()).isEmpty();
        }

        @Test
        @DisplayName("Mana that becomes colorless keeps its restriction and riders")
        void colorChangeKeepsRestrictionAndRiders() {
            ManaPool pool = new ManaPool();
            legendary.applyTo(pool, ManaColor.WHITE, 1);
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 1);

            pool.convertNonPersistentManaTo(ManaColor.COLORLESS, Set.of());

            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(ManaPools.riderMana(pool, riot, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getTotalAllMana()).isEqualTo(2);
        }

        @Test
        @DisplayName("Restricted mana and mana with riders empty from the pool like any other mana")
        void restrictedAndRiderManaDrain() {
            ManaPool pool = new ManaPool();
            legendary.applyTo(pool, ManaColor.WHITE, 1);
            pool.add(new ManaUnit(ManaColor.GREEN, new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF), Set.of(new ManaRider.CantBeCountered(false)), ManaProvenance.NONE, ManaExpiry.STEP), 1);
            pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 1);

            assertThat(pool.drainNonPersistent(Set.of())).isTrue();

            assertThat(pool.getTotalAllMana()).isZero();
            assertThat(pool.getUnitRestrictions()).isEmpty();
            assertThat(pool.getRiders()).isEmpty();
        }

        @Test
        @DisplayName("Mana for creature spells of a type is counted only for that type")
        void subtypeCreatureManaIsCountedPerSubtype() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF).applyTo(pool, ManaColor.GREEN, 2);

            assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF)::equals, ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(new ManaRestriction.SubtypeCreatureSpells(CardSubtype.GOBLIN)::equals)).isZero();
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
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.SNOW) + pool.getSourceManaTotal(ManaSourceTrait.TREASURE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Mana from a source with several traits counts for each and leaves with all of them")
        void unitCarriesSeveralTraits() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLUE, 2, ManaProvenance.of(ManaSourceTrait.SNOW, ManaSourceTrait.ARTIFACT));

            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLUE)).isEqualTo(2);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.ARTIFACT)).isEqualTo(2);

            ManaPayment spent = pool.recordSpending(() -> pool.remove(ManaColor.BLUE));

            assertThat(spent.count(ManaSourceTrait.SNOW)).isEqualTo(1);
            assertThat(spent.count(ManaSourceTrait.ARTIFACT)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.SNOW)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.ARTIFACT)).isEqualTo(1);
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
            pool.add(ManaColor.BLACK, 1, ManaProvenance.of(ManaSourceTrait.LIFE_LOSS_ABILITY));
            pool.add(ManaColor.BLACK, 1);

            pool.remove(ManaColor.BLACK);

            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.BLACK)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.LIFE_LOSS_ABILITY, ManaColor.BLACK)).isEqualTo(1);
        }

        @Test
        @DisplayName("A payment keeping snow mana for later spends other mana of the color first")
        void keepsSnowManaForLater() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            pool.add(ManaColor.GREEN, 1);

            pool.keepingForLater(ManaSourceTrait.SNOW, () -> pool.remove(ManaColor.GREEN));

            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(1);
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

            new ManaCost("{L}").pay(pool, ManaSpendContext.NONE, 0);
            pool.removeCreatureMana(ManaColor.GREEN, 1);

            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(2);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.LEGENDARY)).isZero();
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.CREATURE)).isZero();
            assertThat(new ManaCost("{L}").canPay(pool)).isFalse();
        }

        @Test
        @DisplayName("Mana from a source is read per color and in total, restricted mana included")
        void readsSourceManaPerColorAndInTotal() {
            ManaPool pool = new ManaPool();
            ManaProvenance snow = ManaProvenance.of(ManaSourceTrait.SNOW);
            pool.add(ManaColor.GREEN, 2, snow);
            pool.add(ManaColor.BLUE, 1);
            new ManaRestriction.Spells().applyTo(pool, ManaColor.BLUE, 1, snow);

            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.SNOW)).isEqualTo(3);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.RED)).isZero();
            assertThat(ManaPools.count(pool, unit -> unit.color() == ManaColor.BLUE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Records the producing permanent for a spell-cast trigger and reports what it produced")
        void tracksSpellCastTriggerSource() {
            UUID sourceId = UUID.randomUUID();
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);
            pool.add(ManaColor.COLORLESS, 1, ManaProvenance.NONE.withSpellCastTriggerSource(sourceId));

            assertThat(ManaPools.count(pool, unit -> sourceId.equals(unit.provenance().spellCastTriggerSourceId()))).isEqualTo(1);
            ManaPayment spent = pool.recordSpending(() -> pool.remove(ManaColor.COLORLESS));
            assertThat(spent.spellCastTriggerSources()).containsExactly(Map.entry(sourceId, 1));
            assertThat(ManaPools.count(pool, unit -> unit.provenance().spellCastTriggerSourceId() != null)).isZero();
        }

        @Test
        @DisplayName("Emptying mana converted to colorless keeps its sources")
        void drainConversionKeepsProvenance() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 2, ManaProvenance.of(ManaSourceTrait.SNOW));

            pool.convertNonPersistentManaTo(ManaColor.COLORLESS, Set.of());

            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Emptying the pool removes mana whatever its source")
        void drainRemovesTaggedMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.RED, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            pool.add(ManaColor.RED, 1, treasure);

            assertThat(pool.drainNonPersistent(Set.of())).isTrue();

            assertThat(pool.getTotal()).isZero();
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.SNOW)).isZero();
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.TREASURE)).isZero();
        }

        @Test
        @DisplayName("Mana moved to another pool keeps what produced it (CR 106.13)")
        void addManaFromKeepsProvenance() {
            ManaPool source = new ManaPool();
            source.add(ManaColor.BLACK, 1, ManaProvenance.of(ManaSourceTrait.SNOW));
            ManaPool recipient = new ManaPool();

            recipient.addManaFrom(source);

            assertThat(recipient.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLACK)).isEqualTo(1);
        }

        @Test
        @DisplayName("A copied pool keeps what produced its mana")
        void copyKeepsProvenance() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.WHITE, 1, treasure);

            ManaPool copy = pool.copy();
            copy.remove(ManaColor.WHITE);

            assertThat(pool.getSourceManaTotal(ManaSourceTrait.TREASURE)).isEqualTo(1);
            assertThat(copy.getSourceManaTotal(ManaSourceTrait.TREASURE)).isZero();
        }

        @Test
        @DisplayName("A pool of only life-loss mana holds those units with their sources")
        void lifeLossPoolHoldsOnlyLifeLossMana() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.BLACK, 2, ManaProvenance.of(ManaSourceTrait.LIFE_LOSS_ABILITY));
            pool.add(ManaColor.BLACK, 3);

            ManaPool lifeLoss = pool.lifeLossAbilityManaPool();

            assertThat(lifeLoss.get(ManaColor.BLACK)).isEqualTo(2);
            assertThat(lifeLoss.getSourceMana(ManaSourceTrait.LIFE_LOSS_ABILITY, ManaColor.BLACK)).isEqualTo(2);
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
            pool.add(ManaColor.GREEN, 2, ManaProvenance.of(ManaSourceTrait.SNOW));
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
            ManaPool treasureOnly = new ManaPool();
            treasureOnly.add(ManaColor.BLUE, 1, treasure);

            ManaPayment payment = treasureOnly.recordSpending(() -> treasureOnly.remove(ManaColor.BLUE));
            pool.spendUnits(payment);

            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.TREASURE)).isZero();
            assertThatThrownBy(() -> pool.spendUnits(payment)).isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("Treasure-only payment spends only Treasure mana and records it")
        void payWithTreasureManaSpendsTreasureUnits() {
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 2);
            pool.add(ManaColor.GREEN, 1, treasure);

            ManaPool treasures = pool.treasureManaPool();
            assertThat(new ManaCost("{1}{G}").canPay(treasures)).isFalse();
            ManaPayment payment = treasures.recordSpending(() -> new ManaCost("{G}").pay(treasures, ManaSpendContext.NONE, 0));
            pool.spendUnits(payment);

            assertThat(payment.count(ManaSourceTrait.TREASURE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getSourceManaTotal(ManaSourceTrait.TREASURE)).isZero();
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
            assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.Abilities || r instanceof ManaRestriction.SpellsProhibited, ManaColor.RED)).isEqualTo(3);
            assertThat(pool.getTotalAllMana()).isEqualTo(6);
        }

        @Test
        @DisplayName("Restricted mana pays every payment of a kind it accepts")
        void acceptsByPurpose() {
            assertThat(paymentOf(ManaSpendContext.Purpose.SPELL).accepts(new ManaRestriction.Spells())).isTrue();
            assertThat(paymentOf(ManaSpendContext.Purpose.OTHER).accepts(new ManaRestriction.Spells())).isFalse();
            assertThat(paymentOf(ManaSpendContext.Purpose.COMBAT_COST).accepts(new ManaRestriction.Spells())).isFalse();
            assertThat(paymentOf(ManaSpendContext.Purpose.COMBAT_COST)
                    .accepts(new ManaRestriction.SpellsProhibited())).isTrue();
            assertThat(paymentOf(ManaSpendContext.Purpose.OTHER)
                    .accepts(new ManaRestriction.SpellsProhibited())).isFalse();
            assertThat(paymentOf(ManaSpendContext.Purpose.ABILITY).accepts(new ManaRestriction.Spells())).isFalse();
            assertThat(paymentOf(ManaSpendContext.Purpose.ABILITY)
                    .accepts(new ManaRestriction.LandAbilities())).isFalse();
            assertThat(paymentOf(ManaSpendContext.Purpose.SPECIAL_ACTION)
                    .accepts(new ManaRestriction.SpellsProhibited())).isTrue();
        }

        private static ManaSpendContext paymentOf(ManaSpendContext.Purpose purpose) {
            return ManaSpendContext.of(purpose);
        }

        @Test
        @DisplayName("A payment spends the restricted mana its context accepts, besides what its kind accepts")
        void contextAcceptedRestrictions() {
            ManaSpendContext ability = ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY)
                    .acceptingRestrictions(Set.of(new ManaRestriction.LandAbilities()));

            assertThat(ability.accepts(new ManaRestriction.LandAbilities())).isTrue();
            assertThat(ability.accepts(new ManaRestriction.Abilities())).isTrue();
            assertThat(ability.accepts(new ManaRestriction.Spells())).isFalse();
        }

        @Test
        @DisplayName("Mana restricted to costs of a shape pays a cost of that shape")
        void acceptsByCostShape() {
            ManaSpendContext ability = ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY);
            ManaSpendContext.CostShape withX = new ManaSpendContext.CostShape(true, false);
            ManaSpendContext.CostShape upkeep = new ManaSpendContext.CostShape(false, true);

            assertThat(ability.accepts(new ManaRestriction.XCosts())).isFalse();
            assertThat(ability.withCost(withX).accepts(new ManaRestriction.XCosts())).isTrue();
            assertThat(ability.withCost(withX).accepts(new ManaRestriction.CumulativeUpkeepCosts())).isFalse();
            assertThat(ManaSpendContext.of(ManaSpendContext.Purpose.RESOLUTION_COST).withCost(upkeep)
                    .accepts(new ManaRestriction.CumulativeUpkeepCosts())).isTrue();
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
            assertThat(pool.getRestrictedMana(ManaRestriction.KickedCosts.class::isInstance, ManaColor.GREEN)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.KickedOrInstantSorceryCosts.class::isInstance)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.XCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(4);
            assertThat(pool.getRestrictedMana(ManaRestriction.XSpellCosts.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.ColoredCosts.class::isInstance, ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.getTotalAllMana()).isEqualTo(10);

            ManaPool copy = pool.copy();
            pool.clear();

            assertThat(copy.getRestrictedMana(ManaRestriction.XCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(4);
            assertThat(copy.getRestrictedManaTotal(ManaRestriction.KickedCosts.class::isInstance)).isEqualTo(2);
        }

        @Test
        @DisplayName("Spell-only mana can't pay a special action, while mana barred from spells can")
        void specialActionSpendsOnlyManaItAccepts() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);

            assertThat(new ManaCost("{1}").canPayForSpecialAction(pool, ManaSpendContext.NONE)).isFalse();

            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaCost("{1}").payForSpecialAction(pool, ManaSpendContext.NONE);

            assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.SpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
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
            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.FaceDownSpellsOrTurnFaceUp || r instanceof ManaRestriction.FaceDownSpellsOrTurnCreaturesFaceUp, ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.FaceDownSpellsOrTurnFaceUp || r instanceof ManaRestriction.FaceDownSpellsOrTurnCreaturesFaceUp, ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.EnchantmentOrRoomUnlockOrTurnFaceUp.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.RoomSpellsOrUnlocks.class::isInstance, ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.TurnPermanentsFaceUp.class::isInstance)).isEqualTo(2);
            assertThat(pool.getTotalAllMana()).isEqualTo(7);
            assertThat(pool.copy().getRestrictedManaTotal(ManaRestriction.RoomSpellsOrUnlocks.class::isInstance)).isEqualTo(2);
        }

        @Test
        @DisplayName("A special action spends face-up-only mana only when its payment accepts turning face up")
        void faceUpManaNeedsTheTurnFaceUpPayment() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.TurnPermanentsFaceUp().applyTo(pool, ManaColor.GREEN, 2);

            assertThat(new ManaCost("{2}").canPayForSpecialAction(pool, ManaSpendContext.NONE)).isFalse();

            new ManaCost("{1}{G}").payForSpecialAction(pool,
                    ManaSpendContext.of(ManaSpendContext.Purpose.SPECIAL_ACTION)
                            .acceptingRestrictions(Set.of(new ManaRestriction.TurnPermanentsFaceUp())));

            assertThat(pool.getRestrictedManaTotal(ManaRestriction.TurnPermanentsFaceUp.class::isInstance)).isZero();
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
            assertThat(pool.getRestrictedMana(ManaRestriction.MonocoloredSpells.class::isInstance, ManaColor.RED)).isEqualTo(2);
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

            assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.ForetellOrInstantSorcery.class::isInstance, ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.CREATURE, CardType.ARTIFACT))::equals, ManaColor.RED)).isEqualTo(4);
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

            assertThat(pool.getRestrictedMana(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance, ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.FlashbackSpellsFromGraveyard.class::isInstance)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.GraveyardSpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.NonHandSpells || r instanceof ManaRestriction.NonHandSpellsOnly, ManaColor.WHITE)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(r -> r instanceof ManaRestriction.NonHandSpells || r instanceof ManaRestriction.NonHandSpellsOnly)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.NonOwnedSpells.class::isInstance)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.NonStartingDeckSpells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.ExiledSpells.class::isInstance)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(new ManaRestriction.ExiledCardSpell(exiledCard)::equals, ManaColor.BLUE))
                    .isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.DisturbOrInstantSorcery.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.BLUE)).isZero();
        }

        @Test
        @DisplayName("A copy keeps cast-zone mana units independent of the original")
        void copyKeepsCastZoneMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.GraveyardSpells().applyTo(pool, ManaColor.RED, 2);

            ManaPool copy = pool.copy();
            new ManaRestriction.GraveyardSpells().applyTo(copy, ManaColor.RED, 1);

            assertThat(pool.getRestrictedMana(ManaRestriction.GraveyardSpells.class::isInstance, ManaColor.RED)).isEqualTo(2);
            assertThat(copy.getRestrictedMana(ManaRestriction.GraveyardSpells.class::isInstance, ManaColor.RED)).isEqualTo(3);
        }

        @Test
        @DisplayName("A copy keeps creature-spell mana with the creature provenance of its source")
        void copyKeepsCreatureSpellManaProvenance() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.CreatureSpells().applyTo(pool, ManaColor.GREEN, 2,
                    ManaProvenance.of(ManaSourceTrait.CREATURE));

            ManaPool copy = pool.copy();

            assertThat(copy.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isEqualTo(2);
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
            new ManaRestriction.SubtypeSpellsOrAbilities(Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD), false).applyTo(pool, ManaColor.BLUE, 1);

            ManaPool copy = pool.copy();

            assertThat(copy.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.WIZARD), ManaColor.BLUE))
                    .isEqualTo(1);
            assertThat(copy.getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.ROGUE))).isEqualTo(1);
            assertThat(copy.getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellsOrAbilities m && m.subtypes().contains(CardSubtype.GOBLIN))).isZero();
            assertThat(copy.get(ManaColor.BLUE)).isZero();
        }

        @Test
        @DisplayName("Colorless Eldrazi mana and Equipment mana each keep their own restriction")
        void colorlessSubtypeAndEquipmentManaKeepTheirRestrictions() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.ColorlessSubtypeSpellsOrAbilities(CardSubtype.ELDRAZI)
                    .applyTo(pool, ManaColor.COLORLESS, 2);
            new ManaRestriction.EquipmentSpellsOrEquipAbilities().applyTo(pool, ManaColor.WHITE, 1);

            assertThat(pool.getRestrictedMana(new ManaRestriction.ColorlessSubtypeSpellsOrAbilities(CardSubtype.ELDRAZI)::equals, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.EquipmentSpellsOrEquipAbilities.class::isInstance))
                    .isEqualTo(1);
            assertThat(pool.getRestrictedManaTotal(ManaRestriction.SubtypeSpellsOrAbilities.class::isInstance)).isZero();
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
            assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeOrLegendaryCreatureSpells(CardSubtype.ELF)::equals, ManaColor.GREEN))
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
            new ManaRestriction.SubtypeSpellOnly(Set.of(CardSubtype.AURA, CardSubtype.EQUIPMENT)).applyTo(pool, ManaColor.WHITE, 2);

            assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.EQUIPMENT), ManaColor.WHITE))
                    .isEqualTo(2);
            assertThat(pool.getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.VEHICLE))).isZero();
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

            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpells.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpellsOnly.class::isInstance, ManaColor.COLORLESS)).isEqualTo(3);
            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactAbilities.class::isInstance, ManaColor.BLUE)).isEqualTo(2);
            assertThat(pool.getRestrictedMana(ManaRestriction.ArtifactSpellsOrAbilities.class::isInstance, ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.MYR)::equals, ManaColor.COLORLESS)).isEqualTo(2);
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
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Karn's Powerstone mana lasts until end of turn, a Powerstone token's until the step ends")
        void persistentPowerstoneManaLastsTheTurn() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 2);

            pool.drainNonPersistent(Set.of());

            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(ManaPools.count(pool, unit -> unit.color() == ManaColor.COLORLESS
                    && unit.expiry() == ManaExpiry.END_OF_TURN
                    && unit.restriction() instanceof ManaRestriction.NonartifactSpellsProhibited)).isEqualTo(2);

            pool.clearPersistentMana();
            pool.drainNonPersistent(Set.of());

            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
        }

        @Test
        @DisplayName("A payment spends the Powerstone mana that drains sooner and keeps Karn's")
        void paymentKeepsPersistentPowerstoneMana() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);

            new ManaCost("{1}").pay(pool, ManaSpendContext.of(ManaSpendContext.Purpose.ABILITY), 0);

            assertThat(ManaPools.count(pool, unit -> unit.color() == ManaColor.COLORLESS
                    && unit.expiry() == ManaExpiry.END_OF_TURN
                    && unit.restriction() instanceof ManaRestriction.NonartifactSpellsProhibited)).isEqualTo(1);
            assertThat(pool.getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isEqualTo(1);
        }

        @Test
        @DisplayName("A copy and a merge keep the restriction and the expiry")
        void copyAndMergeKeepRestrictionAndExpiry() {
            ManaPool pool = new ManaPool();
            new ManaRestriction.Powerstone(true).applyTo(pool, ManaColor.COLORLESS, 1);
            new ManaRestriction.ArtifactSpells(true).applyTo(pool, ManaColor.BLUE, 1);

            ManaPool copy = pool.copy();
            ManaPool merged = new ManaPool();
            merged.addManaFrom(pool);

            for (ManaPool result : List.of(copy, merged)) {
                assertThat(ManaPools.count(result, unit -> unit.color() == ManaColor.COLORLESS
                        && unit.expiry() == ManaExpiry.END_OF_TURN
                        && unit.restriction() instanceof ManaRestriction.NonartifactSpellsProhibited)).isEqualTo(1);
                assertThat(result.getRestrictedMana(ManaRestriction.ArtifactSpells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
                assertThat(result.getUnitRestrictions()).contains(new ManaRestriction.ArtifactSpells(true));
            }
        }
    }
}
