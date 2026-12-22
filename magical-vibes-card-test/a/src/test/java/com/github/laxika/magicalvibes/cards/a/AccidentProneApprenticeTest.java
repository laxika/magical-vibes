package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.p.PullFromEternity;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AccidentProneApprentice.class, AmphibianAccident.class, FountainOfYouth.class,
        GiantGrowth.class, GrizzlyBears.class, SerraAngel.class, Clone.class, PullFromEternity.class,
        Unsummon.class})
class AccidentProneApprenticeTest extends BaseCardTest {

    @Test
    @DisplayName("Amphibian Accident makes a creature a blue 1/1 Frog without abilities, then goes to exile")
    void adventureTurnsTargetIntoBlueOneOneFrogWithoutAbilities() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        AccidentProneApprentice card = new AccidentProneApprentice();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, angel.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectiveColors(gd, angel)).containsExactly(CardColor.BLUE);
        assertThat(gqs.effectiveCreatureSubtypes(gd, angel)).containsExactly(CardSubtype.FROG);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
    }

    @Test
    @DisplayName("The Frog transformation wears off at end of turn")
    void adventureTransformationWearsOffAtEndOfTurn() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        castAdventure(angel);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isTrue();
        assertThat(gqs.getEffectiveColors(gd, angel)).contains(CardColor.WHITE);
        assertThat(gd.floatingEffectsOnPermanent(angel.getId(), GrantSubtypeEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("Amphibian Accident can't target a noncreature permanent")
    void cannotAdventureTargetNoncreaturePermanent() {
        Permanent fountain = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new AccidentProneApprentice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, fountain.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Casting a noncreature spell boosts Apprentice on the battlefield")
    void noncreatureSpellPerpetuallyBoostsApprenticeOnTheBattlefield() {
        AccidentProneApprentice apprentice = new AccidentProneApprentice();
        Permanent permanent = harness.enterBattlefieldAndReturn(player1, apprentice);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting a creature spell doesn't boost Apprentice")
    void creatureSpellDoesNotTriggerThePerpetualBoost() {
        AccidentProneApprentice apprentice = new AccidentProneApprentice();
        Permanent permanent = harness.enterBattlefieldAndReturn(player1, apprentice);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting a noncreature spell boosts Apprentice on its Adventure, and it keeps the boost when cast")
    void noncreatureSpellPerpetuallyBoostsApprenticeWhileInExile() {
        AccidentProneApprentice apprentice = new AccidentProneApprentice();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(apprentice));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, apprentice.getId());
        harness.passBothPriorities();

        Permanent returned = gqs.findPermanentById(gd,
                harness.getPermanentId(player1, "Accident-Prone Apprentice"));
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent's noncreature spell doesn't boost Apprentice on the battlefield or in exile")
    void opponentsNoncreatureSpellDoesNotBoostBattlefieldOrExiledApprentice() {
        Permanent battlefieldApprentice = harness.enterBattlefieldAndReturn(player1,
                new AccidentProneApprentice());
        AccidentProneApprentice exiledApprentice = new AccidentProneApprentice();
        harness.setExile(player1, List.of(exiledApprentice));
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castInstant(player2, 0, battlefieldApprentice.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, battlefieldApprentice)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, battlefieldApprentice)).isEqualTo(4);

        gd.removeFromExile(exiledApprentice.getId());
        Permanent returned = harness.enterBattlefieldAndReturn(player1, exiledApprentice);
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(1);
    }

    @Test
    @DisplayName("An artifact spell boosts an Apprentice that was exiled without going on an Adventure")
    void artifactSpellBoostsApprenticeInExileWithoutAdventurePermission() {
        AccidentProneApprentice apprentice = new AccidentProneApprentice();
        harness.setExile(player1, List.of(apprentice));
        harness.setHand(player1, List.of(new FountainOfYouth()));

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        gd.removeFromExile(apprentice.getId());
        Permanent returned = harness.enterBattlefieldAndReturn(player1, apprentice);
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(2);
    }

    @Test
    @DisplayName("Casting Amphibian Accident doesn't boost the card being cast")
    void adventureDoesNotTriggerItsOwnAbilityFromHand() {
        AccidentProneApprentice apprentice = new AccidentProneApprentice();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(apprentice));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, apprentice.getId());
        harness.passBothPriorities();

        Permanent returned = gqs.findPermanentById(gd,
                harness.getPermanentId(player1, "Accident-Prone Apprentice"));
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting another Apprentice's Adventure boosts the Apprentice on the battlefield")
    void castingAnotherApprenticesAdventureTriggersBattlefieldApprentice() {
        Permanent apprentice = harness.enterBattlefieldAndReturn(player1,
                new AccidentProneApprentice());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castAdventure(target);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, apprentice)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, apprentice)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Amphibian Accident sets base power and toughness, so an earlier +3/+3 still applies")
    void adventurePreservesEarlierPowerToughnessBoosts() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        castAdventure(target);

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("The perpetual boost stays on the card after it returns to hand and is cast again")
    void perpetualBoostSurvivesReturningToHand() {
        AccidentProneApprentice card = new AccidentProneApprentice();
        Permanent apprentice = harness.enterBattlefieldAndReturn(player1, card);
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, apprentice.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent recast = findPermanent(player1, "Accident-Prone Apprentice");
        assertThat(gqs.getEffectivePower(gd, recast)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, recast)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature that copied Apprentice boosts itself and not the original")
    void copyBoostsItself() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new AccidentProneApprentice());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        Permanent copy = findPermanent(player1, "Accident-Prone Apprentice");

        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, original)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, original)).isEqualTo(1);
    }

    @Test
    @DisplayName("An Apprentice turned into a Frog keeps its perpetual boost but no longer triggers that turn")
    void adventureStopsApprenticeFromTriggering() {
        Permanent apprentice = harness.enterBattlefieldAndReturn(player1, new AccidentProneApprentice());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAdventure(apprentice);
        harness.passBothPriorities();
        assertThat(gqs.effectiveCreatureSubtypes(gd, apprentice)).containsExactly(CardSubtype.FROG);

        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, bears.getId());
        assertThat(gd.stack).filteredOn(entry -> entry.getEntryType().isAbility())
                .as("only the exiled Apprentice triggers").hasSize(1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, apprentice)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, apprentice)).isEqualTo(2);
    }

    @Test
    @DisplayName("The exile trigger doesn't boost the card if it left exile before the ability resolved")
    void exileTriggerDoesNothingAfterTheCardLeavesExile() {
        AccidentProneApprentice card = new AccidentProneApprentice();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setExile(player1, List.of(card));
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player2, List.of(new PullFromEternity()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.castInstant(player1, 0, bears.getId());
        assertThat(gd.stack).hasSize(2);
        harness.castInstant(player2, 0, card.getId());
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(card);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setGraveyard(player1, List.of());
        Permanent returned = harness.enterBattlefieldAndReturn(player1, card);
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(1);
    }

    private void castAdventure(Permanent target) {
        harness.setHand(player1, List.of(new AccidentProneApprentice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();
    }
}
