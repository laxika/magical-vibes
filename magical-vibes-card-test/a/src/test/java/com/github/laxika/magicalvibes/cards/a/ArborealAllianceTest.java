package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WirewoodElf;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArborealAlliance.class, WirewoodElf.class, GrizzlyBears.class})
class ArborealAllianceTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Treefolk whose power and toughness are the X paid to cast it")
    void createsTreefolkUsingXPaidToCast() {
        castAlliance(2);

        Permanent treefolk = findPermanent(player1, "Treefolk");
        assertThat(gqs.getEffectivePower(gd, treefolk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, treefolk)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creates a 0/0 Treefolk that dies when it enters without being cast")
    void createsDyingTreefolkWhenNotCast() {
        harness.enterBattlefieldAndReturn(player1, new ArborealAlliance());
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treefolk")).isEmpty();
        harness.assertOnBattlefield(player1, "Arboreal Alliance");
    }

    @Test
    @DisplayName("The Treefolk dies immediately when X is 0")
    void treefolkDiesWhenXIsZero() {
        castAlliance(0);

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Treefolk")).isEmpty();
        harness.assertOnBattlefield(player1, "Arboreal Alliance");
    }

    @Test
    @DisplayName("Populates when an Elf attacks")
    void populatesWhenAnElfAttacks() {
        castAlliance(2);
        Permanent elf = addCreatureReady(player1, new WirewoodElf());

        declareAttackers(List.of(indexOf(elf)));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treefolk")).hasSize(2);
    }

    @Test
    @DisplayName("Populates only once when two Elves and a non-Elf attack together")
    void populatesOnceForSeveralElves() {
        castAlliance(2);
        Permanent firstElf = addCreatureReady(player1, new WirewoodElf());
        Permanent secondElf = addCreatureReady(player1, new WirewoodElf());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(indexOf(firstElf), indexOf(secondElf), indexOf(bears)));
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Treefolk")).hasSize(2);
    }

    @Test
    @DisplayName("Does not populate when no Elf attacks")
    void doesNotPopulateWhenNoElfAttacks() {
        castAlliance(2);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(indexOf(bears)));

        assertThat(findPermanents(player1, "Treefolk")).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger when only a non-Elf attacks while an Elf stays home")
    void doesNotTriggerForElfThatDoesNotAttack() {
        castAlliance(2);
        addCreatureReady(player1, new WirewoodElf());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(indexOf(bears)));

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Treefolk")).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger when an opponent attacks with an Elf")
    void doesNotTriggerForOpponentsElf() {
        castAlliance(2);
        addCreatureReady(player2, new WirewoodElf());

        declareAttackers(player2, List.of(0));

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Treefolk")).hasSize(1);
    }

    @Test
    @DisplayName("Creates nothing when its controller has no creature token to populate")
    void createsNothingWithoutCreatureToken() {
        harness.addToBattlefield(player1, new ArborealAlliance());
        Permanent elf = addCreatureReady(player1, new WirewoodElf());

        declareAttackers(List.of(indexOf(elf)));
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Its controller chooses which creature token to copy, and the copy keeps that token's X/X size")
    void choosesWhichTreefolkToCopy() {
        castAlliance(1);
        castAlliance(3);
        Permanent elf = addCreatureReady(player1, new WirewoodElf());
        Permanent large = findPermanents(player1, "Treefolk").stream()
                .filter(treefolk -> gqs.getEffectivePower(gd, treefolk) == 3)
                .findFirst().orElseThrow();

        declareAttackers(List.of(indexOf(elf)));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, large.getId());

        assertThat(findPermanents(player1, "Treefolk"))
                .extracting(treefolk -> gqs.getEffectivePower(gd, treefolk))
                .containsExactlyInAnyOrder(1, 3, 3);
    }

    @Test
    @DisplayName("The copied Treefolk doesn't copy counters or tapped status")
    void copyIgnoresCountersAndTappedStatus() {
        castAlliance(2);
        Permanent original = findPermanent(player1, "Treefolk");
        original.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        original.tap();
        Permanent elf = addCreatureReady(player1, new WirewoodElf());

        declareAttackers(List.of(indexOf(elf)));
        harness.passBothPriorities();

        Permanent copy = findPermanents(player1, "Treefolk").stream()
                .filter(treefolk -> !treefolk.getId().equals(original.getId()))
                .findFirst().orElseThrow();
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(2);
        assertThat(copy.isTapped()).isFalse();
        assertThat(copy.isAttacking()).isFalse();
    }

    private int indexOf(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private void castAlliance(int xValue) {
        harness.setHand(player1, List.of(new ArborealAlliance()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, xValue);
        harness.castArtifact(player1, 0, xValue);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
