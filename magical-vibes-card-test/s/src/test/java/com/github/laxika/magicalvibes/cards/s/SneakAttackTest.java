package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.Guma;
import com.github.laxika.magicalvibes.cards.m.MeddlingMage;
import com.github.laxika.magicalvibes.cards.m.Mountain;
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

@CardUsed({ContainmentPriest.class, GrizzlyBears.class, SneakAttack.class, Guma.class, Mountain.class, Disenchant.class})
class SneakAttackTest extends BaseCardTest {

    @Test
    @DisplayName("Offers only creature cards in hand")
    void offersOnlyCreatures() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Mountain(), new Guma()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandChoice.class);
        assertThat(((PendingInteraction.HandChoice) gd.interaction.activeInteraction()).validIndices())
                .containsExactly(1);
    }

    @Test
    @DisplayName("Chosen creature enters with haste and is sacrificed at the next end step")
    void chosenCreatureEntersWithHasteAndIsSacrificedAtEndStep() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Guma()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        Permanent creature = findPermanent(player1, "Guma");
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
        assertThat(als.canAttack(gd, creature, gd.findControllerOf(creature))).isTrue();
        harness.assertOnBattlefield(player1, "Guma");

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.assertOnBattlefield(player1, "Guma");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Guma");
        harness.assertInGraveyard(player1, "Guma");
    }

    @Test
    @DisplayName("Sacrifices only the creature chosen by the ability")
    void sacrificesOnlyTheChosenCreature() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Guma(), new Guma()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.addToBattlefield(player1, new Guma());

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Guma")).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining leaves the creature in hand")
    void decliningLeavesCreatureInHand() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Guma()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Guma");
        harness.assertNotOnBattlefield(player1, "Guma");
    }

    @Test
    @DisplayName("Activation during an end step preserves haste through cleanup and waits for the next end step")
    void activationDuringEndStepWaitsForNextEndStep() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Guma()));
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.assertOnBattlefield(player1, "Guma");
        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Guma"), Keyword.HASTE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.END_STEP);
        harness.assertOnBattlefield(player1, "Guma");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Guma");
        harness.assertInGraveyard(player1, "Guma");
    }

    @Test
    @DisplayName("Accepting with no creature in hand completes without a card choice")
    void noCreatureInHandCompletesWithoutChoice() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Mountain()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Mountain");
    }

    @Test
    @DisplayName("Removing Sneak Attack in response does not stop its ability or delayed sacrifice")
    void abilityAndSacrificeSurviveSourceRemoval() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new Guma()));
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Sneak Attack"));
        harness.assertNotOnBattlefield(player1, "Sneak Attack");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Guma");
        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Guma"), Keyword.HASTE)).isTrue();
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Guma");
        harness.assertInGraveyard(player1, "Guma");
    }

    @Test
    @DisplayName("A creature that chooses as it enters still gains haste and is sacrificed at the end step")
    @CardUsed({MeddlingMage.class})
    void creatureThatChoosesAsItEnters() {
        harness.addToBattlefield(player1, new SneakAttack());
        harness.setHand(player1, List.of(new MeddlingMage()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, "Grizzly Bears");
        assertThat(gqs.hasKeyword(gd, findPermanent(player1, "Meddling Mage"), Keyword.HASTE)).isTrue();

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Meddling Mage");
    }

    @Test
    @DisplayName("A creature exiled instead of entering gains nothing and leaves no sacrifice waiting")
    void creatureExiledInsteadOfEntering() {
        harness.addToBattlefield(player2, new ContainmentPriest());
        harness.addToBattlefield(player1, new SneakAttack());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleHandCardChosen(player1, bears);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(bears);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");

        harness.passUntil(TurnStep.END_STEP);
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Sneak Attack");
    }
}
