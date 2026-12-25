package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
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

@CardUsed({AssimilationAegis.class, Disenchant.class, ElvishVisionary.class, GrizzlyBears.class, HillGiant.class})
class AssimilationAegisTest extends BaseCardTest {

    @Test
    @DisplayName("The enters ability may be put on the stack with no target and then exiles nothing")
    void mayChooseNoTarget() {
        Permanent creature = addCreatureReady(player2, new HillGiant());
        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AssimilationAegis(), "{1}{W}{U}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Assimilation Aegis");
    }

    @Test
    @DisplayName("The target isn't exiled if the Equipment left the battlefield before the enters ability resolves")
    void targetStaysWhenEquipmentLeavesBeforeEntersAbilityResolves() {
        Permanent creature = addCreatureReady(player2, new HillGiant());
        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AssimilationAegis(), "{1}{W}{U}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));

        disenchant(findPermanent(player1, "Assimilation Aegis"));
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Assimilation Aegis");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The creature doesn't become a copy if the Equipment left the battlefield before the attach ability resolves")
    void noCopyWhenEquipmentLeavesBeforeAttachAbilityResolves() {
        Permanent exiledTarget = addCreatureReady(player2, new HillGiant());
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = castAndExile(exiledTarget);
        equip(aegis, host);
        assertThat(gd.stack).hasSize(1);

        disenchant(aegis);
        resolveAllTriggers();

        assertThat(host.getCard().getName()).isEqualTo("Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("A noncreature card exiled with the Equipment can't be copied")
    void noncreatureCardIsNotCopied() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = harness.addToBattlefieldAndReturn(player1, new AssimilationAegis());
        gd.addToExile(player1.getId(), new Disenchant(), aegis.getId());

        equip(aegis, host);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(aegis.getAttachedTo()).isEqualTo(host.getId());
        assertThat(host.getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("A creature card exiled by something else isn't copied")
    void creatureCardExiledByAnotherEffectIsNotCopied() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = harness.addToBattlefieldAndReturn(player1, new AssimilationAegis());
        gd.addToExile(player1.getId(), new HillGiant());

        equip(aegis, host);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(host.getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("Becoming a copy keeps the creature's counters and doesn't trigger the copied enters ability")
    void copyKeepsCountersAndDoesNotEnter() {
        Permanent exiledTarget = addCreatureReady(player2, new ElvishVisionary());
        Permanent host = addCreatureReady(player1, new HillGiant());
        host.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        exiledTarget.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        Permanent aegis = castAndExile(exiledTarget);
        int handSize = gd.playerHands.get(player1.getId()).size();

        equip(aegis, host);
        resolveAllTriggers();

        assertThat(host.getCard().getName()).isEqualTo("Elvish Visionary");
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize);
    }

    private void equip(Permanent aegis, Permanent host) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, host.getId());
        harness.passBothPriorities();
    }

    private void disenchant(Permanent target) {
        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    @Test
    @DisplayName("Exiles the target creature until the Equipment leaves the battlefield")
    void entersAndExilesUpToOneTargetCreatureUntilItLeaves() {
        Permanent exiledTarget = addCreatureReady(player2, new HillGiant());
        Permanent aegis = castAndExile(exiledTarget);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(exiledTarget);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(exiledTarget.getOriginalCard());

        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, aegis.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(aegis);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getOriginalCard().getId()
                        .equals(exiledTarget.getOriginalCard().getId()));
    }

    @Test
    @DisplayName("The equipped creature is a copy of the exiled card until the Equipment moves to another creature")
    void attachedCreatureBecomesCopyAndRevertsWhenReequipped() {
        Permanent exiledTarget = addCreatureReady(player2, new HillGiant());
        Permanent firstHost = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondHost = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = castAndExile(exiledTarget);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, firstHost.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, firstHost)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, firstHost)).isEqualTo(3);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, secondHost.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, firstHost)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, firstHost)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, secondHost)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, secondHost)).isEqualTo(3);
    }

    @Test
    @DisplayName("With several creature cards exiled, the controller chooses one as the attach ability resolves")
    void choosesAmongMultipleCreatureCardsWhenTheTriggerResolves() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = harness.addToBattlefieldAndReturn(player1, new AssimilationAegis());
        HillGiant first = new HillGiant();
        GrizzlyBears second = new GrizzlyBears();
        gd.addToExile(player1.getId(), first, aegis.getId());
        gd.addToExile(player1.getId(), second, aegis.getId());

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, host.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));

        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(3);
    }

    @Test
    @DisplayName("Equipping the creature it is already attached to doesn't end the copy")
    void equippingTheSameCreatureDoesNotEndItsCopyEffect() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = castAndExile(target);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, host.getId());
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, host.getId());
        resolveAllTriggers();

        assertThat(aegis.getAttachedTo()).isEqualTo(host.getId());
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(3);
    }

    @Test
    @DisplayName("With no creature card exiled, the equipped creature stays as it was")
    void attachingWithoutAnExiledCreatureDoesNotChangeTheHost() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = harness.addToBattlefieldAndReturn(player1, new AssimilationAegis());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, host.getId());
        resolveAllTriggers();

        assertThat(aegis.getAttachedTo()).isEqualTo(host.getId());
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(2);
    }

    @Test
    @DisplayName("Destroying the Equipment ends the copy and returns the exiled creature")
    void destroyingEquipmentEndsTheCopyAndReturnsTheExiledCreature() {
        Permanent target = addCreatureReady(player2, new HillGiant());
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent aegis = castAndExile(target);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(aegis),
                null, host.getId());
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(3);

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, aegis.getId());

        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(2);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target.getOriginalCard());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getOriginalCard().getId().equals(target.getOriginalCard().getId()));
    }

    private Permanent castAndExile(Permanent target) {
        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AssimilationAegis(), "{1}{W}{U}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof AssimilationAegis)
                .findFirst()
                .orElseThrow();
    }
}
