package com.github.laxika.magicalvibes.cards.a;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.s.ScroungingSkyray;
import com.github.laxika.magicalvibes.cards.c.ChimericIdol;
import com.github.laxika.magicalvibes.cards.h.HazyHomunculus;
import com.github.laxika.magicalvibes.cards.p.PygmyRazorback;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlexiZephyrMage.class, HazyHomunculus.class, PygmyRazorback.class, ChimericIdol.class, ScroungingSkyray.class})
class AlexiZephyrMageTest extends BaseCardTest {

    @Test
    @DisplayName("X has no upper limit, so 101 creatures can be returned")
    void returnsMoreThanOneHundredTargets() {
        addReadyMage();
        List<UUID> targets = IntStream.range(0, 101)
                .mapToObj(i -> addCreatureReady(player2, new PygmyRazorback()).getId())
                .toList();
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 102);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, 101, targets);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .filteredOn(card -> card.getName().equals("Pygmy Razorback")).hasSize(101);
    }

    @Test
    @DisplayName("Announcing a single target is refused when X is two")
    void singleTargetActivationStillRequiresExactlyXTargets() {
        addReadyMage();
        Permanent target = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A single announced target is returned when X is one")
    void singleTargetActivationWorksWhenXIsOne() {
        addReadyMage();
        Permanent target = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, 1, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Pygmy Razorback");
        harness.assertInHand(player2, "Pygmy Razorback");
    }

    @Test
    @DisplayName("Tapping and discarding two cards returns X target creatures to their owner's hand")
    void returnsXTargetCreaturesAndDiscardsTwoCards() {
        Permanent mage = addReadyMage();
        Permanent first = addCreatureReady(player2, new HazyHomunculus());
        Permanent second = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, 2, List.of(first.getId(), second.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Hazy Homunculus");
        harness.assertNotOnBattlefield(player2, "Pygmy Razorback");
        harness.assertInHand(player2, "Hazy Homunculus");
        harness.assertInHand(player2, "Pygmy Razorback");
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Pygmy Razorback", "Pygmy Razorback");
        assertThat(mage.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A creature you control but don't own returns to its owner's hand")
    void returnsAControlledCreatureToItsOwnersHand() {
        addReadyMage();
        Permanent target = addCreatureReady(player1, new PygmyRazorback());
        gd.stolenCreatures.put(target.getId(), player2.getId());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, 1, List.of(target.getId()));
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Pygmy Razorback");
        harness.assertInHand(player2, "Pygmy Razorback");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can't choose more targets than X")
    void cannotChooseMoreTargetsThanX() {
        addReadyMage();
        Permanent first = addCreatureReady(player2, new HazyHomunculus());
        Permanent second = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, 1, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't choose fewer targets than X")
    void cannotChooseFewerTargetsThanXWhenEnoughCreaturesAreAvailable() {
        addReadyMage();
        Permanent first = addCreatureReady(player2, new HazyHomunculus());
        addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, 2, List.of(first.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        addReadyMage();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ChimericIdol());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, 1, List.of(artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can be activated with X equal to zero and no targets, still paying every cost")
    void canActivateWithZeroTargets() {
        Permanent mage = addReadyMage();
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, 0, List.of());
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();

        assertThat(mage.isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Pygmy Razorback", "Pygmy Razorback");
    }

    @Test
    @DisplayName("Can't be activated with only one card in hand")
    void cannotActivateWithoutTwoCardsToDiscard() {
        addReadyMage();
        harness.setHand(player1, List.of(new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, 0, 0, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target and return itself")
    void canReturnItselfWhilePayingItsTapCost() {
        Permanent mage = addReadyMage();
        harness.setHand(player1, List.of(new PygmyRazorback(), new ChimericIdol()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, 1, List.of(mage.getId()));
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);

        assertThat(mage.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Pygmy Razorback", "Chimeric Idol");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Alexi, Zephyr Mage");
        harness.assertInHand(player1, "Alexi, Zephyr Mage");
    }

    @Test
    @DisplayName("Can't choose the same creature for two targets")
    void cannotChooseTheSameCreatureTwice() {
        addReadyMage();
        Permanent target = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, 2, List.of(target.getId(), target.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't be activated while tapped")
    void cannotActivateWhileTapped() {
        Permanent mage = addReadyMage();
        mage.tap();
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, 0, 0, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't be activated while summoning sick")
    void cannotActivateWithSummoningSickness() {
        harness.addToBattlefield(player1, new AlexiZephyrMage());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, 0, 0, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Colorless mana can't pay the blue part of the cost")
    void cannotPayTheBlueCostWithOnlyColorlessMana() {
        addReadyMage();
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(player1, 0, 0, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The two cards chosen for the cost are one discard, so a \"one or more cards\" ability triggers once")
    void twoCardDiscardCostIsOneDiscardEvent() {
        addReadyMage();
        Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
        Permanent target = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, 1, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.stack).filteredOn(entry -> skyray.getId().equals(entry.getSourcePermanentId())).hasSize(1);
        resolveAllTriggers();
        assertThat(skyray.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertInHand(player2, "Pygmy Razorback");
    }

    @Test
    @DisplayName("Still returns the remaining target when another target and Alexi have left the battlefield")
    void returnsRemainingTargetAfterAnotherTargetAndTheSourceLeave() {
        Permanent mage = addReadyMage();
        Permanent first = addCreatureReady(player2, new HazyHomunculus());
        Permanent second = addCreatureReady(player2, new PygmyRazorback());
        harness.setHand(player1, List.of(new PygmyRazorback(), new PygmyRazorback()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, 2, List.of(first.getId(), second.getId()));
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        gd.playerBattlefields.get(player2.getId()).remove(first);
        gd.playerBattlefields.get(player1.getId()).remove(mage);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Pygmy Razorback");
        harness.assertInHand(player2, "Pygmy Razorback");
        harness.assertNotInHand(player2, "Hazy Homunculus");
    }

    private Permanent addReadyMage() {
        return addCreatureReady(player1, new AlexiZephyrMage());
    }
}
