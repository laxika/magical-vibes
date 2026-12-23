package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.s.SongOfTheDryads;
import com.github.laxika.magicalvibes.cards.d.DressDown;
import com.github.laxika.magicalvibes.cards.a.ArtificialEvolution;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.c.Conspiracy;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Conspiracy.class, RoshanHiddenMagister.class, GrizzlyBears.class, Forest.class, ArtificialEvolution.class})
class RoshanHiddenMagisterTest extends BaseCardTest {

    @Test
    void grantsAssassinToOtherControlledCreaturesAndOwnedCreatureCardsOutsideBattlefield() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        GrizzlyBears handCreature = new GrizzlyBears();
        GrizzlyBears graveyardCreature = new GrizzlyBears();
        GrizzlyBears libraryCreature = new GrizzlyBears();
        GrizzlyBears exiledCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));
        harness.setGraveyard(player1, List.of(graveyardCreature));
        harness.setLibrary(player1, List.of(libraryCreature));
        harness.setExile(player1, List.of(exiledCreature));

        assertThat(gqs.hasEffectiveSubtype(gd, ownCreature, CardSubtype.ASSASSIN)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, opponentCreature, CardSubtype.ASSASSIN)).isFalse();
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(graveyardCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(libraryCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(exiledCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
    }

    @Test
    void givesMenaceOnlyToControlledFaceDownCreatures() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent faceDown = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        faceDown.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Permanent faceUp = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentFaceDown = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentFaceDown.setFaceDownAsCloaked();

        assertThat(gqs.hasKeyword(gd, faceDown, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, faceUp, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentFaceDown, Keyword.MENACE)).isFalse();
    }

    @Test
    void drawsAndLosesLifeWhenAControlledPermanentTurnsFaceUp() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent faceDown = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        faceDown.setFaceDownAsCloaked();
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));
        int lifeBefore = gd.getLife(player1.getId());

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, faceDown);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    void triggersWhenRoshanItselfTurnsFaceUp() {
        Permanent roshan = harness.addToBattlefieldAndReturn(player1, new RoshanHiddenMagister());
        roshan.setFaceDownAsCloaked();
        Forest drawn = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));
        harness.setLife(player1, 20);

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, roshan);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        harness.assertLife(player1, 19);
    }

    @Test
    void doesNotTriggerForAnOpponentsPermanent() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponent.setFaceDownAsCloaked();
        Forest undrawn = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(undrawn));
        harness.setLife(player1, 20);

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, opponent);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    void triggerResolvesAfterBothRoshanAndTheTurnedPermanentLeave() {
        Permanent roshan = addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent faceDown = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        faceDown.setFaceDownAsCloaked();
        Forest drawn = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));
        harness.setLife(player1, 20);

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, faceDown);
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, faceDown);
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, roshan);
        });
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        harness.assertLife(player1, 19);
    }

    @Test
    void faceDownRoshanDoesNotGrantTypesOrTriggerForOtherPermanents() {
        Permanent roshan = harness.addToBattlefieldAndReturn(player1, new RoshanHiddenMagister());
        roshan.setFaceDownAsCloaked();
        Permanent faceDown = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        faceDown.setFaceDownAsCloaked();
        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));

        assertThat(gqs.hasEffectiveSubtype(gd, faceDown, CardSubtype.ASSASSIN)).isFalse();
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isFalse();
        assertThat(gqs.hasKeyword(gd, faceDown, Keyword.MENACE)).isFalse();

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, faceDown);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    void grantsAssassinToCreatureSpellsAndPreservesTheirOtherTypes() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        GrizzlyBears spell = new GrizzlyBears();

        harness.castFromHand(player1, spell, "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.cardHasSubtype(spell, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(spell, CardSubtype.BEAR, gd, player1.getId())).isTrue();
        harness.passBothPriorities();
        Permanent resolved = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.hasEffectiveSubtype(gd, resolved, CardSubtype.ASSASSIN)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, resolved, CardSubtype.BEAR)).isTrue();
    }

    @Test
    void triggersWhenTheTurnedPermanentIsNotACreatureAfterTurningFaceUp() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent faceDownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        faceDownLand.setFaceDownAsCloaked();
        Forest drawn = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));
        harness.setLife(player1, 20);

        gs.turnPermanentFaceUpWithoutPayingManaCost(gd, faceDownLand);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("A later Conspiracy replaces the Assassin type Roshan gives a creature card in hand (CR 613.7)")
    void laterConspiracyReplacesTheAssassinType() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent conspiracy = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracy.setChosenSubtype(CardSubtype.ELF);
        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));

        assertThat(gqs.getCardSubtypes(handCreature, gd, player1.getId()))
                .contains(CardSubtype.ELF)
                .doesNotContain(CardSubtype.ASSASSIN, CardSubtype.BEAR);
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("A later Roshan adds Assassin to a creature card Conspiracy already made the chosen type")
    void laterRoshanAddsAssassinOverConspiracy() {
        Permanent conspiracy = harness.addToBattlefieldAndReturn(player1, new Conspiracy());
        conspiracy.setChosenSubtype(CardSubtype.ELF);
        addCreatureReady(player1, new RoshanHiddenMagister());
        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));

        assertThat(gqs.getCardSubtypes(handCreature, gd, player1.getId()))
                .contains(CardSubtype.ELF, CardSubtype.ASSASSIN)
                .doesNotContain(CardSubtype.BEAR);
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("An opponent's creature cards don't become Assassins")
    void opponentCreatureCardsAreNotAssassins() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        GrizzlyBears opponentCard = new GrizzlyBears();
        harness.setHand(player2, List.of(opponentCard));

        assertThat(gqs.cardHasSubtype(opponentCard, CardSubtype.ASSASSIN, gd, player2.getId())).isFalse();
    }

    @Test
    @DisplayName("Artificial Evolution from Assassin to Elf makes owned creature cards in hand Elves instead")
    void artificialEvolutionChangesTheTypeCreatureCardsOutsideTheBattlefieldGain() {
        Permanent roshan = addCreatureReady(player1, new RoshanHiddenMagister());
        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(new ArtificialEvolution(), handCreature));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, roshan.getId());
        harness.handleListChoice(player1, "ASSASSIN");
        harness.handleListChoice(player1, "ELF");

        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ELF, gd, player1.getId())).isTrue();
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isFalse();
        assertThat(gqs.getCardSubtypes(handCreature, gd, player1.getId()))
                .contains(CardSubtype.ELF).doesNotContain(CardSubtype.ASSASSIN);
    }

    @Test
    @DisplayName("Gives creature cards outside the battlefield the type even after losing its abilities to Dress Down")
    @CardUsed(DressDown.class)
    void stillGivesTheTypeOutsideTheBattlefieldUnderDressDown() {
        addCreatureReady(player1, new RoshanHiddenMagister());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));
        harness.addToBattlefield(player2, new DressDown());

        assertThat(gqs.hasEffectiveSubtype(gd, ownCreature, CardSubtype.ASSASSIN)).isTrue();
        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Gives cards outside the battlefield no type while Song of the Dryads makes it a Forest")
    @CardUsed(SongOfTheDryads.class)
    void givesNoTypeOutsideTheBattlefieldAsAForest() {
        Permanent roshan = addCreatureReady(player1, new RoshanHiddenMagister());
        GrizzlyBears handCreature = new GrizzlyBears();
        harness.setHand(player1, List.of(handCreature));
        Permanent song = harness.addToBattlefieldAndReturn(player2, new SongOfTheDryads());
        song.setAttachedTo(roshan.getId());

        assertThat(gqs.cardHasSubtype(handCreature, CardSubtype.ASSASSIN, gd, player1.getId())).isFalse();
    }
}
