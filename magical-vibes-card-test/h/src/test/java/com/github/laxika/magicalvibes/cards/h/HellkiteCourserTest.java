package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrenzoHavocRaiser;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KedissEmberclawFamiliar;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HellkiteCourser.class, GrenzoHavocRaiser.class, KedissEmberclawFamiliar.class, GrizzlyBears.class})
class HellkiteCourserTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a commander onto the battlefield with haste and returns it at the next end step")
    void putsCommanderWithHasteUntilNextEndStep() {
        Card commander = commander(new GrenzoHavocRaiser());
        Permanent hellkite = harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());

        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);

        Permanent enteredCommander = permanentOf(commander.getId());
        assertThat(enteredCommander.isCommander()).isTrue();
        assertThat(gqs.hasKeyword(gd, enteredCommander, Keyword.HASTE)).isTrue();
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();

        passToEndStep();
        resolveAllTriggers();

        assertThat(permanentOfOrNull(commander.getId())).isNull();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(commander);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(hellkite);
    }

    @Test
    @DisplayName("May choose no commander, leaving it in the command zone")
    void mayDeclineCommanderEntry() {
        Card commander = commander(new GrenzoHavocRaiser());
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());

        harness.passBothPriorities();
        chooseOfferedCards(player1);

        assertThat(permanentOfOrNull(commander.getId())).isNull();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(commander);
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("With two commanders in the command zone, puts only the one chosen")
    void choosesAmongCommanders() {
        Card grenzo = commander(new GrenzoHavocRaiser());
        Card kediss = commander(new KedissEmberclawFamiliar());
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());

        harness.passBothPriorities();
        var choice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.cards()).extracting(Card::getId).containsExactlyInAnyOrder(grenzo.getId(), kediss.getId());
        harness.handleMultipleCardsChosen(player1, List.of(kediss.getId()));

        assertThat(permanentOfOrNull(kediss.getId())).isNotNull();
        assertThat(permanentOfOrNull(grenzo.getId())).isNull();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(grenzo);
    }

    @Test
    @DisplayName("Does not offer a card in the command zone that isn't a commander")
    void offersOnlyCommanders() {
        Card notCommander = new GrizzlyBears();
        notCommander.setOwnerId(player1.getId());
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(notCommander)));
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());

        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(notCommander);
    }

    @Test
    @DisplayName("Putting a commander onto the battlefield is not casting it, so commander tax doesn't grow")
    void puttingCommanderDoesNotCountAsCastingIt() {
        Card commander = commander(new GrenzoHavocRaiser());
        gd.commanderTaxByCardId.put(commander.getId(), 4);
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());

        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);

        assertThat(permanentOfOrNull(commander.getId())).isNotNull();
        assertThat(gd.commanderTaxByCardId.get(commander.getId())).isEqualTo(4);
        assertThat(gd.commanderCastsFromCommandZoneThisGame.getOrDefault(player1.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Does nothing when its controller has no commander in their command zone")
    void doesNothingWithoutOwnCommander() {
        Card opposingCommander = new GrenzoHavocRaiser();
        opposingCommander.setOwnerId(player2.getId());
        gd.makeCommander(player2.getId(), opposingCommander);
        gd.playerCommandZones.put(player2.getId(), new ArrayList<>(List.of(opposingCommander)));
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());

        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerCommandZones.get(player2.getId())).containsExactly(opposingCommander);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The return is a delayed triggered ability of Hellkite Courser that its controller controls")
    void delayedReturnIsHellkiteCoursersAbility() {
        Card commander = commander(new GrenzoHavocRaiser());
        HellkiteCourser courser = new HellkiteCourser();
        harness.enterBattlefieldAndReturn(player1, courser);
        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);

        passToEndStep();

        assertThat(permanentOfOrNull(commander.getId())).isNotNull();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(courser);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        resolveAllTriggers();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(commander);
    }

    @Test
    @DisplayName("Entering during an end step returns the commander at the following end step")
    void enteringDuringEndStepReturnsAtFollowingEndStep() {
        Card commander = commander(new GrenzoHavocRaiser());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.UPKEEP, () -> chooseOfferedCards(player1, 0));

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        assertThat(permanentOfOrNull(commander.getId())).isNotNull();
        assertThat(gqs.hasKeyword(gd, permanentOf(commander.getId()), Keyword.HASTE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(permanentOfOrNull(commander.getId())).isNull();
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(commander);
    }

    @Test
    @DisplayName("Doesn't return a commander that left the battlefield and came back, a new object")
    void doesNotReturnCommanderThatLeftAndCameBack() {
        Card commander = commander(new GrenzoHavocRaiser());
        harness.enterBattlefieldAndReturn(player1, new HellkiteCourser());
        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);
        Permanent enteredCommander = permanentOf(commander.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentTo(gd, enteredCommander, Destination.commandZone()));
        gd.playerCommandZones.get(player1.getId()).remove(commander);
        Permanent newCommander = harness.enterBattlefieldAndReturn(player1, commander);

        passToEndStep();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(newCommander);
        assertThat(gd.playerCommandZones.get(player1.getId())).isEmpty();
        assertThat(gqs.hasKeyword(gd, newCommander, Keyword.HASTE)).isFalse();
    }

    private Card commander(Card commander) {
        commander.setOwnerId(player1.getId());
        gd.addCommander(player1.getId(), commander);
        gd.playerCommandZones.computeIfAbsent(player1.getId(), ignored -> new ArrayList<>()).add(commander);
        return commander;
    }

    private void passToEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
    }

    private Permanent permanentOf(UUID cardId) {
        Permanent permanent = permanentOfOrNull(cardId);
        assertThat(permanent).isNotNull();
        return permanent;
    }

    private Permanent permanentOfOrNull(UUID cardId) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }
}
