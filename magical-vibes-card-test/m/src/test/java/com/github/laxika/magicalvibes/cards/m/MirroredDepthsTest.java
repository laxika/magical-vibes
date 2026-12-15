package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.e.EdgarKingOfFigaro;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MirroredDepths.class, EdgarKingOfFigaro.class, Forest.class, GrizzlyBears.class,
        Cancel.class, CounselOfTheSoratami.class})
class MirroredDepthsTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new MirroredDepths(), gd.nextTimestamp()));
    }

    @Test
    @DisplayName("The player casting a spell flips the coin")
    void casterFlipsTheCoinForTheirSpell() {
        harness.addToBattlefield(player2, new EdgarKingOfFigaro());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(KeywordActionHistory.flippedCoins(gd.turnHistory(), player2.getId())).isTrue();
        assertThat(KeywordActionHistory.flippedCoins(gd.turnHistory(), player1.getId())).isFalse();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Chaos lets its controller cast a nonland card from the target player's library")
    void chaosLetsItsControllerCastANonlandFromTheTargetPlayersLibrary() {
        harness.addToBattlefield(player1, new EdgarKingOfFigaro());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A revealed land stays on top with no cast offered")
    void chaosLeavesALandOnTopOfTheTargetPlayersLibrary() {
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("The caster still flips when their spell was already countered")
    void casterStillFlipsWhenTheirSpellWasAlreadyCountered() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.addToBattlefield(player1, new EdgarKingOfFigaro());
        harness.addToBattlefield(player2, new EdgarKingOfFigaro());
        harness.setHand(player2, List.of(bears));
        harness.setHand(player1, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.forceActivePlayer(player2);

        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(KeywordActionHistory.flippedCoins(gd.turnHistory(), player2.getId())).isFalse();

        harness.passBothPriorities();

        assertThat(KeywordActionHistory.flippedCoins(gd.turnHistory(), player2.getId())).isTrue();
    }

    @Test
    @DisplayName("A sorcery cast this way goes to its owner's graveyard")
    void chaosCastSorceryReturnsToItsOwnersGraveyard() {
        harness.addToBattlefield(player1, new EdgarKingOfFigaro());
        harness.setHand(player1, List.of());
        harness.setLibrary(player2, List.of(new CounselOfTheSoratami()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName).containsExactly("Forest", "Forest");
        harness.assertInGraveyard(player2, "Counsel of the Soratami");
        harness.assertNotInGraveyard(player1, "Counsel of the Soratami");
    }

    @Test
    @DisplayName("Declining leaves the nonland card on top")
    void decliningChaosCastLeavesTheNonlandOnTop() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears, new Forest()));

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player2.getId())).first().isSameAs(bears);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(KeywordActionHistory.flippedCoins(gd.turnHistory(), player1.getId())).isFalse();
        assertThat(KeywordActionHistory.flippedCoins(gd.turnHistory(), player2.getId())).isFalse();
    }

    @Test
    @DisplayName("Chaos does nothing for an empty library")
    void chaosDoesNothingForAnEmptyLibrary() {
        harness.setLibrary(player2, List.of());

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
    }
}
