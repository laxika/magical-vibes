package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.c.CarnageTyrant;
import com.github.laxika.magicalvibes.cards.d.DjinnOfFoolsFall;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.z.ZoeticCavern;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbsorbEnergy.class, GrizzlyBears.class, AirElemental.class, Divination.class})
class AbsorbEnergyTest extends BaseCardTest {

    @Test
    @CardUsed(CarnageTyrant.class)
    @DisplayName("A spell that can't be countered still makes the matching cards in hand cheaper")
    void uncounterableSpellStillReducesMatchingCards() {
        CarnageTyrant target = new CarnageTyrant();
        AirElemental matchingCard = new AirElemental();
        Divination otherCard = new Divination();
        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.setHand(player2, List.of(new AbsorbEnergy(), matchingCard, otherCard));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, target.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(target.getId()));
        assertThat(gd.perpetual(matchingCard.getId()).genericCostIncrease()).isEqualTo(-1);
        assertThat(gd.perpetual(otherCard.getId()).genericCostIncrease()).isZero();
    }

    @Test
    @CardUsed(DjinnOfFoolsFall.class)
    @DisplayName("The perpetual discount doesn't reduce a card's plot cost, because plotting isn't casting")
    void discountDoesNotReducePlotCost() {
        GrizzlyBears target = new GrizzlyBears();
        DjinnOfFoolsFall djinn = new DjinnOfFoolsFall();
        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new AbsorbEnergy(), djinn));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, target.getId());
        assertThat(gd.perpetual(djinn.getId()).genericCostIncrease()).isEqualTo(-1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.plot(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.plot(player2, 0);
        assertThat(gd.plottedCardIds).contains(djinn.getId());
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({Ornithopter.class, RodOfRuin.class})
    @DisplayName("Countering an artifact creature spell discounts artifact cards and creature cards once each")
    void multipleTypeSpellReducesCardsSharingAnyOfItsTypes() {
        Ornithopter target = new Ornithopter();
        RodOfRuin artifactCard = new RodOfRuin();
        AirElemental creatureCard = new AirElemental();
        Ornithopter bothTypesCard = new Ornithopter();
        Divination otherCard = new Divination();
        harness.setHand(player1, List.of(target));
        harness.setHand(player2, List.of(new AbsorbEnergy(), artifactCard, creatureCard, bothTypesCard, otherCard));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, target.getId());

        harness.assertInGraveyard(player1, "Ornithopter");
        assertThat(gd.perpetual(artifactCard.getId()).genericCostIncrease()).isEqualTo(-1);
        assertThat(gd.perpetual(creatureCard.getId()).genericCostIncrease()).isEqualTo(-1);
        assertThat(gd.perpetual(bothTypesCard.getId()).genericCostIncrease()).isEqualTo(-1);
        assertThat(gd.perpetual(otherCard.getId()).genericCostIncrease()).isZero();
    }

    @Test
    @DisplayName("A creature card in hand can be cast for {1} less after a creature spell is countered")
    void perpetuallyReducesMatchingCreatureCardsInHand() {
        GrizzlyBears target = new GrizzlyBears();
        AirElemental matchingCard = new AirElemental();

        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.setHand(player2, List.of(new AbsorbEnergy(), matchingCard));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, target.getId());

        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castCreature(player2, 0);
    }

    @Test
    @DisplayName("A card that shares no card type with the countered spell keeps its full cost")
    void doesNotReduceCardsWithoutASharedCardType() {
        GrizzlyBears target = new GrizzlyBears();

        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.setHand(player2, List.of(new AbsorbEnergy(), new Divination()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, target.getId());

        harness.forceActivePlayer(player2);
        harness.forceStep(harness.getGameData().currentStep);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castSorcery(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Counters the spell and discounts every matching card in its controller's hand, not the opponent's")
    void countersTheSpellAndReducesEveryMatchingCardInItsControllersHand() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setHand(player1, List.of(target, new AirElemental()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new AbsorbEnergy(), new AirElemental(), new AirElemental()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");

        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        assertThat(countPermanents(player2, "Air Elemental")).isEqualTo(2);
    }

    @Test
    @DisplayName("Gives no discount when its target has already left the stack")
    void doesNotApplyASecondReductionWhenTargetHasAlreadyBeenCountered() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new AbsorbEnergy(), new AbsorbEnergy(), new AirElemental()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.castInstant(player2, 0, target.getId());
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);
    }

    @Test
    @DisplayName("The discount doesn't reduce colored mana requirements")
    void reductionDoesNotPayColoredManaRequirements() {
        GrizzlyBears target = new GrizzlyBears();
        harness.setHand(player1, List.of(target));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new AbsorbEnergy(), new AirElemental()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, target.getId());

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castCreature(player2, 0);
    }

    @Test
    @DisplayName("Discounts from two resolutions add up")
    void reductionsFromSeparateResolutionsAccumulate() {
        GrizzlyBears firstTarget = new GrizzlyBears();
        GrizzlyBears secondTarget = new GrizzlyBears();
        harness.setHand(player1, List.of(firstTarget, secondTarget));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.setHand(player2, List.of(new AbsorbEnergy(), new AbsorbEnergy(), new AirElemental()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, firstTarget.getId());
        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, secondTarget.getId());

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);
    }

    @Test
    @DisplayName("Countering an instant discounts another Absorb Energy in hand")
    void counteringAnInstantReducesMatchingInstants() {
        AbsorbEnergy target = new AbsorbEnergy();
        Divination originalSpell = new Divination();
        harness.setHand(player1, List.of(originalSpell, target));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.setHand(player2, List.of(new AbsorbEnergy(), new AbsorbEnergy()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0);
        harness.castInstant(player1, 0, originalSpell.getId());
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.assertInGraveyard(player1, "Absorb Energy");

        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, originalSpell.getId());
        harness.assertInGraveyard(player1, "Divination");
    }

    @Test
    @CardUsed({ZoeticCavern.class, Forest.class})
    @DisplayName("A face-down spell is only a creature spell: creature cards in hand get cheaper, not cards of its hidden types")
    void faceDownSpellSharesOnlyTheCreatureType() {
        Card hidden = new ZoeticCavern();
        StackEntry faceDown = new StackEntry(StackEntryType.CREATURE_SPELL, hidden, player1.getId(),
                "Face-down spell", List.of());
        faceDown.setCastFaceDown(true);
        gd.stack.add(faceDown);
        AirElemental creatureCard = new AirElemental();
        Forest landCard = new Forest();
        harness.setHand(player2, List.of(new AbsorbEnergy(), creatureCard, landCard));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, faceDown.getTargetableId());

        assertThat(gd.perpetual(creatureCard.getId()).genericCostIncrease()).isEqualTo(-1);
        assertThat(gd.perpetual(landCard.getId()).genericCostIncrease()).isZero();
    }
}
