package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.b.Backslide;
import com.github.laxika.magicalvibes.cards.b.BenalishCavalry;
import com.github.laxika.magicalvibes.cards.b.BreakOpen;
import com.github.laxika.magicalvibes.cards.f.FathomSeer;
import com.github.laxika.magicalvibes.cards.g.GlimpseTheUnthinkablePlaytest;
import com.github.laxika.magicalvibes.cards.h.HoodedHydra;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.Ixidron;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VesuvanShapeshifter.class, BenalishCavalry.class, FathomSeer.class, Island.class,
        HoodedHydra.class, Ixidron.class, GlimpseTheUnthinkablePlaytest.class, Backslide.class, BreakOpen.class, Humility.class})
class VesuvanShapeshifterTest extends BaseCardTest {

    @Test
    void entersAsCopyAndCanTurnFaceDownOnUpkeep() {
        Permanent cavalry = addCreatureReady(player2, new BenalishCavalry());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, cavalry.getId());

        Permanent shapeshifter = findPermanent(player1, "Benalish Cavalry");
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Benalish Cavalry");
        assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, shapeshifter)).isEqualTo(2);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(shapeshifter.isFaceDown()).isTrue();
    }

    @Test
    void decliningEnterCopyChoicePutsZeroToughnessShapeshifterIntoGraveyard() {
        addCreatureReady(player2, new BenalishCavalry());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Vesuvan Shapeshifter");
        harness.assertInGraveyard(player1, "Vesuvan Shapeshifter");
    }

    @Test
    void decliningUpkeepChoiceKeepsTheCopyFaceUp() {
        Permanent cavalry = addCreatureReady(player2, new BenalishCavalry());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, cavalry.getId());

        Permanent shapeshifter = findPermanent(player1, "Benalish Cavalry");
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Benalish Cavalry");
    }

    @Test
    void canCopyAgainAfterTurningFaceDown() {
        Permanent cavalry = addCreatureReady(player2, new BenalishCavalry());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, cavalry.getId());

        Permanent shapeshifter = findPermanent(player1, "Benalish Cavalry");
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(shapeshifter.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, cavalry.getId());

        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Benalish Cavalry");
    }

    @Test
    void copiesCreatureAsItIsTurnedFaceUpAndKeepsThatCreaturesTrigger() {
        Permanent firstIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent secondIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent fathomSeer = addCreatureReady(player2, new FathomSeer());
        Card firstDraw = new Island();
        Card secondDraw = new Island();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent shapeshifter = findPermanent(player1, "Vesuvan Shapeshifter");
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, fathomSeer.getId());
        harness.passBothPriorities();

        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Fathom Seer");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(firstIsland, secondIsland);
        assertThat(gd.playerHands.get(player1.getId())).contains(firstDraw, secondDraw);
    }

    @Test
    void decliningFaceUpCopyChoicePutsTheUncopiedShapeshifterIntoGraveyard() {
        addCreatureReady(player2, new BenalishCavalry());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent shapeshifter = findPermanent(player1, "Vesuvan Shapeshifter");
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, player1.getId());

        harness.assertNotOnBattlefield(player1, "Vesuvan Shapeshifter");
        harness.assertInGraveyard(player1, "Vesuvan Shapeshifter");
    }

    @Test
    void enteringCopyOfFaceDownCreatureUsesItsFaceDownCharacteristics() {
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new FathomSeer()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player2, 0);
        harness.passBothPriorities();
        Permanent seer = findPermanent(player2, "Fathom Seer");
        harness.forceActivePlayer(player1);

        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, seer.getId());

        Permanent shapeshifter = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, shapeshifter)).isEqualTo(2);
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(shapeshifter.isFaceDown()).isTrue();
    }

    @Test
    void faceUpCopyOfFaceDownCreatureDoesNotGainItsHiddenFaceUpTrigger() {
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new FathomSeer()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player2, 0);
        harness.passBothPriorities();
        Permanent seer = findPermanent(player2, "Fathom Seer");
        harness.forceActivePlayer(player1);
        Card firstDraw = new Island();
        Card secondDraw = new Island();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent shapeshifter = findPermanent(player1, "Vesuvan Shapeshifter");

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, seer.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(firstDraw, secondDraw);
        assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, shapeshifter)).isEqualTo(2);
    }

    @Test
    void copyingHydraWhileTurningFaceUpAppliesItsFaceUpReplacement() {
        Permanent hydra = addCreatureReady(player2, new HoodedHydra());
        hydra.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent shapeshifter = findPermanent(player1, "Vesuvan Shapeshifter");

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, hydra.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(shapeshifter);
        assertThat(shapeshifter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, shapeshifter)).isEqualTo(5);
    }

    @Test
    void ixidronEndsTheCopyAndRestoresTheShapeshiftersMorphAction() {
        Permanent cavalry = addCreatureReady(player2, new BenalishCavalry());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, cavalry.getId());
        Permanent shapeshifter = findPermanent(player1, "Benalish Cavalry");

        harness.setHand(player1, List.of(new Ixidron()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(shapeshifter.isFaceDown()).isTrue();
        Permanent seer = addCreatureReady(player2, new FathomSeer());
        Card firstDraw = new Island();
        Card secondDraw = new Island();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));
        harness.handlePermanentChosen(player1, seer.getId());
        harness.passBothPriorities();

        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Fathom Seer");
        assertThat(gd.playerHands.get(player1.getId())).contains(firstDraw, secondDraw);
    }

    @Test
    @DisplayName("As it's turned face up it doesn't offer a creature that can't be chosen")
    void faceUpCopyChoiceSkipsUnchoosableCreature() {
        Permanent cavalry = addCreatureReady(player2, new BenalishCavalry());
        Permanent glimpse = addCreatureReady(player2, new GlimpseTheUnthinkablePlaytest());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        Permanent shapeshifter = findPermanent(player1, "Vesuvan Shapeshifter");
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(shapeshifter));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(cavalry.getId()).doesNotContain(glimpse.getId());
    }

    @Test
    @DisplayName("Copying a morph creature, it has morph, so Backslide can turn it face down, which ends its copy")
    void backslideTargetsTheCopyAndEndsIt() {
        Permanent seer = addCreatureReady(player2, new FathomSeer());
        harness.setHand(player1, List.of(new VesuvanShapeshifter()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, seer.getId());
        Permanent shapeshifter = findPermanent(player1, "Fathom Seer");

        harness.setHand(player1, List.of(new Backslide()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, shapeshifter.getId());

        assertThat(shapeshifter.isFaceDown()).isTrue();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Vesuvan Shapeshifter");
    }

    @Test
    @DisplayName("Turned face up while Humility removes its abilities, it offers no creature to copy")
    void offersNoCopyUnderHumility() {
        addCreatureReady(player2, new BenalishCavalry());
        Permanent shapeshifter = faceDown(player2, new VesuvanShapeshifter());
        harness.addToBattlefield(player1, new Humility());
        harness.setHand(player1, List.of(new BreakOpen()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, shapeshifter.getId());

        assertThat(shapeshifter.isFaceDown()).isFalse();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(shapeshifter.getCard().getName()).isEqualTo("Vesuvan Shapeshifter");
        assertThat(gqs.getEffectivePower(gd, shapeshifter)).isEqualTo(1);
    }
}
