package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CeruleanWisps;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.TextChangeEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AureliaExemplarOfJustice.class, CeruleanWisps.class, FugitiveWizard.class, GiantGrowth.class,
        GoblinPiker.class, GrizzlyBears.class, SavannahLions.class, Unsummon.class})
class AureliaExemplarOfJusticeTest extends BaseCardTest {

    @Test
    @DisplayName("Mentor targets only an attacking creature with lesser power")
    void mentorTargetsAttackingCreatureWithLesserPower() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent attackingWizard = addCreatureReady(player1, new FugitiveWizard());
        Permanent nonAttackingWizard = addCreatureReady(player1, new FugitiveWizard());
        Permanent equalPowerCreature = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1, 3));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(attackingWizard.getId());

        harness.handlePermanentChosen(player1, attackingWizard.getId());
        resolveAllTriggers();

        assertThat(attackingWizard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(nonAttackingWizard.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(equalPowerCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Beginning of combat gives a red creature +2/+0 and trample")
    void beginningOfCombatBoostsRedCreature() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new GoblinPiker());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Beginning of combat gives a white creature +2/+0 and vigilance")
    void beginningOfCombatBoostsWhiteCreature() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new SavannahLions());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Beginning of combat can be declined and targets only creatures you control")
    void beginningOfCombatTargetIsOptionalAndControlled() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());

        advanceToCombat(player1);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(ownCreature.getId()).doesNotContain(opponentCreature.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Aurelia can target herself and receives both keywords only until end of turn")
    void beginningOfCombatCanBoostSelfUntilEndOfTurn() {
        Permanent aurelia = addCreatureReady(player1, new AureliaExemplarOfJustice());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(aurelia.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, aurelia)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, aurelia)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, aurelia, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, aurelia, Keyword.VIGILANCE)).isTrue();

        if (gd.interaction.activeInteraction() instanceof com.github.laxika.magicalvibes.model.PendingInteraction.AttackerDeclaration) {
            gs.declareAttackers(gd, player1, List.of(), null, null);
        }
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, aurelia)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, aurelia, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, aurelia, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("A creature that is neither red nor white still gets the power boost")
    void beginningOfCombatBoostsGreenCreatureWithoutKeywords() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Aurelia does not trigger at the beginning of the opponent's combat")
    void beginningOfCombatDoesNotTriggerForOpponent() {
        Permanent aurelia = addCreatureReady(player1, new AureliaExemplarOfJustice());

        advanceToCombat(player2);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, aurelia)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, aurelia, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, aurelia, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Mentor adds no counter if the target's power becomes too large before resolution")
    void mentorRechecksPowerAtResolution() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new FugitiveWizard());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            harness.handlePermanentChosen(player1, target.getId());
            harness.castInstant(player1, 0, target.getId());
            resolveAllTriggers();
        });

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Changed from red to green, beginning of combat gives a green creature +2/+0 and trample")
    void textChangedBeginningOfCombatReadsTheNewColorWord() {
        Permanent aurelia = addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        gd.addEffectOnPermanent(null, null, player1.getId(), new TextChangeEffect("red", "green"),
                aurelia.getId(), Duration.PERMANENT);

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Mentor uses Aurelia's last known power, counters included, after she leaves the battlefield")
    void mentorUsesLastKnownPowerAfterAureliaLeaves() {
        Permanent aurelia = addCreatureReady(player1, new AureliaExemplarOfJustice());
        aurelia.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Unsummon()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            harness.handlePermanentChosen(player1, target.getId());
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.castAndResolveInstant(player1, 0, aurelia.getId());
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(aurelia);
            resolveAllTriggers();
        });

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature keeps trample after the ability resolves even if it stops being red")
    void keepsBonusesWhenColorChangesAfterResolution() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new GoblinPiker());

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            advanceToCombat(player1);
            harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
            harness.passBothPriorities();
            harness.setHand(player1, List.of(new CeruleanWisps()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.castAndResolveInstant(player1, 0, target.getId());
        });

        assertThat(gqs.getEffectiveColors(gd, target)).containsExactly(CardColor.BLUE);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("A red creature made blue in response gets +2/+0 but no trample")
    void colorIsCheckedOnResolution() {
        addCreatureReady(player1, new AureliaExemplarOfJustice());
        Permanent target = addCreatureReady(player1, new GoblinPiker());

        harness.withAutoStop(TurnStep.BEGINNING_OF_COMBAT, () -> {
            advanceToCombat(player1);
            harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
            harness.setHand(player1, List.of(new CeruleanWisps()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.castAndResolveInstant(player1, 0, target.getId());
            resolveAllTriggers();
        });

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.VIGILANCE)).isFalse();
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }
}
