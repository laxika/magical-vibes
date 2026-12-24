package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.HorrorOfTheDim;
import com.github.laxika.magicalvibes.cards.k.KnightOfGrace;
import com.github.laxika.magicalvibes.cards.m.MondoGecko;
import com.github.laxika.magicalvibes.cards.o.OdricLunarchMarshal;
import com.github.laxika.magicalvibes.cards.r.RangersGuile;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.cards.x.XathridSlyblade;
import com.github.laxika.magicalvibes.cards.z.ZooEscapees;
import com.github.laxika.magicalvibes.model.CardColor;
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

@CardUsed({ArchetypeOfEndurance.class, HorrorOfTheDim.class, XathridSlyblade.class, Asceticism.class,
        Shock.class, TurnToFrog.class, RangersGuile.class,
        MondoGecko.class, ZooEscapees.class, OdricLunarchMarshal.class, KnightOfGrace.class})
class ArchetypeOfEnduranceTest extends BaseCardTest {

    @Test
    @DisplayName("Gives your creatures hexproof and removes it from opposing creatures")
    void givesHexproofToOwnCreaturesAndRemovesItFromOpponents() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent ownCreature = addCreatureReady(player1, new HorrorOfTheDim());
        Permanent opposingCreature = addCreatureReady(player2, new XathridSlyblade());

        assertThat(gqs.hasKeyword(gd, archetype, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Prevents an opposing creature from gaining hexproof")
    void preventsOpposingCreatureFromGainingHexproof() {
        addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent opposingCreature = addCreatureReady(player2, new HorrorOfTheDim());
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("A prevented one-shot hexproof grant does not appear after the restriction leaves")
    void preventedGrantDoesNotAppearAfterRestrictionLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent opposingCreature = addCreatureReady(player2, new HorrorOfTheDim());
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Opposing Archetypes prevent both players' creatures from having hexproof")
    void opposingArchetypesPreventHexproofRegardlessOfEntryOrder() {
        Permanent firstArchetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        assertThat(gqs.hasKeyword(gd, firstArchetype, Keyword.HEXPROOF)).isTrue();

        Permanent secondArchetype = addCreatureReady(player2, new ArchetypeOfEndurance());

        assertThat(gqs.hasKeyword(gd, firstArchetype, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, secondArchetype, Keyword.HEXPROOF)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(firstArchetype);

        assertThat(gqs.hasKeyword(gd, secondArchetype, Keyword.HEXPROOF)).isTrue();
    }

    @Test
    @DisplayName("Printed hexproof returns and your granted hexproof ends when Archetype leaves")
    void printedHexproofReturnsWhenArchetypeLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent ownCreature = addCreatureReady(player1, new HorrorOfTheDim());
        Permanent opposingCreature = addCreatureReady(player2, new XathridSlyblade());

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isTrue();
    }

    @Test
    @DisplayName("You can target an opposing creature with printed hexproof")
    void canTargetOpposingCreatureWithPrintedHexproof() {
        addCreatureReady(player1, new ArchetypeOfEndurance());
        addCreatureReady(player2, new XathridSlyblade());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player2, "Xathrid Slyblade"));

        harness.assertInGraveyard(player2, "Xathrid Slyblade");
    }

    @Test
    @DisplayName("An opposing creature can be targeted despite its controller's Asceticism")
    void suppressesHexproofGrantedByAsceticism() {
        addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent opposingCreature = addCreatureReady(player2, new HorrorOfTheDim());
        harness.addToBattlefield(player2, new Asceticism());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, opposingCreature.getId());

        assertThat(opposingCreature.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("An opposing creature that loses all abilities still can't gain hexproof")
    void losingAllAbilitiesDoesNotLiftRestriction() {
        addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent opposingCreature = addCreatureReady(player2, new HorrorOfTheDim());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, opposingCreature.getId());

        harness.setHand(player2, List.of(new RangersGuile()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, opposingCreature.getId());

        assertThat(gqs.getEffectivePower(gd, opposingCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Hexproof gained before Archetype enters resumes when Archetype leaves")
    void previouslyGrantedHexproofReturnsWhenArchetypeLeaves() {
        Permanent opposingCreature = addCreatureReady(player2, new HorrorOfTheDim());
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isTrue();

        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.HEXPROOF)).isTrue();
    }

    @Test
    @DisplayName("Hexproof from a color that was prevented does not appear after the restriction leaves")
    void preventedHexproofFromColorDoesNotAppearLater() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent mondo = addCreatureReady(player2, new MondoGecko());

        giveMondoHexproofFromRed();
        assertThat(gqs.getEffectiveColors(gd, mondo)).containsExactly(CardColor.RED);
        assertThat(harness.opponentsInstantCanTarget(mondo, CardColor.RED)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(harness.opponentsInstantCanTarget(mondo, CardColor.RED)).isTrue();
    }

    @Test
    @DisplayName("Hexproof from a color gained earlier is suppressed and resumes when the restriction leaves")
    void earlierHexproofFromColorResumes() {
        Permanent mondo = addCreatureReady(player2, new MondoGecko());
        giveMondoHexproofFromRed();
        assertThat(harness.opponentsInstantCanTarget(mondo, CardColor.RED)).isFalse();

        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        assertThat(harness.opponentsInstantCanTarget(mondo, CardColor.RED)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);
        assertThat(harness.opponentsInstantCanTarget(mondo, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("A suppressed hexproof from black isn't shared with other creatures")
    void suppressedHexproofFromColorIsNotShared() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfEndurance());
        Permanent odric = addCreatureReady(player2, new OdricLunarchMarshal());
        Permanent knight = addCreatureReady(player2, new KnightOfGrace());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player2, TurnStep.BEGINNING_OF_COMBAT);
        harness.passBothPriorities();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(harness.opponentsInstantCanTarget(odric, CardColor.BLACK)).isTrue();
        assertThat(harness.opponentsInstantCanTarget(knight, CardColor.BLACK)).isFalse();
    }

    private void giveMondoHexproofFromRed() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ZooEscapees()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.handleCardChosen(player2, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player2, "RED");
    }
}
