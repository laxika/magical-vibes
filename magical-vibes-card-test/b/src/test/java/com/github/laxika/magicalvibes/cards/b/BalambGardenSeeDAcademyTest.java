package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AdventurersInn;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalambGardenSeeDAcademy.class, BalambGardenAirborne.class, AdventurersInn.class, Forest.class,
        GrizzlyBears.class})
class BalambGardenSeeDAcademyTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped and can add blue mana once untapped")
    void entersTappedAndAddsEitherGreenOrBlueMana() {
        harness.setHand(player1, List.of(new BalambGardenSeeDAcademy()));

        harness.playLand(player1, 0);
        Permanent garden = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(garden.isTapped()).isTrue();

        garden.untap();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(mana.get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("One other Town you control reduces the transform cost by {1}")
    void transformsWithOneOtherTownReducingTheGenericCost() {
        Permanent garden = addReadyGarden();
        harness.addToBattlefield(player1, new AdventurersInn());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(garden.isTransformed()).isTrue();
        assertThat(garden.getCard()).isInstanceOf(BalambGardenAirborne.class);
    }

    @Test
    @DisplayName("The crewed Vehicle can attack and draws a card when it does")
    void crewingTheBackFaceLetsItAttackAndDraw() {
        Permanent garden = addTransformedGarden();
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setSummoningSick(false);
        Forest cardToDraw = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(cardToDraw));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(bear.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).contains(cardToDraw);
    }

    @Test
    @DisplayName("The mana ability can add green mana")
    void canChooseGreenMana() {
        Permanent garden = addReadyGarden();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "GREEN");

        assertThat(garden.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Neither the land itself nor an opponent's Town reduces the transform cost")
    void sourceAndOpposingTownsDoNotReduceTheCost() {
        Permanent garden = addReadyGarden();
        harness.addToBattlefield(player2, new BalambGardenSeeDAcademy());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(garden.isTapped()).isFalse();
        assertThat(garden.isTransformed()).isFalse();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(garden.isTapped()).isTrue();
        assertThat(garden.isTransformed()).isFalse();
        harness.passBothPriorities();

        assertThat(garden.isTransformed()).isTrue();
        assertThat(garden.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, garden)).isFalse();
    }

    @Test
    @DisplayName("More than five other Towns still leave {G}{U} to pay")
    void extraTownsCannotReduceTheColoredManaRequirement() {
        Permanent garden = addReadyGarden();
        for (int i = 0; i < 6; i++) {
            harness.addToBattlefield(player1, new BalambGardenSeeDAcademy());
        }
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(garden.isTapped()).isFalse();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(garden.isTransformed()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("A summoning sick creature can crew the Vehicle")
    void summoningSickCreatureCanCrewTheBackFace() {
        Permanent garden = addTransformedGarden();
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setSummoningSick(true);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(bear.isTapped()).isTrue();
        assertThat(garden.isTapped()).isFalse();
        assertThat(gqs.isCreature(gd, garden)).isTrue();
    }

    @Test
    @DisplayName("A second transform activation does nothing once the first one has transformed the land")
    void secondActivationDoesNotTransformItBack() {
        Permanent garden = addReadyGarden();
        addTransformMana(5);
        harness.activateAbility(player1, 0, 1, null, null);
        garden.untap();
        addTransformMana(5);
        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(garden.isTransformed()).isTrue();

        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(garden.isTransformed()).isTrue();
        assertThat(garden.getCard()).isInstanceOf(BalambGardenAirborne.class);
    }

    @Test
    @DisplayName("Transforming a second Garden applies the legend rule to the two Vehicles")
    void transformingASecondGardenAppliesTheLegendRule() {
        Permanent garden = addReadyGarden();
        Permanent airborne = addTransformedGarden();
        addTransformMana(5);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.permanentChoiceContext()).isInstanceOf(PermanentChoiceContext.LegendRule.class);
        harness.handlePermanentChosen(player1, garden.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(garden);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(airborne.getOriginalCard());
    }

    private Permanent addReadyGarden() {
        Permanent garden = harness.addToBattlefieldAndReturn(player1, new BalambGardenSeeDAcademy());
        garden.setSummoningSick(false);
        return garden;
    }

    private Permanent addTransformedGarden() {
        BalambGardenSeeDAcademy card = new BalambGardenSeeDAcademy();
        Permanent garden = harness.addToBattlefieldAndReturn(player1, card);
        garden.setSummoningSick(false);
        garden.setCard(card.getBackFaceCard());
        garden.setTransformed(true);
        return garden;
    }

    private void addTransformMana(int generic) {
        harness.addMana(player1, ManaColor.COLORLESS, generic);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
    }
}
