package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BrazenDwarf;
import com.github.laxika.magicalvibes.cards.h.HillGiantHerdgorger;
import com.github.laxika.magicalvibes.cards.s.ShockingGrasp;
import com.github.laxika.magicalvibes.cards.y.YouFindACursedIdol;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.effect.normalfx.D20RollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollD20EffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AberrantMindSorcerer.class, ShockingGrasp.class, HillGiantHerdgorger.class,
        YouFindACursedIdol.class, BrazenDwarf.class})
class AberrantMindSorcererTest extends BaseCardTest {

    private RollD20EffectHandler rollD20EffectHandler;
    private D20RollService originalD20RollService;

    @BeforeEach
    void captureD20RollService() {
        rollD20EffectHandler = GameTestEngineContext.get().getBean(RollD20EffectHandler.class);
        originalD20RollService = (D20RollService) ReflectionTestUtils.getField(
                rollD20EffectHandler, "d20RollService");
    }

    @AfterEach
    void restoreD20RollService() {
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", originalD20RollService);
    }

    @Test
    @DisplayName("Targets an instant or sorcery in the controller's graveyard and resolves a roll branch")
    void targetsInstantOrSorceryAndResolvesRollBranch() {
        ShockingGrasp shock = new ShockingGrasp();
        harness.setGraveyard(player1, List.of(shock));
        harness.setLibrary(player1, List.of(new HillGiantHerdgorger()));
        harness.castFromHand(player1, new AberrantMindSorcerer(), "{4}{U}");
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(shock.getId());

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
            assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(shock.getId());
        } else {
            assertThat(gd.playerHands.get(player1.getId()))
                    .anyMatch(card -> card.getId().equals(shock.getId()));
        }
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(shock.getId()));
    }

    @Test
    @DisplayName("Has no target choice when the controller has no eligible graveyard card")
    void noTargetChoiceWithoutEligibleCard() {
        HillGiantHerdgorger bears = new HillGiantHerdgorger();
        harness.setGraveyard(player1, List.of(bears));
        harness.castFromHand(player1, new AberrantMindSorcerer(), "{4}{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Includes sorceries but excludes creatures and cards in opposing graveyards")
    void targetsSorceryFromMixedGraveyard() {
        YouFindACursedIdol sorcery = new YouFindACursedIdol();
        ShockingGrasp instant = new ShockingGrasp();
        HillGiantHerdgorger creature = new HillGiantHerdgorger();
        ShockingGrasp opposingInstant = new ShockingGrasp();
        harness.setGraveyard(player1, List.of(sorcery, instant, creature));
        harness.setGraveyard(player2, List.of(opposingInstant));
        harness.setLibrary(player1, List.of(new HillGiantHerdgorger()));

        harness.castFromHand(player1, new AberrantMindSorcerer(), "{4}{U}");
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(sorcery.getId(), instant.getId());
        harness.handleMultipleCardsChosen(player1, List.of(sorcery.getId()));
        harness.passBothPriorities();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
            assertThat(gd.playerGraveyards.get(player1.getId())).contains(sorcery);
            assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(sorcery);
            assertThat(gd.playerHands.get(player1.getId())).doesNotContain(sorcery);
        } else {
            assertThat(gd.playerHands.get(player1.getId())).contains(sorcery);
            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(sorcery);
        }
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(instant, creature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposingInstant);
    }

    @Test
    @DisplayName("Does not retrieve a different card when the chosen target leaves the graveyard")
    void targetLeavesBeforeResolution() {
        ShockingGrasp target = new ShockingGrasp();
        YouFindACursedIdol other = new YouFindACursedIdol();
        harness.setGraveyard(player1, List.of(target, other));
        harness.setLibrary(player1, List.of(new HillGiantHerdgorger()));
        harness.castFromHand(player1, new AberrantMindSorcerer(), "{4}{U}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));

        harness.setGraveyard(player1, List.of(other));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(other);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(target, other);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(target, other);
        assertThat(gameLogContains("rolls a d20")).isFalse();
    }

    @Test
    @DisplayName("A result of 1 lets the controller put the target on top of their library")
    void lowestRollMayPutTargetOnTop() {
        assertLowRollPutsTargetOnTop(1);
    }

    @Test
    @DisplayName("A result of 9 lets the controller put the target on top of their library")
    void highestLowRollMayPutTargetOnTop() {
        assertLowRollPutsTargetOnTop(9);
    }

    @Test
    @DisplayName("Declining after a result of 9 leaves the target in the graveyard")
    void decliningLowRollLeavesTargetInGraveyard() {
        ShockingGrasp target = new ShockingGrasp();
        HillGiantHerdgorger libraryCard = new HillGiantHerdgorger();
        resolveTriggerWithRoll(9, target, libraryCard);

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A result of 10 returns the target to hand without a choice")
    void lowestHighRollReturnsTargetToHand() {
        assertHighRollReturnsTargetToHand(10);
    }

    @Test
    @DisplayName("A result of 20 returns the target to hand without a choice")
    void highestRollReturnsTargetToHand() {
        assertHighRollReturnsTargetToHand(20);
    }

    @Test
    @DisplayName("No die is rolled when there is no legal target")
    void noRollWithoutLegalTarget() {
        harness.setGraveyard(player1, List.of(new HillGiantHerdgorger()));
        harness.castFromHand(player1, new AberrantMindSorcerer(), "{4}{U}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gameLogContains("rolls a d20")).isFalse();
    }

    @Test
    @DisplayName("Rolling the die triggers Brazen Dwarf, and the low-result choice still completes")
    void rollTriggersBrazenDwarf() {
        harness.addToBattlefield(player1, new BrazenDwarf());
        int opponentLife = gd.playerLifeTotals.get(player2.getId());
        ShockingGrasp target = new ShockingGrasp();
        HillGiantHerdgorger libraryCard = new HillGiantHerdgorger();
        resolveTriggerWithRoll(9, target, libraryCard);

        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(target, libraryCard);
        harness.assertLife(player2, opponentLife - 1);
    }

    private void assertLowRollPutsTargetOnTop(int result) {
        ShockingGrasp target = new ShockingGrasp();
        HillGiantHerdgorger libraryCard = new HillGiantHerdgorger();
        resolveTriggerWithRoll(result, target, libraryCard);

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(target, libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void assertHighRollReturnsTargetToHand(int result) {
        ShockingGrasp target = new ShockingGrasp();
        HillGiantHerdgorger libraryCard = new HillGiantHerdgorger();
        resolveTriggerWithRoll(result, target, libraryCard);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    /** Casts the Sorcerer and resolves its trigger targeting {@code target} with the d20 fixed to {@code result}. */
    private void resolveTriggerWithRoll(int result, Card target, Card libraryCard) {
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", new FixedD20RollService(result));
        harness.setGraveyard(player1, List.of(target));
        harness.setLibrary(player1, List.of(libraryCard));
        harness.castFromHand(player1, new AberrantMindSorcerer(), "{4}{U}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
    }

    private static final class FixedD20RollService extends D20RollService {

        private final int result;

        private FixedD20RollService(int result) {
            this.result = result;
        }

        @Override
        public int roll(GameData gameData) {
            return result;
        }
    }
}
