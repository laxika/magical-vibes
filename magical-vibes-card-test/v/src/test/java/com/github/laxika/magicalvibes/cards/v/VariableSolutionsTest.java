package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.c.CentaurCourser;
import com.github.laxika.magicalvibes.cards.e.EarthElemental;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ConjureCandidates;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VariableSolutions.class, Forest.class, MindStone.class, ThayanEvokers.class})
class VariableSolutionsTest extends BaseCardTest {

    private ConjureCandidates conjureCandidates;

    /**
     * The conjured creature is chosen at random from every creature with the right mana value, and a random
     * creature can have enters-the-battlefield effects or toughness that interfere with the assertions, so each
     * mana value is pinned to a vanilla creature.
     */
    @BeforeEach
    void pinConjuredCreatures() {
        conjureCandidates = ConjureCandidates.pinning()
                .pin(CardType.CREATURE, 3, new CardPrinting("M19", "171", CentaurCourser.class.getName(),
                        "CentaurCourser", false, CentaurCourser::new))
                .pin(CardType.CREATURE, 4, new CardPrinting("10E", "212", HillGiant.class.getName(), "HillGiant",
                        false, HillGiant::new))
                .pin(CardType.CREATURE, 5, new CardPrinting("10E", "199", EarthElemental.class.getName(),
                        "EarthElemental", false, EarthElemental::new));
    }

    @AfterEach
    void restoreConjuredCreatures() {
        conjureCandidates.restore();
    }

    @Test
    @DisplayName("X of 1 seeks a basic land and puts it onto the battlefield tapped")
    void xOneSeeksBasicLandTapped() {
        harness.setHand(player1, List.of(new VariableSolutions()));
        harness.setLibrary(player1, List.of(new Forest()));
        cast(1);

        Permanent forest = findPermanent(player1, "Forest");
        assertThat(forest.isTapped()).isTrue();
    }

    @Test
    @DisplayName("X of 2 makes each opponent sacrifice an artifact")
    void xTwoMakesEachOpponentSacrificeAnArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        Permanent otherArtifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        harness.setHand(player1, List.of(new VariableSolutions()));
        cast(2);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player2, List.of(artifact.getId()));
        harness.assertInGraveyard(player2, "Mind Stone");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(otherArtifact);
    }

    @Test
    @DisplayName("X of 3 conjures a creature with mana value 3 that stays")
    void xThreeConjuresAPermanentCreatureWithManaValueThree() {
        harness.setHand(player1, List.of(new VariableSolutions()));
        cast(3);

        List<Permanent> conjured = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.CREATURE))
                .toList();
        assertThat(conjured).hasSize(1);
        Permanent creature = conjured.getFirst();
        assertThat(creature.getCard().getManaValue()).isEqualTo(3);
        assertThat(DelayedPermanentMoves.waiting(gd))
                .isEmpty();
    }

    @Test
    @DisplayName("X of 4 or more gains 2 life and does every other mode")
    void xFourOrMoreDoesAllModesAndGainsLife() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        Permanent otherArtifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new VariableSolutions()));
        int startingLife = gd.getLife(player1.getId());
        cast(4);

        assertThat(gd.getLife(player1.getId())).isEqualTo(startingLife + 2);
        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player2, List.of(artifact.getId()));
        harness.assertInGraveyard(player2, "Mind Stone");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(otherArtifact);

        List<Permanent> creatures = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.CREATURE))
                .toList();
        assertThat(creatures).hasSize(1);
        assertThat(creatures.getFirst().getCard().getManaValue()).isEqualTo(4);
    }

    @Test
    @DisplayName("X of 0 does nothing")
    void xZeroDoesNothingEvenWhenOtherBranchesHaveResources() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        Forest land = new Forest();
        harness.setLibrary(player1, List.of(land));
        harness.setHand(player1, List.of(new VariableSolutions()));
        int startingLife = gd.getLife(player1.getId());

        cast(0);

        harness.assertLife(player1, startingLife);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(artifact);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Variable Solutions");
    }

    @Test
    @DisplayName("X of 1 without a basic land in the library seeks nothing")
    void xOneWithoutABasicLandDoesNotSeekANonland() {
        MindStone nonland = new MindStone();
        harness.setLibrary(player1, List.of(nonland));
        harness.setHand(player1, List.of(new VariableSolutions()));

        cast(1);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonland);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Variable Solutions");
    }

    @Test
    @DisplayName("X of 1 only seeks a land")
    void xOneOnlySeeksOneLandAndDoesNotPerformOtherBranches() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new VariableSolutions()));
        int startingLife = gd.getLife(player1.getId());

        cast(1);

        assertThat(findPermanents(player1, "Forest")).hasSize(1);
        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(artifact);
        harness.assertLife(player1, startingLife);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("X of 2 makes only opponents sacrifice, and only artifacts")
    void xTwoDoesNotSacrificeControllersArtifactsOrOpponentsLands() {
        Permanent ownArtifact = harness.addToBattlefieldAndReturn(player1, new MindStone());
        Permanent opposingLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        Forest libraryLand = new Forest();
        harness.setLibrary(player1, List.of(libraryLand));
        harness.setHand(player1, List.of(new VariableSolutions()));
        int startingLife = gd.getLife(player1.getId());

        cast(2);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(ownArtifact);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opposingLand);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryLand);
        harness.assertLife(player1, startingLife);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Variable Solutions");
    }

    @Test
    @DisplayName("X of 5 still gains life and conjures when the other modes can't act")
    void xFiveStillGainsTwoLifeAndConjuresWhenEarlierEffectsCannotAct() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new VariableSolutions()));
        int startingLife = gd.getLife(player1.getId());

        cast(5);

        harness.assertLife(player1, startingLife + 2);
        List<Permanent> creatures = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.CREATURE))
                .toList();
        assertThat(creatures).hasSize(1);
        assertThat(creatures.getFirst().getCard().getManaValue()).isEqualTo(5);
        assertThat(creatures.getFirst().getCard().isToken()).isFalse();
        assertThat(creatures.getFirst().getCard().getOwnerId()).isEqualTo(player1.getId());
    }

    private void cast(int xValue) {
        harness.addMana(player1, ManaColor.GREEN, xValue + 1);
        harness.castAndResolveSorcery(player1, 0, xValue);
    }

    @Test
    @DisplayName("Conjuring with X of 3 triggers abilities that trigger on conjuring")
    void xThreeConjureTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        harness.setHand(player1, List.of(new VariableSolutions()));
        cast(3);
        resolveAllTriggers();

        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isGreaterThanOrEqualTo(1);
    }
}
