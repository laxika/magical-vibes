package com.github.laxika.magicalvibes.cards.a;

import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.f.FlowState;
import com.github.laxika.magicalvibes.cards.e.EmeritusOfConflictLightningBolt;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SkycoachWaypoint;
import com.github.laxika.magicalvibes.cards.s.SpectacleSummit;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbstractPaintmage.class, Shock.class, FlowState.class, SpectacleSummit.class, SkycoachWaypoint.class,
        EmeritusOfConflictLightningBolt.class})
class AbstractPaintmageTest extends BaseCardTest {

    @Test
    @DisplayName("Precombat main trigger adds one instant/sorcery-only blue and red mana")
    void precombatMainTriggerAddsRestrictedMana() {
        addReadyPaintmage(player1);

        advanceToPrecombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);

        harness.passBothPriorities();

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(0);
        assertThat(pool.get(ManaColor.RED)).isEqualTo(0);
    }

    @Test
    @DisplayName("Restricted mana can pay for an instant spell")
    void restrictedManaPaysForInstant() {
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Shock()));
        harness.castInstant(player1, 0, findPermanent(player1, "Abstract Paintmage").getId());
        harness.passBothPriorities();

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(0);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Restricted mana cannot pay for a creature spell")
    void restrictedManaCannotPayForCreature() {
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setHand(player1, List.of(new AbstractPaintmage()));
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger on opponent's precombat main phase")
    void doesNotTriggerOnOpponentsTurn() {
        addReadyPaintmage(player1);

        advanceToPrecombatMain(player2);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Triggers again on a later turn")
    void triggersOnLaterTurn() {
        harness.setLibrary(player1, List.of(new AbstractPaintmage()));
        harness.setLibrary(player2, List.of(new AbstractPaintmage()));
        harness.setHand(player2, List.of());
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntilWithNoAttackers(player1, TurnStep.PRECOMBAT_MAIN);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Both colors of restricted mana can pay for a sorcery's colored and generic costs")
    void restrictedManaPaysForSorcery() {
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new FlowState()));
        harness.castSorcery(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isZero();
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("The trigger still adds mana after its source leaves the battlefield")
    void triggerResolvesAfterSourceDies() {
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, findPermanent(player1, "Abstract Paintmage").getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Abstract Paintmage");
        harness.passBothPriorities();

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player2.getId()).getRestrictedManaTotal(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals)).isZero();
    }

    @Test
    @DisplayName("Unspent mana empties at the end of the main phase and no mana is added in the second main phase")
    void manaEmptiesAndDoesNotTriggerInSecondMainPhase() {
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();

        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals)).isZero();
        harness.passUntilWithNoAttackers(player1, TurnStep.POSTCOMBAT_MAIN);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals)).isZero();
    }

    @Test
    @DisplayName("Restricted mana cannot pay for an activated ability")
    void restrictedManaCannotPayForActivatedAbility() {
        addReadyPaintmage(player1);
        Permanent summit = harness.addToBattlefieldAndReturn(player1, new SpectacleSummit());
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 2, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(summit.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals)).isEqualTo(2);
    }

    @Test
    @DisplayName("Restricted mana can pay for the instant prepare spell of a creature card")
    void restrictedManaPaysForPrepareSpell() {
        addReadyPaintmage(player1);
        harness.addToBattlefield(player1, new SkycoachWaypoint());
        Permanent emeritus = harness.addToBattlefieldAndReturn(player1, new EmeritusOfConflictLightningBolt());
        advanceToPrecombatMain(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 1, 1, null, emeritus.getId());
        harness.passBothPriorities();
        assertThat(emeritus.isPrepared()).isTrue();

        harness.castFromExile(player1, emeritus.getPreparedSpellCardId(), player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isZero();
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two Abstract Paintmages trigger separately and each adds blue and red mana")
    void twoPaintmagesEachAddMana() {
        addReadyPaintmage(player1);
        addReadyPaintmage(player1);
        advanceToPrecombatMain(player1);
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.passBothPriorities();

        var pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.BLUE)).isEqualTo(2);
        assertThat(pool.getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(2);
    }

    private void addReadyPaintmage(com.github.laxika.magicalvibes.model.Player player) {
        harness.addToBattlefield(player, new AbstractPaintmage());
    }

    private void advanceToPrecombatMain(com.github.laxika.magicalvibes.model.Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
