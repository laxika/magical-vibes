package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DemonBolt;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArniSlaysTheTroll.class, DemonBolt.class,GrizzlyBears.class, HillGiant.class})
class ArniSlaysTheTrollTest extends BaseCardTest {

    @Test
    @DisplayName("Chapter I targets a creature you control and an opponent's creature")
    void chapterIFightsTheChosenCreatures() {
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArniSlaysTheTroll(), "{R}{G}");
        harness.passBothPriorities();

        Permanent giant = findPermanent(player1, "Hill Giant");
        Permanent bears = findPermanent(player2, "Grizzly Bears");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(giant.getId())
                .doesNotContain(bears.getId());

        harness.handlePermanentChosen(player1, giant.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(bears.getId())
                .doesNotContain(giant.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Hill Giant")).hasSize(1);
        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("Chapter I allows declining its optional opposing target")
    void chapterIFightCanBeDeclined() {
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArniSlaysTheTroll(), "{R}{G}");
        harness.passBothPriorities();

        Permanent giant = findPermanent(player1, "Hill Giant");
        harness.handlePermanentChosen(player1, giant.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Hill Giant")).hasSize(1);
        assertThat(findPermanents(player2, "Grizzly Bears")).hasSize(1);
    }

    @Test
    @DisplayName("Chapter II adds red mana and puts two counters on a creature you control")
    void chapterIIAddsManaAndCounters() {
        harness.addToBattlefield(player1, new ArniSlaysTheTroll());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent saga = findPermanent(player1, "Arni Slays the Troll");
        saga.setCounterCount(CounterType.LORE, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(findPermanent(player1, "Grizzly Bears")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Chapter III gains life equal to the greatest power you control")
    void chapterIIIGainsGreatestControlledPower() {
        harness.addToBattlefield(player1, new ArniSlaysTheTroll());
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent saga = findPermanent(player1, "Arni Slays the Troll");
        saga.setCounterCount(CounterType.LORE, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(23);
    }

    @Test
    @DisplayName("Chapter I has both creatures deal damage equal to their power to each other")
    void chapterIDealsDamageBothWays() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArniSlaysTheTroll(), "{R}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, giant.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Chapter I is removed from the stack when you control no creature")
    void chapterIIsRemovedWithoutACreatureYouControl() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArniSlaysTheTroll(), "{R}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(bears.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Arni Slays the Troll");
    }

    @Test
    @DisplayName("Chapter I deals no damage when the opposing target is gone as it resolves")
    void chapterIDealsNoDamageWhenOpposingTargetIsGone() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArniSlaysTheTroll(), "{R}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, giant.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        harness.setHand(player1, List.of(new DemonBolt()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(giant.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Chapter I deals no damage when your target is gone as it resolves")
    void chapterIDealsNoDamageWhenYourTargetIsGone() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ArniSlaysTheTroll(), "{R}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, giant.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        harness.setHand(player1, List.of(new DemonBolt()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveInstant(player1, 0, giant.getId());
        harness.assertInGraveyard(player1, "Hill Giant");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Chapter II adds no mana when its chosen target is gone as it resolves")
    void chapterIIAddsNoManaWhenItsTargetIsGone() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new ArniSlaysTheTroll());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        saga.setCounterCount(CounterType.LORE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        harness.setHand(player1, List.of(new DemonBolt()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Chapter II can't target an opponent's creature")
    void chapterIICannotTargetOpponentsCreature() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new ArniSlaysTheTroll());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        saga.setCounterCount(CounterType.LORE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(bears.getId())
                .doesNotContain(giant.getId(), saga.getId());
    }

    @Test
    @DisplayName("Chapter II adds red mana when its controller chooses no creature")
    void chapterIICanAddManaWithoutChoosingACreature() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new ArniSlaysTheTroll());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        saga.setCounterCount(CounterType.LORE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(bears.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Chapter II adds red mana when its controller has no creatures")
    void chapterIIAddsManaWhenNoCreaturesAreControlled() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new ArniSlaysTheTroll());
        saga.setCounterCount(CounterType.LORE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Chapter III gains no life without creatures you control, and the Saga is sacrificed")
    void chapterIIIGainsNoLifeWithoutControlledCreaturesAndSacrificesSaga() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new ArniSlaysTheTroll());
        harness.addToBattlefield(player2, new HillGiant());
        saga.setCounterCount(CounterType.LORE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertNotOnBattlefield(player1, "Arni Slays the Troll");
        harness.assertInGraveyard(player1, "Arni Slays the Troll");
    }

    @Test
    @DisplayName("Chapter III uses the greatest power as it resolves, counters included")
    void chapterIIIUsesCurrentPowerIncludingCounters() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new ArniSlaysTheTroll());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new HillGiant());
        saga.setCounterCount(CounterType.LORE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.passBothPriorities();

        harness.assertLife(player1, 24);
    }
}
