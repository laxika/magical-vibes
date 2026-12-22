package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.j.JaceUnravelerOfSecrets;
import com.github.laxika.magicalvibes.cards.j.JustTheWind;
import com.github.laxika.magicalvibes.cards.q.QuilledWolf;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.t.TormentingVoice;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvacynsJudgment.class, QuilledWolf.class, RavensCrime.class,
        TormentingVoice.class, JaceUnravelerOfSecrets.class, JustTheWind.class})
class AvacynsJudgmentTest extends BaseCardTest {

    @Test
    @DisplayName("Cast for its mana cost, it divides 2 damage between a creature and a player")
    void dealsTwoDamageDividedAmongCreatureAndPlayer() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new QuilledWolf());
        int lifeBefore = gd.getLife(player2.getId());
        harness.setHand(player1, List.of(new AvacynsJudgment()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, Map.of(creature.getId(), 1, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Cast for its madness cost, it divides X damage, its X asked by the cast")
    void madnessDealsXDamageToChosenTarget() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new QuilledWolf());
        AvacynsJudgment judgment = new AvacynsJudgment();
        harness.setHand(player1, List.of(judgment));
        harness.setHand(player2, List.of(new RavensCrime()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        harness.handleXValueChosen(player1, 3);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Quilled Wolf");
        harness.assertInGraveyard(player2, "Quilled Wolf");
    }

    @Test
    @DisplayName("Cast for its mana cost, it can deal its 2 damage to a planeswalker")
    void normalCastCanDamagePlaneswalker() {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new JaceUnravelerOfSecrets());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new AvacynsJudgment()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, Map.of(planeswalker.getId(), 2));
        harness.passBothPriorities();

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Cast for its mana cost, it can't divide more than 2 damage by announcing an X")
    void normalCastCantAddAnnouncedXToItsDamage() {
        harness.setHand(player1, List.of(new AvacynsJudgment()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryForX(player1, 0, 3, Map.of(player2.getId(), 5)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A target that became illegal gets no damage and the other keeps its original share")
    void illegalTargetDoesNotChangeTheDivision() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new QuilledWolf());
        harness.setHand(player1, List.of(new AvacynsJudgment()));
        harness.setHand(player2, List.of(new JustTheWind()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, Map.of(creature.getId(), 1, player2.getId(), 1));
        harness.passPriority(player1);
        harness.castInstant(player2, 0, creature.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Quilled Wolf");
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertInGraveyard(player1, "Avacyn's Judgment");
    }

    @Test
    @DisplayName("Each target must be assigned at least 1 damage")
    void rejectsZeroDamageAssignedToATarget() {
        harness.setHand(player1, List.of(new AvacynsJudgment()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                Map.of(player1.getId(), 0, player2.getId(), 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cast for its madness cost with no mana left for X, it is cast with X 0 unasked and without targets")
    void madnessWithZeroXIsCastWithoutTargets() {
        prepareMadnessChoice(0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Avacyn's Judgment");
    }

    @Test
    @DisplayName("Cast for its madness cost, it divides X damage among several targets as its controller chooses")
    void madnessDividesXDamageAmongCreatureAndPlayer() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new QuilledWolf());
        prepareMadnessChoice(3);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 3);
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId(), player2.getId()));
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "2");
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Cast for its madness cost, it can deal its X damage to a planeswalker")
    void madnessCanTargetPlaneswalker() {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new JaceUnravelerOfSecrets());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        prepareMadnessChoice(3);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 3);

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        PendingInteraction.MultiPermanentChoice choice =
                (PendingInteraction.MultiPermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validIds()).contains(planeswalker.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(planeswalker.getId()));
        harness.passBothPriorities();

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Cast for its madness cost, it can deal all of its X damage to a player")
    void madnessDealsChosenXDamageToPlayer() {
        prepareMadnessChoice(3);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleXValueChosen(player1, 3);
        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertInGraveyard(player1, "Avacyn's Judgment");
    }

    @Test
    @DisplayName("Declining to cast it for its madness cost puts it into its owner's graveyard")
    void decliningMadnessPutsJudgmentIntoGraveyard() {
        prepareMadnessChoice(3);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Avacyn's Judgment");
        harness.assertLife(player2, 20);
    }

    private void prepareMadnessChoice(int x) {
        harness.setHand(player1, List.of(new TormentingVoice(), new AvacynsJudgment()));
        harness.setLibrary(player1, List.of(new QuilledWolf(), new QuilledWolf()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, x + 1);
        harness.castSorceryWithDiscard(player1, 0, 1);
        harness.passBothPriorities();
    }
}
