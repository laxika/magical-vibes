package com.github.laxika.magicalvibes.cards.r;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.p.Panopticon;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RealityShaping.class, Forest.class, GrizzlyBears.class, LightningBolt.class, Panopticon.class, Pacifism.class})
class RealityShapingTest extends BaseCardTest {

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
    @DisplayName("Starts with planar controller and puts chosen permanents in sequence")
    void startsWithPlanarControllerAndPutsChosenPermanentsInSequence() {
        GrizzlyBears bears = new GrizzlyBears();
        Forest forest = new Forest();
        RealityShaping realityShaping = new RealityShaping();
        harness.setHand(player1, List.of(bears));
        harness.setHand(player2, List.of(forest));
        gd.planechase.deck.addFirst(realityShaping);

        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        PendingInteraction.HandCardPick firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        harness.handleHandCardChosen(player1, bears);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactly(bears.getId());

        harness.handleHandCardChosen(player2, forest);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactly(bears.getId());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactly(forest.getId());
        assertThat(gd.planechase.faceUp).singleElement().extracting(PlanarObject::getCard)
                .isInstanceOf(Panopticon.class);
    }

    @Test
    @DisplayName("Only permanent cards are eligible")
    void onlyPermanentCardsAreEligible() {
        LightningBolt bolt = new LightningBolt();
        Forest forest = new Forest();
        harness.setHand(player1, List.of(bolt));
        harness.setHand(player2, List.of(forest));
        gd.planechase.deck.addFirst(new RealityShaping());

        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(harness.offeredHandCardIds()).containsExactly(forest.getId());
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bolt);
    }

    @Test
    @DisplayName("Each player may decline without repeating the process")
    void eachPlayerMayDeclineWithoutRepeatingTheProcess() {
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setHand(player1, List.of(first));
        harness.setHand(player2, List.of(second));
        gd.planechase.deck.addFirst(new RealityShaping());
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        harness.handleCardChosen(player1, -1);
        harness.handleCardChosen(player2, -1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(second);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.planechase.faceUp).singleElement().extracting(PlanarObject::getCard)
                .isInstanceOf(Panopticon.class);
    }

    @Test
    @DisplayName("Puts only one card per player without repeating")
    void putsOnlyOneCardPerPlayerWithoutRepeating() {
        Forest chosen = new Forest();
        Forest remaining = new Forest();
        harness.setHand(player1, List.of(chosen, remaining));
        harness.setHand(player2, List.of());
        gd.planechase.deck.addFirst(new RealityShaping());
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        harness.handleHandCardChosen(player1, chosen);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId()).containsExactly(chosen.getId());
        assertThat(gd.planechase.faceUp).singleElement().extracting(PlanarObject::getCard)
                .isInstanceOf(Panopticon.class);
    }

    @Test
    void planeswalksAwayWhenNeitherPlayerHasAnEligibleCard() {
        LightningBolt bolt = new LightningBolt();
        harness.setHand(player1, List.of(bolt));
        harness.setHand(player2, List.of());
        gd.planechase.deck.addFirst(new RealityShaping());
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bolt);
        assertThat(gd.planechase.faceUp).singleElement().extracting(PlanarObject::getCard)
                .isInstanceOf(Panopticon.class);
    }

    @Test
    @DisplayName("Aura can enchant creature put onto battlefield by earlier player")
    void auraCanEnchantCreaturePutOntoBattlefieldByEarlierPlayer() {
        GrizzlyBears bears = new GrizzlyBears();
        Pacifism aura = new Pacifism();
        harness.setHand(player1, List.of(bears));
        harness.setHand(player2, List.of(aura));
        gd.planechase.deck.addFirst(new RealityShaping());
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        harness.handleHandCardChosen(player1, bears);
        harness.handleHandCardChosen(player2, aura);

        assertThat(gd.playerBattlefields.get(player2.getId())).singleElement()
                .satisfies(permanent -> {
                    assertThat(permanent.getCard().getId()).isEqualTo(aura.getId());
                    assertThat(permanent.getAttachedTo())
                            .isEqualTo(harness.getPermanentId(player1, "Grizzly Bears"));
                });
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Aura stays in hand when there is nothing legal to enchant")
    void auraStaysInHandWhenThereIsNothingLegalToEnchant() {
        Pacifism aura = new Pacifism();
        harness.setHand(player1, List.of(aura));
        harness.setHand(player2, List.of());
        gd.planechase.deck.addFirst(new RealityShaping());
        harness.inMutationScope(() -> planar.reveal(gd, true));
        harness.passBothPriorities();

        harness.handleHandCardChosen(player1, aura);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(aura);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertNotInGraveyard(player1, "Pacifism");
        assertThat(gd.planechase.faceUp).singleElement().extracting(PlanarObject::getCard)
                .isInstanceOf(Panopticon.class);
    }
}
