package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NicolBolasPlaneswalker;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({IncineratorOfTheGuilty.class, GrizzlyBears.class, NicolBolasPlaneswalker.class, SerraAngel.class})
class IncineratorOfTheGuiltyTest extends BaseCardTest {

    @Test
    @DisplayName("Collecting evidence X deals X damage to each creature and planeswalker that player controls")
    void collectsEvidenceAndDamagesCreaturesAndPlaneswalkersThePlayerControls() {
        Card evidence = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(evidence));
        Permanent incinerator = addCreatureReady(player1, new IncineratorOfTheGuilty());
        incinerator.setAttacking(true);
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());
        Permanent angel = addCreatureReady(player2, new SerraAngel());
        Permanent bolas = harness.addToBattlefieldAndReturn(player2, new NicolBolasPlaneswalker());
        bolas.setCounterCount(CounterType.LOYALTY, 5);

        resolveCombat();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(evidence.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bear);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(angel, bolas);
        assertThat(bolas.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Declining to collect evidence deals no damage")
    void mayDeclineCollectingEvidence() {
        Permanent incinerator = addCreatureReady(player1, new IncineratorOfTheGuilty());
        incinerator.setAttacking(true);
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bear);
    }

    @Test
    @DisplayName("Collecting evidence 0 with an empty graveyard exiles nothing")
    void mayCollectZeroEvidence() {
        Permanent incinerator = addCreatureReady(player1, new IncineratorOfTheGuilty());
        incinerator.setAttacking(true);
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bear);
    }

    @Test
    @DisplayName("Exiling more mana value than X deals only X damage")
    void choosingLessEvidenceThanTheExiledManaValueDealsOnlyTheChosenDamage() {
        Card evidence = new IncineratorOfTheGuilty();
        harness.setGraveyard(player1, List.of(evidence));
        Permanent incinerator = addCreatureReady(player1, new IncineratorOfTheGuilty());
        incinerator.setAttacking(true);
        Permanent opposingDragon = addCreatureReady(player2, new IncineratorOfTheGuilty());

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            resolveCombat();
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();
            harness.handleXValueChosen(player1, 1);
            harness.handleMultipleCardsChosen(player1, List.of(evidence.getId()));
            harness.passBothPriorities();

            assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(evidence);
            assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(evidence.getId()));
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingDragon);
            assertThat(opposingDragon.getMarkedDamage()).isEqualTo(1);
            assertThat(incinerator.getMarkedDamage()).isZero();
        });
    }

    @Test
    @DisplayName("Once collecting evidence X is agreed, the evidence chosen must reach X and no damage is dealt before")
    void agreedEvidenceCannotBeLeftEmpty() {
        Card evidence = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(evidence));
        Permanent incinerator = addCreatureReady(player1, new IncineratorOfTheGuilty());
        incinerator.setAttacking(true);
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());

        resolveCombat();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 2);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("enough total mana value");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(evidence);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bear);
    }

    @Test
    @DisplayName("Collecting evidence 0 still triggers the reflexive damage ability")
    void collectingZeroEvidenceCreatesASeparateDamageTrigger() {
        Permanent incinerator = addCreatureReady(player1, new IncineratorOfTheGuilty());
        incinerator.setAttacking(true);

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> {
            resolveCombat();
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
            if (gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class) != null) {
                harness.handleXValueChosen(player1, 0);
            }

            assertThat(gd.stack).hasSize(1);
            harness.passBothPriorities();
            assertThat(gd.stack).isEmpty();
            harness.assertLife(player2, 14);
        });
    }
}
