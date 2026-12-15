package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.CaptainEberhart;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.t.Trinisphere;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Daze.class, AirElemental.class, Island.class, Mountain.class, DefenseGrid.class,
        CaptainEberhart.class, Trinisphere.class})
class DazeTest extends BaseCardTest {

    @Test
    @DisplayName("Counters a spell when cast for its mana cost")
    void countersSpellForManaCost() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.setHand(player2, List.of(new Daze()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elemental.getId());

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player2, "Daze");
    }

    @Test
    @DisplayName("Does not counter a spell when its controller pays {1}")
    void doesNotCounterWhenTargetControllerPays() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.setHand(player2, List.of(new Daze()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elemental.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotInGraveyard(player1, "Air Elemental");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Air Elemental");
        harness.assertInGraveyard(player2, "Daze");
    }

    @Test
    @DisplayName("Can be cast by returning an Island to its owner's hand")
    void countersSpellByReturningIsland() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);

        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player2, List.of(new Daze()));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstantWithAlternateCost(player2, 0, elemental.getId(), List.of(island.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player2, "Daze");
        harness.assertInHand(player2, "Island");
    }

    @Test
    @DisplayName("A cast request returning an Island for the alternative cost counters the target it names")
    void castRequestReturningIslandCountersItsTarget() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);

        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player2, List.of(new Daze()));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        new PlayCardRequestDispatchService(gs).dispatch(gd, player2, PlayCardRequest.forCard(0)
                .targetId(elemental.getId())
                .alternativeCostId(HandAlternativeCost.PRINTED_ID)
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(island.getId()))).build());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInHand(player2, "Island");
    }

    @Test
    @DisplayName("Alternate cost rejects a non-Island")
    void alternateCostRejectsNonIsland() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);

        Permanent mountain = harness.addToBattlefieldAndReturn(player2, new Mountain());
        harness.setHand(player2, List.of(new Daze()));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player2, 0, elemental.getId(), List.of(mountain.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Alternate cost rejects an Island controlled by an opponent")
    void alternateCostRejectsOpponentsIsland() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);

        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player2, List.of(new Daze()));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player2, 0, elemental.getId(), List.of(island.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A tapped Island can be returned and the cost is paid before resolution")
    void returnsTappedIslandBeforeResolution() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        island.tap();
        harness.setHand(player2, List.of(new Daze()));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstantWithAlternateCost(player2, 0, elemental.getId(), List.of(island.getId()));

        harness.assertInHand(player2, "Island");
        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertNotInGraveyard(player1, "Air Elemental");
        harness.assertNotInGraveyard(player2, "Daze");

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player2, "Daze");
    }

    @Test
    @DisplayName("The target's controller can decline payment even with mana available")
    void countersWhenPaymentIsDeclined() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.setHand(player2, List.of(new Daze()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, elemental.getId());
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player2, "Daze");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Daze can target its controller's own spell")
    void countersOwnSpell() {
        AirElemental elemental = new AirElemental();
        harness.setHand(player1, List.of(elemental, new Daze()));
        harness.addMana(player1, ManaColor.BLUE, 7);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player1, 0, elemental.getId());

        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player1, "Daze");
    }
    @Test
    @DisplayName("Returning an Island on an opponent's turn under Defense Grid still pays the {3} increase")
    void alternativeCostPaysDefenseGridIncrease() {
        AirElemental elemental = new AirElemental();
        harness.addToBattlefield(player1, new DefenseGrid());
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player2, List.of(new Daze()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player2, 0, elemental.getId(), List.of(island.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Island");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstantWithAlternateCost(player2, 0, elemental.getId(), List.of(island.getId()));

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInHand(player2, "Island");
    }

    @Test
    @DisplayName("Returning an Island for a Daze drawn this turn still pays Captain Eberhart's {1} increase")
    void alternativeCostPaysDrawnCardIncrease() {
        AirElemental elemental = new AirElemental();
        harness.addToBattlefield(player1, new CaptainEberhart());
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        Daze daze = new Daze();
        harness.setLibrary(player2, List.of(daze));
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));
        harness.setHand(player2, List.of(daze));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player2.getId()))
                .doesNotContain(0);
        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player2, 0, elemental.getId(), List.of(island.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Island");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player2.getId()))
                .contains(0);
        harness.castInstantWithAlternateCost(player2, 0, elemental.getId(), List.of(island.getId()));

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInHand(player2, "Island");
    }

    @Test
    @DisplayName("Returning an Island under an untapped Trinisphere costs {3}, its floor on a cost with no mana")
    void alternativeCostPaysTrinisphereFloor() {
        AirElemental elemental = new AirElemental();
        harness.addToBattlefield(player1, new Trinisphere());
        harness.setHand(player1, List.of(elemental));
        harness.addMana(player1, ManaColor.BLUE, 5);
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player2, List.of(new Daze()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player2, 0, elemental.getId(), List.of(island.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Island");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstantWithAlternateCost(player2, 0, elemental.getId(), List.of(island.getId()));

        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
        harness.assertInHand(player2, "Island");
    }
}
