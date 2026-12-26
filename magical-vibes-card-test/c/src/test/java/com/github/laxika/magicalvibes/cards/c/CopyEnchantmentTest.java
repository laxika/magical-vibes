package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.v.Vault13DwellersJourney;
import com.github.laxika.magicalvibes.cards.g.GrandEntrywayElegantRotunda;
import com.github.laxika.magicalvibes.cards.a.AnimateDead;
import com.github.laxika.magicalvibes.cards.a.AcademyDrake;
import com.github.laxika.magicalvibes.cards.l.LightOfSanction;
import com.github.laxika.magicalvibes.cards.f.FaithsFetters;
import com.github.laxika.magicalvibes.cards.t.TimeOfIce;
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

@CardUsed({CopyEnchantment.class, LightOfSanction.class, CarvenCaryatid.class, Char.class, FaithsFetters.class,
        TimeOfIce.class, AcademyDrake.class})
class CopyEnchantmentTest extends BaseCardTest {

    @Test
    @DisplayName("May enter as a copy of an enchantment on the battlefield")
    void copiesAnEnchantment() {
        Permanent light = harness.addToBattlefieldAndReturn(player2, new LightOfSanction());
        Permanent creature = addCreatureReady(player1, new CarvenCaryatid());
        CopyEnchantment copy = new CopyEnchantment();
        castCopyEnchantment(copy);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, light.getId());

        castCharAt(creature);

        assertThat(creature.getMarkedDamage()).isZero();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Declining to copy leaves the enchantment unchanged")
    void declinesToCopy() {
        harness.addToBattlefield(player2, new LightOfSanction());
        Permanent creature = addCreatureReady(player1, new CarvenCaryatid());
        CopyEnchantment copy = new CopyEnchantment();
        castCopyEnchantment(copy);

        harness.handleMayAbilityChosen(player1, false);

        castCharAt(creature);

        assertThat(creature.getMarkedDamage()).isEqualTo(4);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Enters normally when no enchantment is on the battlefield")
    void entersNormallyWhenNoEnchantmentIsOnTheBattlefield() {
        harness.addToBattlefield(player2, new CarvenCaryatid());
        CopyEnchantment copy = new CopyEnchantment();

        castCopyEnchantment(copy);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findCopy(copy)).isNotNull();
    }

    @Test
    @DisplayName("Copying an Aura chooses a new attachment and triggers its enters ability")
    void copiesAuraWithNewAttachmentAndEntersTrigger() {
        Permanent originalRecipient = harness.addToBattlefieldAndReturn(player2, new CarvenCaryatid());
        Permanent newRecipient = harness.addToBattlefieldAndReturn(player1, new CarvenCaryatid());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new FaithsFetters());
        aura.setAttachedTo(originalRecipient.getId());
        CopyEnchantment copy = new CopyEnchantment();

        castCopyEnchantment(copy);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, aura.getId());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, newRecipient.getId());
        harness.passBothPriorities();

        assertThat(findCopy(copy).getAttachedTo()).isEqualTo(newRecipient.getId());
        assertThat(findCopy(copy).isCast()).isTrue();
        assertThat(aura.getAttachedTo()).isEqualTo(originalRecipient.getId());
        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("A copied Saga's chapter keeps its target restriction")
    void copiedSagaChapterKeepsItsTargetRestriction() {
        harness.addToBattlefield(player2, new TimeOfIce());
        Permanent ownDrake = harness.addToBattlefieldAndReturn(player1, new AcademyDrake());
        Permanent opponentDrake = harness.addToBattlefieldAndReturn(player2, new AcademyDrake());
        CopyEnchantment copy = new CopyEnchantment();
        castCopyEnchantment(copy);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, findPermanent(player2, "Time of Ice").getId());

        // Its first lore counter, added after the draw step, triggers the copy's chapter I.
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        // The copy's chapter I is "Tap target creature an opponent controls" (CR 707.2).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(opponentDrake.getId())
                .doesNotContain(ownDrake.getId());
    }

    private void castCharAt(Permanent target) {
        harness.setHand(player1, List.of(new Char()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void castCopyEnchantment(CopyEnchantment copy) {
        harness.castFromHand(player1, copy, "{2}{U}");
        harness.passBothPriorities();
    }

    private Permanent findCopy(CopyEnchantment copy) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(copy.getId()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @CardUsed({AnimateDead.class})
    @DisplayName("Copying Animate Dead, it enchants the creature card its controller chooses in a graveyard (CR 303.4f)")
    void copyOfAnimateDeadEnchantsAGraveyardCard() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new AnimateDead());
        Permanent enchanted = harness.addToBattlefieldAndReturn(player2, new AcademyDrake());
        original.setAttachedTo(enchanted.getId());
        harness.setGraveyard(player2, List.of(new CarvenCaryatid(), new AcademyDrake()));
        CopyEnchantment copy = new CopyEnchantment();
        castCopyEnchantment(copy);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());

        harness.handleGraveyardCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(findCopy(copy).getAttachedTo())
                .isEqualTo(findPermanent(player1, "Carven Caryatid").getId());
    }

    @Test
    @CardUsed(GrandEntrywayElegantRotunda.class)
    @DisplayName("A copy of a Room enters locked and its controller can unlock its doors")
    void copyOfARoomCanBeUnlocked() {
        Permanent room = harness.addToBattlefieldAndReturn(player2, new GrandEntrywayElegantRotunda());
        room.unlockRoomDoor(0);
        CopyEnchantment copy = new CopyEnchantment();
        castCopyEnchantment(copy);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, room.getId());
        Permanent copied = findCopy(copy);
        assertThat(copied.isRoomDoorUnlocked(0)).isFalse();

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.unlockRoomDoor(player1, gd.playerBattlefields.get(player1.getId()).indexOf(copied), 0);

        assertThat(copied.isRoomDoorUnlocked(0)).isTrue();
        assertThat(copied.isRoomDoorUnlocked(1)).isFalse();
    }

    @Test
    @CardUsed(Vault13DwellersJourney.class)
    @DisplayName("A copied Saga's chapter that targets another enchantment or creature can't target the copy itself")
    void copiedSagaChapterCannotTargetItself() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new Vault13DwellersJourney());
        CopyEnchantment copy = new CopyEnchantment();
        castCopyEnchantment(copy);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());

        // Its first lore counter, added after the draw step, triggers the copy's chapter I.
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(original.getId())
                .doesNotContain(findCopy(copy).getId());
    }
}
