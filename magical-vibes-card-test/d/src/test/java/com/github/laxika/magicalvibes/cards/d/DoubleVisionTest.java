package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AetherGale;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.o.OnakkeOgre;
import com.github.laxika.magicalvibes.cards.r.Revitalize;
import com.github.laxika.magicalvibes.cards.s.ShiftingLoyalties;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TurnToSlag;
import com.github.laxika.magicalvibes.cards.v.VolcanicGeyser;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

@CardUsed({DoubleVision.class, AetherGale.class, Forest.class, GrizzlyBears.class, LightningBolt.class, Cancel.class,
        Millstone.class, OnakkeOgre.class, Revitalize.class, ShiftingLoyalties.class, Shock.class, TurnToSlag.class,
        VolcanicGeyser.class})
class DoubleVisionTest extends BaseCardTest {

    @Test
    @DisplayName("Copies the first instant or sorcery after ignoring an earlier creature spell")
    void copiesFirstInstantOrSorceryEachTurn() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
        harness.passBothPriorities();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack).filteredOn(StackEntry::isCopy).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger again for a second instant or sorcery in the same turn")
    void onlyTriggersForTheFirstInstantOrSorceryEachTurn() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .hasSize(1);
    }

    @Test
    void doesNotTriggerIfAnInstantWasCastBeforeItEntered() {
        harness.setHand(player1, List.of(new Shock(), new DoubleVision(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 7);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
    }

    @Test
    void decliningNewTargetsStillResolvesTheMandatoryCopy() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    void canChooseANewTargetWithoutChangingTheOriginal() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    void copiesSpellsWithoutTargets() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setLibrary(player1, List.of(new Shock(), new Shock(), new Shock()));
        harness.castFromHand(player1, new Revitalize(), "{1}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 26);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    void copiesTheChosenXValue() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setHand(player1, List.of(new VolcanicGeyser()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castInstant(player1, 0, 3, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 14);
    }

    @Test
    void copiesTheFirstSorceryAndCanRetargetIt() {
        harness.addToBattlefield(player1, new DoubleVision());
        var first = harness.addToBattlefieldAndReturn(player2, new OnakkeOgre());
        var second = harness.addToBattlefieldAndReturn(player2, new OnakkeOgre());
        harness.setHand(player1, List.of(new TurnToSlag()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castSorcery(player1, 0, first.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, second.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    void stillCopiesTheSpellAfterTheOriginalIsCountered() {
        harness.addToBattlefield(player1, new DoubleVision());
        var shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, shock.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    void opponentsSpellDoesNotTriggerOrConsumeTheControllersFirstSpell() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, player1.getId());
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);
        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .hasSize(1);
    }

    @Test
    void triggersAgainOnTheOpponentsTurn() {
        harness.addToBattlefield(player1, new DoubleVision());
        harness.setLibrary(player2, List.of(new Shock(), new Shock()));
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.ensurePriority(player1);
        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .hasSize(1);
    }

    @Test
    @DisplayName("Offers new targets for a six-target copy promptly on a crowded board")
    void retargetsSixTargetCopyOnCrowdedBoard() {
        harness.addToBattlefield(player1, new DoubleVision());
        List<UUID> bears = addBears(7);
        List<UUID> forests = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            forests.add(harness.addToBattlefieldAndReturn(player2, new Forest()).getId());
        }
        castAetherGale(bears.subList(0, 6));

        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> harness.passBothPriorities());
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bears.get(6)).doesNotContainAnyElementsOf(forests);
        assertThat(choice.validPlayerIds()).isEmpty();

        harness.handlePermanentChosen(player1, bears.get(6));
        declineRemainingTargetChanges();

        assertThat(copyTargets()).containsExactly(
                bears.get(6), bears.get(1), bears.get(2), bears.get(3), bears.get(4), bears.get(5));
    }

    @Test
    @DisplayName("Lets a multi-target copy swap two of its targets")
    void swapsTwoTargetsOfCopy() {
        harness.addToBattlefield(player1, new DoubleVision());
        List<UUID> bears = addBears(6);
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castAetherGale(bears);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(bears.get(1))
                .doesNotContain(forest.getId());

        harness.handlePermanentChosen(player1, bears.get(1));
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.get(0));
        declineRemainingTargetChanges();

        assertThat(copyTargets()).containsExactly(
                bears.get(1), bears.get(0), bears.get(2), bears.get(3), bears.get(4), bears.get(5));
    }

    @Test
    @DisplayName("Declining the second half of a swap still asks for that target's new target")
    void secondHalfOfSwapMustChange() {
        harness.addToBattlefield(player1, new DoubleVision());
        List<UUID> bears = addBears(6);
        castAetherGale(bears);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.get(1));

        harness.handleMayAbilityChosen(player1, false);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).contains(bears.get(0)).doesNotContain(bears.get(1));
        harness.handlePermanentChosen(player1, bears.get(0));
        declineRemainingTargetChanges();

        assertThat(copyTargets()).containsExactly(
                bears.get(1), bears.get(0), bears.get(2), bears.get(3), bears.get(4), bears.get(5));
    }

    @Test
    @DisplayName("Lets the copy change a target while another of its targets has left the battlefield")
    void changesTargetBesideATargetThatLeft() {
        harness.addToBattlefield(player1, new DoubleVision());
        List<UUID> bears = addBears(7);
        castAetherGale(bears.subList(0, 6));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, bears.get(5));
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(Permanent::getId)
                .doesNotContain(bears.get(5));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(bears.get(6));
        harness.handlePermanentChosen(player1, bears.get(6));
        declineRemainingTargetChanges();

        assertThat(copyTargets()).containsExactly(
                bears.get(6), bears.get(1), bears.get(2), bears.get(3), bears.get(4), bears.get(5));
    }

    @Test
    @DisplayName("Declining a target that a broken shared-type constraint needs changed still asks for its new target")
    void changeBreakingSharedCardTypeForcesTheOtherTargetToChange() {
        harness.addToBattlefield(player1, new DoubleVision());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ownMillstone = harness.addToBattlefieldAndReturn(player1, new Millstone());
        Permanent theirMillstone = harness.addToBattlefieldAndReturn(player2, new Millstone());
        harness.setHand(player1, List.of(new ShiftingLoyalties()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castSorcery(player1, 0, List.of(ownBears.getId(), theirBears.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, ownMillstone.getId());

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(theirMillstone.getId());
        harness.handlePermanentChosen(player1, theirMillstone.getId());
        declineRemainingTargetChanges();

        assertThat(copyTargets()).containsExactly(ownMillstone.getId(), theirMillstone.getId());
    }

    @Test
    @DisplayName("The copy keeps the original's requirement that its targets share a card type")
    void copyKeepsSharedCardTypeRequirement() {
        Permanent doubleVision = harness.addToBattlefieldAndReturn(player1, new DoubleVision());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ownMillstone = harness.addToBattlefieldAndReturn(player1, new Millstone());
        harness.setHand(player1, List.of(new ShiftingLoyalties()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castSorcery(player1, 0, List.of(ownBears.getId(), theirBears.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .doesNotContain(doubleVision.getId(), ownMillstone.getId());
    }

    private List<UUID> addBears(int count) {
        List<UUID> bears = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            bears.add(harness.addToBattlefieldAndReturn(player2, new GrizzlyBears()).getId());
        }
        return bears;
    }

    private void castAetherGale(List<UUID> targets) {
        harness.setHand(player1, List.of(new AetherGale()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castSorcery(player1, 0, new ArrayList<>(targets));
    }

    private void declineRemainingTargetChanges() {
        while (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
        }
    }

    private List<UUID> copyTargets() {
        return gd.stack.stream().filter(StackEntry::isCopy).findFirst().orElseThrow().getDeclaredTargetIds();
    }
}
