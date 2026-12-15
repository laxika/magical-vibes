package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BehemothOfVault0.class, DoomBlade.class, Forest.class, GrizzlyBears.class})
class BehemothOfVault0Test extends BaseCardTest {

    @Test
    @DisplayName("Enters with four energy counters")
    void entersWithFourEnergy() {
        Permanent behemoth = castBehemoth();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(behemoth);
    }

    @Test
    @DisplayName("When it dies, paying the target's mana value destroys a nonland permanent")
    void deathTriggerPaysTargetManaValueAndDestroysTarget() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        destroyBehemoth(behemoth);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        resolveAllTriggers();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The energy paid for the death trigger counts as energy paid this turn")
    void deathTriggerPaymentCountsAsEnergyPaidThisTurn() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        destroyBehemoth(behemoth);

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(CounterHistory.energyPaidOrLost(gd.turnHistory(), player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Declining the death trigger does not pay energy or destroy the target")
    void decliningDeathTriggerDoesNothing() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        destroyBehemoth(behemoth);

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("With energy below the target's mana value the payment isn't offered and nothing is destroyed")
    void insufficientEnergyDoesNotDestroyTarget() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        destroyBehemoth(behemoth);

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("The death trigger only offers nonland permanents as targets")
    void deathTriggerRejectsLandTarget() {
        Permanent behemoth = castBehemoth();
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        destroyBehemoth(behemoth);

        var choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).doesNotContain(forest.getId());
        assertThat(choice.validIds()).containsExactly(creature.getId());
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Entering adds energy to the controller's existing counters")
    void enteringAddsToExistingEnergy() {
        gd.playerEnergyCounters.put(player1.getId(), 3);
        gd.playerEnergyCounters.put(player2.getId(), 5);

        castBehemoth();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(7);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(5);
    }

    @Test
    @DisplayName("Paying energy leaves destruction on the stack for players to respond")
    void paymentQueuesSeparateDestructionTrigger() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        destroyBehemoth(behemoth);

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN,
                () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gd.stack).hasSize(1);

        PermanentGrants.keywordUntilEndOfTurn(gd, target, Keyword.SHROUD);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The death ability may destroy its controller's own nonland permanent")
    void deathTriggerCanDestroyOwnPermanent() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        destroyBehemoth(behemoth);

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A target destroyed before the death ability resolves costs no energy")
    void removedTargetDoesNotCostEnergy() {
        Permanent behemoth = castBehemoth();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        destroyBehemoth(behemoth);
        harness.handlePermanentChosen(player1, target.getId());

        harness.setHand(player1, List.of(new DoomBlade()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.ensurePriority(player1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    private Permanent castBehemoth() {
        harness.castFromHand(player1, new BehemothOfVault0(), "{6}");
        resolveAllTriggers();
        return findPermanent(player1, "Behemoth of Vault 0");
    }

    private void destroyBehemoth(Permanent behemoth) {
        harness.setHand(player2, List.of(new DoomBlade()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player2, 0, behemoth.getId());
    }
}
