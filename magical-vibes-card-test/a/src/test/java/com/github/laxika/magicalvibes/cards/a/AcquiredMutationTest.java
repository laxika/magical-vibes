package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.SilentArbiter;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AcquiredMutation.class, GrizzlyBears.class, Boomerang.class, JaceBeleren.class, SilentArbiter.class})
class AcquiredMutationTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+2 and is goaded")
    void enchantedCreatureGetsBoostAndGoaded() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        attachMutation(player1, creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(als.attackRequirements(gd, creature).size()).isOne();
    }

    @Test
    @DisplayName("Attacking enchanted creature gives the defending player two rad counters")
    void attackingEnchantedCreatureGivesDefendingPlayerRadCounters() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        attachMutation(player1, creature);

        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(creature)));
        resolveAllTriggers();

        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(2);
        assertThat(gd.playerRadCounters.get(player1.getId())).isNull();
    }

    @Test
    @DisplayName("Resolving the Aura spell attaches it to an opponent's creature, which is boosted and goaded")
    void resolvingAuraAttachesToOpponentsCreature() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AcquiredMutation()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(creature.getId()).build());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Acquired Mutation").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(als.attackRequirements(gd, creature).size()).isOne();
    }

    @Test
    @DisplayName("An opponent's enchanted creature attacking the Aura's controller gives that controller the rad counters")
    void opponentsEnchantedCreatureGivesAuraControllerRadCounters() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        attachMutation(player1, creature);

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerRadCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerRadCounters.get(player2.getId())).isNull();
    }

    @Test
    @DisplayName("An attack by a creature that isn't enchanted gives no rad counters")
    void unenchantedCreatureAttackingDoesNotGiveRadCounters() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        enchanted.tap();
        addCreatureReady(player1, new GrizzlyBears());
        attachMutation(player1, enchanted);

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(gd.playerRadCounters).isEmpty();
    }

    @Test
    @DisplayName("The boost and the goad end when the Aura leaves the battlefield")
    void removingAuraEndsBoostAndGoad() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = attachMutation(player1, creature);
        bounce(aura);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        assertThat(als.attackRequirements(gd, creature).size()).isZero();
    }

    @Test
    @DisplayName("The attack trigger still gives rad counters after the Aura leaves the battlefield")
    void attackTriggerResolvesAfterAuraLeaves() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = attachMutation(player1, creature);
        declareAttackers(List.of(0));

        bounce(aura);
        resolveAllTriggers();

        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("The attack trigger still gives rad counters after the attacking creature leaves the battlefield")
    void attackTriggerResolvesAfterCreatureLeaves() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        attachMutation(player1, creature);
        declareAttackers(List.of(0));

        bounce(creature);
        resolveAllTriggers();

        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(2);
        assertThat(gd.playerRadCounters.get(player1.getId())).isNull();
    }

    @Test
    @DisplayName("Attacking a planeswalker gives its controller the rad counters")
    void attackingPlaneswalkerGivesItsControllerRadCounters() {
        attackPlaneswalker(false);
    }

    @Test
    @DisplayName("The attacked planeswalker's controller still gets the rad counters after the planeswalker leaves")
    void attackTriggerStillGivesRadCountersAfterAttackedPlaneswalkerLeaves() {
        attackPlaneswalker(true);
    }

    @Test
    @DisplayName("The enchanted creature's controller can't decline to attack with it")
    void enchantedCreatureMustAttack() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        attachMutation(player1, creature);

        assertThatThrownBy(() -> declareAttackers(player2, List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("A tapped enchanted creature doesn't have to attack")
    void tappedEnchantedCreatureDoesNotHaveToAttack() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        creature.tap();
        attachMutation(player1, creature);

        assertThatCode(() -> declareAttackers(player2, List.of())).doesNotThrowAnyException();
        assertThat(gd.playerRadCounters).isEmpty();
    }

    @Test
    @DisplayName("Auras of two players on one creature each boost it, goad it and give rad counters")
    void aurasOfDifferentPlayersStack() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        attachMutation(player1, creature);
        attachMutation(player2, creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(6);
        // Each goad: "attacks each combat if able"; player1's also "attacks a player other than player1 if able".
        assertThat(als.attackRequirements(gd, creature).size()).isEqualTo(3);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(4);
        assertThat(gd.playerRadCounters.get(player1.getId())).isNull();
    }

    @Test
    @DisplayName("A second Aura of the same player adds no attack requirement, so another goaded creature may be the lone attacker")
    void secondAuraOfSamePlayerAddsNoAttackRequirement() {
        addCreatureReady(player2, new SilentArbiter());
        Permanent twiceEnchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent onceEnchanted = addCreatureReady(player1, new GrizzlyBears());
        attachMutation(player2, twiceEnchanted);
        attachMutation(player2, twiceEnchanted);
        attachMutation(player2, onceEnchanted);

        assertThatCode(() -> declareAttackers(List.of(1))).doesNotThrowAnyException();
    }

    private void attackPlaneswalker(boolean bounceBeforeResolution) {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        attachMutation(player2, creature);
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        gs.declareAttackers(gd, player1, List.of(0), Map.of(0, planeswalker.getId()));
        if (bounceBeforeResolution) {
            bounce(planeswalker);
        }
        resolveAllTriggers();

        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(2);
        assertThat(gd.playerRadCounters.get(player1.getId())).isNull();
    }

    private void bounce(Permanent permanent) {
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstant(player1, 0, permanent.getId());
        harness.passBothPriorities();
        assertThat(gqs.findPermanentById(gd, permanent.getId())).isNull();
    }

    private Permanent attachMutation(com.github.laxika.magicalvibes.model.Player controller,
                                     Permanent creature) {
        Permanent aura = harness.addToBattlefieldAndReturn(controller, new AcquiredMutation());
        aura.setAttachedTo(creature.getId());
        return aura;
    }
}
