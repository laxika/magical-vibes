package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.f.FanaticOfXenagos;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RallyTheAncestors.class, RagingGoblin.class, GrizzlyBears.class,
        AirElemental.class, Island.class, FanaticOfXenagos.class})
class RallyTheAncestorsTest extends BaseCardTest {

    private StepTriggerService stepTriggerService() {
        return GameTestEngineContext.get().getBean(StepTriggerService.class);
    }

    @Test
    @DisplayName("Returns your creature cards with mana value up to X and exiles the spell")
    void returnsCreaturesUpToXAndExilesSpell() {
        Card lowCostCreature = new RagingGoblin();
        Card secondLowCostCreature = new GrizzlyBears();
        Card expensiveCreature = new AirElemental();
        Card nonCreature = new Island();
        harness.setGraveyard(player1, List.of(lowCostCreature, secondLowCostCreature, expensiveCreature, nonCreature));
        harness.setHand(player1, List.of(new RallyTheAncestors()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Raging Goblin");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Air Elemental");
        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player1, "Island");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Rally the Ancestors"));
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).singleElement()
                .satisfies(delayed -> assertThat(delayed.referents().permanentIds()).hasSize(2));
    }

    @Test
    @DisplayName("Exiles returned creatures at the caster's next upkeep")
    void exilesReturnedCreaturesAtNextUpkeep() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new RallyTheAncestors()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.inMutationScope(() -> stepTriggerService().handleUpkeepTriggers(gd));
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).hasSize(1);

        harness.forceActivePlayer(player1);
        harness.inMutationScope(() -> stepTriggerService().handleUpkeepTriggers(gd));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().isNonTargeting()).isTrue();

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(creature.getId()));
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("All returned creatures are exiled by one delayed upkeep ability")
    void returnedCreaturesShareOneUpkeepTrigger() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new RagingGoblin()));
        harness.setHand(player1, List.of(new RallyTheAncestors()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();
        harness.forceStep(TurnStep.UPKEEP);
        harness.inMutationScope(() -> stepTriggerService().handleUpkeepTriggers(gd));

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Raging Goblin");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName)
                .contains("Grizzly Bears", "Raging Goblin", "Rally the Ancestors");
    }

    @Test
    @DisplayName("X zero leaves positive-cost creatures in the graveyard and still exiles Rally")
    void zeroXStillExilesSpell() {
        harness.setGraveyard(player1, List.of(new RagingGoblin(), new Island()));
        harness.setHand(player1, List.of(new RallyTheAncestors()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Raging Goblin");
        harness.assertInGraveyard(player1, "Island");
        harness.assertNotOnBattlefield(player1, "Raging Goblin");
        harness.assertNotInGraveyard(player1, "Rally the Ancestors");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getName).contains("Rally the Ancestors");
    }

    @Test
    @DisplayName("Only the caster's graveyard supplies returned creatures")
    void doesNotReturnOpponentsCreatures() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new RagingGoblin()));
        harness.setHand(player1, List.of(new RallyTheAncestors()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Raging Goblin");
        harness.assertNotOnBattlefield(player1, "Raging Goblin");
        harness.assertNotOnBattlefield(player2, "Raging Goblin");
    }

    @Test
    @DisplayName("Two returned tribute creatures are each asked about before either enters, and both enter")
    void twoTributeCreaturesAreBothAskedAndBothEnter() {
        harness.setGraveyard(player1, List.of(new FanaticOfXenagos(), new FanaticOfXenagos()));
        harness.setHand(player1, List.of(new RallyTheAncestors()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castInstant(player1, 0, 3, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(findPermanents(player1, "Fanatic of Xenagos")).isEmpty();
        assertThat(gd.pendingMayAbilities).isNotEmpty();

        harness.handleMayAbilityChosen(player2, false);

        assertThat(findPermanents(player1, "Fanatic of Xenagos")).hasSize(2)
                .extracting(fanatic -> fanatic.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .containsExactlyInAnyOrder(1, 0);
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .doesNotContain("Fanatic of Xenagos");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).singleElement()
                .satisfies(delayed -> assertThat(delayed.referents().permanentIds()).hasSize(2));
    }
}
