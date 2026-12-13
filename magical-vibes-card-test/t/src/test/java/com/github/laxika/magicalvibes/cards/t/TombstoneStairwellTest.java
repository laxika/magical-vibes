package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.i.IronTuskElephant;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.w.WithstandDeath;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TombstoneStairwell.class, IronTuskElephant.class, Disenchant.class, WithstandDeath.class,
        QueenAllenalOfRuadach.class, ParallelLives.class})
class TombstoneStairwellTest extends BaseCardTest {

    @BeforeEach
    void giveBothPlayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    /** Advances to player2's upkeep so only the each-upkeep trigger fires (no cumulative upkeep prompt). */
    private void advanceToOpponentUpkeep() {
        advanceToUpkeep(player2);
        harness.passBothPriorities();
    }

    private void advanceToEndStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Each player creates a Tombspawn for each creature card in their own graveyard")
    void createsTombspawnPerCreatureCardInGraveyard() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new IronTuskElephant(), new IronTuskElephant(), new Disenchant()));
        harness.setGraveyard(player2, List.of(new IronTuskElephant()));

        advanceToOpponentUpkeep();

        assertThat(countPermanents(player1, "Tombspawn")).isEqualTo(2);
        assertThat(countPermanents(player2, "Tombspawn")).isEqualTo(1);
    }

    @Test
    @DisplayName("Tombspawn tokens are 2/2 black Zombies with haste")
    void tombspawnHasCorrectCharacteristics() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new IronTuskElephant()));

        advanceToOpponentUpkeep();

        Permanent tombspawn = findPermanents(player1, "Tombspawn").getFirst();
        assertThat(gqs.getEffectivePower(gd, tombspawn)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, tombspawn)).isEqualTo(2);
        assertThat(tombspawn.getCard().getColors()).containsExactly(CardColor.BLACK);
        assertThat(tombspawn.getCard().getSubtypes()).contains(CardSubtype.ZOMBIE);
        assertThat(gqs.hasKeyword(gd, tombspawn, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("A player with no creature cards in their graveyard creates nothing")
    void noCreatureCardsNoTokens() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new Disenchant()));

        advanceToOpponentUpkeep();

        assertThat(countPermanents(player1, "Tombspawn")).isZero();
        assertThat(countPermanents(player2, "Tombspawn")).isZero();
    }

    @Test
    @DisplayName("All Tombspawn tokens are destroyed at the beginning of the end step")
    void destroysTokensAtEndStep() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new IronTuskElephant(), new IronTuskElephant()));
        harness.setGraveyard(player2, List.of(new IronTuskElephant()));

        advanceToOpponentUpkeep();
        assertThat(countPermanents(player1, "Tombspawn")).isEqualTo(2);

        advanceToEndStep();

        assertThat(countPermanents(player1, "Tombspawn")).isZero();
        assertThat(countPermanents(player2, "Tombspawn")).isZero();
    }

    @Test
    @DisplayName("Tokens are destroyed when Tombstone Stairwell leaves the battlefield")
    void destroysTokensWhenStairwellLeaves() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new IronTuskElephant()));
        harness.setGraveyard(player2, List.of(new IronTuskElephant()));

        advanceToOpponentUpkeep();
        assertThat(countPermanents(player1, "Tombspawn")).isEqualTo(1);
        assertThat(countPermanents(player2, "Tombspawn")).isEqualTo(1);

        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Tombstone Stairwell"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Tombstone Stairwell");
        assertThat(countPermanents(player1, "Tombspawn")).isZero();
        assertThat(countPermanents(player2, "Tombspawn")).isZero();
    }

    @Test
    @DisplayName("Paying cumulative upkeep adds an age counter and keeps Tombstone Stairwell")
    void paysCumulativeUpkeep() {
        Permanent stairwell = harness.addToBattlefieldAndReturn(player1, new TombstoneStairwell());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(stairwell.getCounterCount(CounterType.AGE)).isEqualTo(1);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(stairwell);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Declining cumulative upkeep sacrifices Tombstone Stairwell")
    void decliningCumulativeUpkeepSacrifices() {
        Permanent stairwell = harness.addToBattlefieldAndReturn(player1, new TombstoneStairwell());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(stairwell);
        harness.assertInGraveyard(player1, "Tombstone Stairwell");
        resolveAllTriggers();
    }

    @Test
    @DisplayName("The each-upkeep ability does nothing if Tombstone Stairwell leaves before it resolves")
    void eachUpkeepAbilityDoesNothingAfterStairwellLeaves() {
        Permanent stairwell = harness.addToBattlefieldAndReturn(player1, new TombstoneStairwell());
        harness.setGraveyard(player2, List.of(new IronTuskElephant()));

        advanceToUpkeep(player2);

        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, stairwell.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Tombstone Stairwell");
        assertThat(countPermanents(player1, "Tombspawn")).isZero();
        assertThat(countPermanents(player2, "Tombspawn")).isZero();
    }

    @Test
    @DisplayName("A Tombspawn that survives end-step destruction is still destroyed when Stairwell leaves")
    void survivingTokenRemainsLinkedToStairwell() {
        Permanent stairwell = harness.addToBattlefieldAndReturn(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new IronTuskElephant()));
        advanceToOpponentUpkeep();
        Permanent tombspawn = findPermanent(player1, "Tombspawn");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new WithstandDeath()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, tombspawn.getId());
        advanceToEndStep();
        assertThat(findPermanents(player1, "Tombspawn")).containsExactly(tombspawn);

        // Cleanup gives no priority, so the next turn's upkeep is the first stop after "until end of turn" ended.
        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(gqs.hasKeyword(gd, tombspawn, Keyword.INDESTRUCTIBLE)).isFalse();
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, stairwell.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Tombstone Stairwell");
        assertThat(countPermanents(player1, "Tombspawn")).isZero();
    }

    @Test
    @DisplayName("The upkeep ability counts creature cards when it resolves")
    void countsGraveyardsAtResolution() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.setGraveyard(player1, List.of(new IronTuskElephant()));
        advanceToUpkeep(player2);

        harness.setGraveyard(player1, List.of(new Disenchant()));
        harness.setGraveyard(player2, List.of(new IronTuskElephant(), new IronTuskElephant()));
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Tombspawn")).isZero();
        assertThat(countPermanents(player2, "Tombspawn")).isEqualTo(2);
    }

    @Test
    @DisplayName("Tombspawn created after its creator orders the token replacements are still destroyed at end step")
    void tokensCreatedAfterReplacementOrderAreDestroyedAtEndStep() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.setGraveyard(player1, List.of(new IronTuskElephant()));

        advanceToOpponentUpkeep();
        chooseReplacement(player1, "Parallel Lives");
        resolveAllTriggers();
        // 1 x 2 Tombspawn, plus Queen Allenal's Soldier.
        assertThat(countPermanents(player1, "Tombspawn")).isEqualTo(2);

        advanceToEndStep();

        assertThat(countPermanents(player1, "Tombspawn")).isZero();
    }

    @Test
    @DisplayName("When both players must order their token replacements, the second is asked only after the first answers")
    void secondPlayersReplacementOrderWaitsForTheFirstAnswer() {
        harness.addToBattlefield(player1, new TombstoneStairwell());
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.addToBattlefield(player2, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player2, new ParallelLives());
        harness.setGraveyard(player1, List.of(new IronTuskElephant()));
        harness.setGraveyard(player2, List.of(new IronTuskElephant()));

        // Player2's upkeep: player2 is the active player, so they order first (CR 101.4).
        advanceToOpponentUpkeep();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        assertThat(gd.hasPendingInteraction(PendingInteraction.ColorChoice.class)).isFalse();
        chooseReplacement(player2, "Parallel Lives");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
        chooseReplacement(player1, "Parallel Lives");
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Tombspawn")).isEqualTo(2);
        assertThat(countPermanents(player2, "Tombspawn")).isEqualTo(2);
        advanceToEndStep();
        assertThat(countPermanents(player1, "Tombspawn")).isZero();
        assertThat(countPermanents(player2, "Tombspawn")).isZero();
    }

    private void chooseReplacement(Player player, String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }
}
