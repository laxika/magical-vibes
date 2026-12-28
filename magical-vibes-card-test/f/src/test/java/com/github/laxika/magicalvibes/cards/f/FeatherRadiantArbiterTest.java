package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.d.Dominate;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Hammerhand;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FeatherRadiantArbiter.class, GiantGrowth.class, GrizzlyBears.class, Hammerhand.class, Dominate.class, SerraAngel.class,
        Mountain.class})
class FeatherRadiantArbiterTest extends BaseCardTest {

    @Test
    @DisplayName("Pays {2} for each chosen creature and copies the spell onto each")
    void choosesCreaturesPaysPerCreatureAndCopiesSpell() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent firstBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castAndResolveInstant(player1, 0, feather.getId());

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(firstBear.getId(), secondBear.getId());
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultiplePermanentsChosen(player1, List.of(firstBear.getId(), secondBear.getId()));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).filteredOn(StackEntry::isCopy)
                .extracting(StackEntry::getTargetId)
                .containsExactlyInAnyOrder(firstBear.getId(), secondBear.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, feather)).isEqualTo(7);
        assertThat(gqs.getEffectivePower(gd, firstBear)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, secondBear)).isEqualTo(5);
    }

    @Test
    @DisplayName("A copy of a permanent spell becomes a token")
    void permanentSpellCopyBecomesToken() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Hammerhand()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castEnchantment(player1, 0, feather.getId());
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));

        assertThat(gd.stack).filteredOn(StackEntry::isCopy)
                .singleElement()
                .satisfies(copy -> assertThat(copy.getTargetId()).isEqualTo(bear.getId()));

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> {
                    assertThat(permanent.getCard().getName()).isEqualTo("Hammerhand");
                    assertThat(permanent.getCard().isToken()).isTrue();
                    assertThat(permanent.getAttachedTo()).isEqualTo(bear.getId());
                });
    }

    @Test
    @DisplayName("Does not trigger for a spell that targets another creature")
    void doesNotTriggerForSpellTargetingAnotherCreature() {
        harness.addToBattlefield(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, bear.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
    }

    @Test
    @DisplayName("Choosing no creature pays nothing and copies nothing")
    void canDeclineCopiesWithoutPayingMana() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, feather.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, feather)).isEqualTo(7);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
    }

    @Test
    @DisplayName("May copy the spell onto an opponent's creature")
    void canCopyOntoOpponentsCreature() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveInstant(player1, 0, feather.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, feather)).isEqualTo(7);
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(5);
    }

    @Test
    @DisplayName("Offers only the creatures the spell could target with its X")
    void evaluatesCopyTargetRestrictionsUsingChosenX() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player1, List.of(new Dominate()));
        harness.addMana(player1, ManaColor.BLUE, 8);

        harness.castInstant(player1, 0, 3, feather.getId());
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(bear.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(bear.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(bear.getId()));
    }

    @Test
    @DisplayName("The {2} for each creature may be paid with mana abilities activated while choosing")
    void perCreatureCostMayBePaidWithManaAbilities() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent firstMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent secondMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, feather.getId());

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(bear.getId());
        assertThat(choice.maxCount()).isEqualTo(1);

        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        gs.tapPermanent(gd, player1, battlefield.indexOf(firstMountain), null);
        gs.tapPermanent(gd, player1, battlefield.indexOf(secondMountain), null);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).filteredOn(StackEntry::isCopy)
                .extracting(StackEntry::getTargetId)
                .containsExactly(bear.getId());
    }

    @Test
    @DisplayName("An answer the mana pool doesn't pay is rejected and the choice stays open")
    void answerThePoolCannotPayIsRejected() {
        Permanent feather = harness.addToBattlefieldAndReturn(player1, new FeatherRadiantArbiter());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, feather.getId());

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
    }
}
