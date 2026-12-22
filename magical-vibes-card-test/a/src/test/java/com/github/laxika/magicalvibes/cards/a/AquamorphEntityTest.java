package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Backslide;
import com.github.laxika.magicalvibes.cards.b.BreakOpen;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.s.Shapesharer;
import com.github.laxika.magicalvibes.cards.v.VesuvanShapeshifter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AquamorphEntity.class, Shapesharer.class, Backslide.class, BreakOpen.class, Humility.class,
        VesuvanShapeshifter.class})
class AquamorphEntityTest extends BaseCardTest {

    private Permanent castEntity(Player player, String form) {
        harness.forceActivePlayer(player);
        harness.castFromHand(player, new AquamorphEntity(), "{2}{U}{U}");
        harness.passBothPriorities();
        harness.handleListChoice(player, form);
        return findPermanent(player, "Aquamorph Entity");
    }

    private void castAndResolveOn(Permanent target, Card instant, ManaColor color) {
        harness.setHand(player1, List.of(instant));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, color, 1);
        harness.ensurePriority(player1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void assertSize(Permanent permanent, int power, int toughness) {
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(power);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(toughness);
    }

    @Test
    @DisplayName("When an opponent's spell turns it face up, its controller chooses its size")
    void controllerChoosesWhenOpponentTurnsItFaceUp() {
        Permanent entity = faceDown(player2, new AquamorphEntity());

        castAndResolveOn(entity, new BreakOpen(), ManaColor.RED);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, "1/5");

        assertThat(entity.isFaceDown()).isFalse();
        assertSize(entity, 1, 5);
        harness.assertOnBattlefield(player2, "Aquamorph Entity");
        harness.assertInGraveyard(player1, "Break Open");
    }

    @Test
    @DisplayName("Turned face up while Humility removes its abilities, it offers no choice of size")
    void turnedFaceUpUnderHumilityMakesNoChoice() {
        Permanent entity = faceDown(player2, new AquamorphEntity());
        harness.addToBattlefield(player1, new Humility());

        castAndResolveOn(entity, new BreakOpen(), ManaColor.RED);

        assertThat(entity.isFaceDown()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertSize(entity, 1, 1);
    }

    @Test
    @DisplayName("Turned face down and face up again, it gets a new choice of size")
    void choosesAgainAfterBeingTurnedFaceDown() {
        Permanent entity = castEntity(player1, "5/1");

        castAndResolveOn(entity, new Backslide(), ManaColor.BLUE);
        assertThat(entity.isFaceDown()).isTrue();
        assertSize(entity, 2, 2);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(entity));
        harness.handleListChoice(player1, "1/5");

        assertThat(entity.isFaceDown()).isFalse();
        assertSize(entity, 1, 5);
    }

    @Test
    @DisplayName("A creature entering as a copy of it gets its own controller's choice of size")
    void creatureEnteringAsCopyMakesItsOwnChoice() {
        Permanent entity = castEntity(player2, "5/1");
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new VesuvanShapeshifter(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, entity.getId());
        harness.handleListChoice(player1, "1/5");

        assertSize(findPermanent(player1, "Aquamorph Entity"), 1, 5);
        assertSize(entity, 5, 1);
    }

    @Test
    @DisplayName("Vesuvan Shapeshifter turned face up as a copy of it gets its own controller's choice of size")
    void shapeshifterTurnedFaceUpAsCopyMakesItsOwnChoice() {
        Permanent entity = castEntity(player2, "5/1");
        harness.forceActivePlayer(player1);
        Permanent shapeshifter = faceDown(player1, new VesuvanShapeshifter());

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, entity.getId());
        harness.handleListChoice(player1, "1/5");

        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Aquamorph Entity");
        assertSize(shapeshifter, 1, 5);
        assertSize(entity, 5, 1);
    }

    @Test
    @DisplayName("It has its chosen size again when a temporary copy effect on it ends")
    void chosenSizeReturnsWhenCopyEffectEnds() {
        Permanent entity = castEntity(player1, "5/1");
        Permanent shapesharer = harness.addToBattlefieldAndReturn(player1, new Shapesharer());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.ensurePriority(player1);
        harness.activateAbilityWithMultiTargets(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(shapesharer), 0,
                List.of(entity.getId(), shapesharer.getId()));
        harness.passBothPriorities();
        assertSize(entity, 1, 1);

        harness.setHand(player2, List.of());
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        harness.passUntilWithNoAttackers(player1, TurnStep.UPKEEP);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(entity.getCard().getName()).isEqualTo("Aquamorph Entity");
        assertSize(entity, 5, 1);
    }

    @Test
    @DisplayName("As it enters, its controller may choose 5/1")
    void choosesFiveOneAsItEnters() {
        harness.setHand(player1, List.of(new AquamorphEntity()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("5/1", "1/5");
        harness.handleListChoice(player1, "5/1");

        Permanent entity = findPermanent(player1, "Aquamorph Entity");
        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(1);
    }

    @Test
    @DisplayName("Its controller may choose 1/5 as it's turned face up for its morph cost")
    void choosesOneFiveWhenTurnedFaceUp() {
        harness.setHand(player1, List.of(new AquamorphEntity()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent entity = findPermanent(player1, "Aquamorph Entity");
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(entity));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("5/1", "1/5");
        harness.handleListChoice(player1, "1/5");

        assertThat(entity.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(5);
    }

    @Test
    @DisplayName("As it enters, its controller may choose 1/5")
    void choosesOneFiveAsItEnters() {
        harness.setHand(player1, List.of(new AquamorphEntity()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "1/5");

        Permanent entity = findPermanent(player1, "Aquamorph Entity");
        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Aquamorph Entity");
        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(5);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("It enters face down as a 2/2 without a choice and may become 5/1 as it's turned face up")
    void entersFaceDownWithoutChoosingAndChoosesFiveOneWhenTurnedFaceUp() {
        harness.setHand(player1, List.of(new AquamorphEntity()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent entity = findPermanent(player1, "Aquamorph Entity");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(entity.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(2);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.ensurePriority(player1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(entity));
        harness.handleListChoice(player1, "5/1");

        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Aquamorph Entity");
        assertThat(entity.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature already on the battlefield that becomes a copy of it has its chosen size")
    void existingCreatureCopiesTheChosenFormWithoutAnotherChoice() {
        harness.setHand(player1, List.of(new AquamorphEntity()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "5/1");
        Permanent entity = findPermanent(player1, "Aquamorph Entity");
        Permanent shapesharer = harness.addToBattlefieldAndReturn(player1, new Shapesharer());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.ensurePriority(player1);
        harness.activateAbilityWithMultiTargets(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(shapesharer), 0,
                List.of(shapesharer.getId(), entity.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(shapesharer);
        assertThat(gqs.getEffectivePower(gd, shapesharer)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, shapesharer)).isEqualTo(1);
    }

    @Test
    @DisplayName("Becoming a copy of another creature replaces its chosen size")
    void copyingAnotherCreatureReplacesTheChosenForm() {
        harness.setHand(player1, List.of(new AquamorphEntity()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "5/1");
        Permanent entity = findPermanent(player1, "Aquamorph Entity");
        Permanent shapesharer = harness.addToBattlefieldAndReturn(player1, new Shapesharer());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.ensurePriority(player1);
        harness.activateAbilityWithMultiTargets(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(shapesharer), 0,
                List.of(entity.getId(), shapesharer.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, entity)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, entity)).isEqualTo(1);
    }
}
