package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ZaraRenegadeRecruiter.class, GrizzlyBears.class, Forest.class, JaceBeleren.class, Clone.class})
class ZaraRenegadeRecruiterTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking may put a creature from the defending player's hand onto the battlefield tapped and attacking")
    void attackingPutsDefendingCreatureTappedAndAttacking() {
        addZaraReady();
        Card creature = new GrizzlyBears();
        creature.setOwnerId(player2.getId());
        harness.setHand(player2, List.of(creature));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(creature.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(creature.getId())));

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.isAttacking()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bears.getId())).isFalse();
        assertThat(AttackHistory.timesAttacked(gd.turnHistory(), bears.getId())).isZero();
        assertThat(bears.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The creature returns to its owner's hand at the next end step")
    void attackingCreatureReturnsAtNextEndStep() {
        addZaraReady();
        Card creature = new GrizzlyBears();
        creature.setOwnerId(player2.getId());
        harness.setHand(player2, List.of(creature));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Choosing no card leaves the defending player's hand unchanged")
    void decliningLeavesDefendingHandUnchanged() {
        addZaraReady();
        harness.setHand(player2, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Offers no noncreature card from the defending player's hand")
    void doesNotChooseNoncreatureCard() {
        addZaraReady();
        harness.setHand(player2, List.of(new Forest()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertInHand(player2, "Forest");
    }

    @Test
    @DisplayName("The whole defending hand is visible before deciding whether to recruit")
    void looksAtHandBeforeOptionalRecruitment() {
        addZaraReady();
        harness.setHand(player2, List.of(new Forest(), new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(harness.getConn1().getMessagesContaining("REVEAL_HAND"))
                .anyMatch(message -> message.contains("Forest") && message.contains("Grizzly Bears"));
        assertThat(harness.getConn2().getMessagesContaining("REVEAL_HAND")).isEmpty();
    }

    @Test
    @DisplayName("Choosing no card still looks at the defending player's hand")
    void decliningStillLooksAtHand() {
        addZaraReady();
        harness.setHand(player2, List.of(new GrizzlyBears()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(harness.getConn1().getMessagesContaining("REVEAL_HAND"))
                .anyMatch(message -> message.contains("Grizzly Bears"));
        assertThat(harness.getConn2().getMessagesContaining("REVEAL_HAND")).isEmpty();
        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An empty defending hand finishes without a card-selection interaction")
    void emptyDefendingHandFinishesNormally() {
        addZaraReady();
        harness.setHand(player2, List.of());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Choosing a creature from a mixed hand leaves the noncreature card behind")
    void recruitsCreatureFromMixedHand() {
        addZaraReady();
        Card creature = new GrizzlyBears();
        creature.setOwnerId(player2.getId());
        harness.setHand(player2, List.of(new Forest(), creature));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(creature.getId())));

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Forest");
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("The end-step return waits for its delayed triggered ability to resolve")
    void returnUsesStackAtBeginningOfEndStep() {
        addZaraReady();
        Card creature = new GrizzlyBears();
        creature.setOwnerId(player2.getId());
        harness.setHand(player2, List.of(creature));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(creature.getId())));
        harness.passUntil(TurnStep.END_STEP);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The creature's controller chooses whether it attacks that player or a planeswalker they control (CR 508.4)")
    void chooseThePlayerOrTheirPlaneswalkerToAttack() {
        addZaraReady();
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        Card creature = new GrizzlyBears();
        creature.setOwnerId(player2.getId());
        harness.setHand(player2, List.of(creature));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validIds()).containsExactlyInAnyOrder(player2.getId(), jace.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> harness.handlePermanentChosen(player1, jace.getId()));

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isAttacking()).isTrue();
        assertThat(bears.getAttackTarget()).isEqualTo(jace.getId());
    }

    @Test
    @DisplayName("A recruited Clone makes its copy choice as it enters and still enters tapped and attacking")
    void recruitedCloneCopiesAndEntersTappedAndAttacking() {
        addZaraReady();
        Permanent defendingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card clone = new Clone();
        clone.setOwnerId(player2.getId());
        harness.setHand(player2, List.of(clone));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(clone.getId()));
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> harness.handlePermanentChosen(player1, defendingBears.getId()));

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() == clone)
                .findFirst().orElseThrow();
        assertThat(copy.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(copy.isTapped()).isTrue();
        assertThat(copy.isAttacking()).isTrue();
        assertThat(copy.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    private void addZaraReady() {
        addCreatureReady(player1, new ZaraRenegadeRecruiter());
    }
}
