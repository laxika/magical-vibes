package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.p.Panopticon;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.t.ThaliaHereticCathar;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CaughtInAParallelUniverse.class, GrizzlyBears.class, LlanowarElves.class, Panopticon.class,
        ParallelLives.class, QueenAllenalOfRuadach.class, ThaliaHereticCathar.class})
class CaughtInAParallelUniverseTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlanechase() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.deck.add(new Panopticon());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Each player creates a token copy with menace of the creature they chose of the other player's")
    void eachPlayerCopiesACreatureControlledByThePlayerToTheirLeftWithMenace() {
        Permanent playerOneCreature = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent firstPlayerTwoCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        gd.planechase.deck.addFirst(new CaughtInAParallelUniverse());

        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, firstPlayerTwoCreature.getId());
        harness.passBothPriorities();

        Permanent playerOneToken = findPermanents(player1, "Grizzly Bears").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        Permanent playerTwoToken = findPermanents(player2, "Llanowar Elves").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();

        assertThat(gqs.hasKeyword(gd, playerOneToken, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, playerTwoToken, Keyword.MENACE)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(playerOneCreature);
        assertThat(gd.planechase.faceUp).singleElement()
                .extracting(PlanarObject::getCard)
                .isInstanceOf(Panopticon.class);
    }

    @Test
    @DisplayName("A player whose opponent controls no creature creates no token")
    void playerWithNothingToChooseCreatesNoToken() {
        Permanent playerOneCreature = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        gd.planechase.deck.addFirst(new CaughtInAParallelUniverse());

        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(playerOneCreature);
        assertThat(findPermanents(player2, "Llanowar Elves")).singleElement()
                .satisfies(token -> {
                    assertThat(token.getCard().isToken()).isTrue();
                    assertThat(gqs.hasKeyword(gd, token, Keyword.MENACE)).isTrue();
                });
    }

    @Test
    @DisplayName("Both players' copies enter at the same time, so a copied Thalia doesn't tap the other player's copy")
    void bothPlayersCopiesEnterAtTheSameTimeSoACopiedThaliaDoesNotTapTheOtherCopy() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new ThaliaHereticCathar());
        gd.planechase.deck.addFirst(new CaughtInAParallelUniverse());

        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Thalia, Heretic Cathar"))
                .singleElement().matches(token -> token.getCard().isToken());
        assertThat(findPermanents(player2, "Grizzly Bears")).singleElement()
                .matches(token -> token.getCard().isToken() && !token.isTapped());
    }

    @Test
    @DisplayName("A player who orders their replacements still creates at the same time, so a copied Thalia doesn't tap the other copy")
    void aPlayerWhoOrdersReplacementsStillCreatesAtTheSameTime() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.addToBattlefield(player2, new ThaliaHereticCathar());
        gd.planechase.deck.addFirst(new CaughtInAParallelUniverse());

        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, bears.getId());
        harness.passBothPriorities();

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());

        PendingInteraction.PermanentChoice legendRule =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, legendRule.validPermanentIds().getFirst());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Thalia, Heretic Cathar"))
                .singleElement().matches(permanent -> permanent.getCard().isToken());
        assertThat(findPermanents(player2, "Grizzly Bears")).singleElement()
                .matches(token -> token.getCard().isToken() && !token.isTapped());
    }
}
