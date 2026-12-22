package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DidntSayPlease;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SnapcasterMage;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BanishIntoFable.class, BidentOfThassa.class, DidntSayPlease.class, GrizzlyBears.class,
        HistoryOfBenalia.class, Island.class, Ornithopter.class, SnapcasterMage.class})
class BanishIntoFableTest extends BaseCardTest {

    @Test
    @DisplayName("Returns the target to its owner's hand and creates one Knight")
    void returnsTargetAndCreatesKnight() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareSpell();

        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @DisplayName("Controlling an artifact and an enchantment makes two copies, each with a new target")
    void copiesOnceForArtifactAndTwiceForArtifactAndEnchantment() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent firstCopyTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondCopyTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.addToBattlefield(player1, new HistoryOfBenalia());
        prepareSpell();

        harness.castInstant(player1, 0, originalTarget.getId());
        // "Copy it if …, then copy it if …" is one ability (CR 603.3): both copies are made as it resolves.
        assertThat(gd.stack).filteredOn(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .hasSize(1);
        harness.passBothPriorities();
        chooseNewTargetForCopy(firstCopyTarget);
        chooseNewTargetForCopy(secondCopyTarget);
        assertThat(gd.stack).filteredOn(StackEntry::isCopy).hasSize(2);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Knight")).hasSize(3);
        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .filteredOn(card -> card.getName().equals("Grizzly Bears"))
                .hasSize(3);
    }

    @Test
    @DisplayName("Makes no copy if the artifact is gone when the triggered ability resolves")
    void checksCopyConditionsWhenTheTriggerResolves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        prepareSpell();

        harness.castInstant(player1, 0, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(artifact);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @DisplayName("Can't target a land")
    void onlyTargetsNonlandPermanents() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Island());
        prepareSpell();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Makes one copy if an artifact arrives after the spell was cast but before the ability resolves")
    void artifactGainedBeforeTheTriggerResolvesMakesACopy() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent copyTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareSpell();

        harness.castInstant(player1, 0, originalTarget.getId());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.passBothPriorities();
        chooseNewTargetForCopy(copyTarget);
        assertThat(gd.stack).filteredOn(StackEntry::isCopy).hasSize(1);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Knight")).hasSize(2);
        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("Makes one copy if you control an enchantment but no artifact")
    void copiesOnceForEnchantmentAlone() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent copyTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new HistoryOfBenalia());
        prepareSpell();

        harness.castInstant(player1, 0, originalTarget.getId());
        harness.passBothPriorities();
        chooseNewTargetForCopy(copyTarget);
        assertThat(gd.stack).filteredOn(StackEntry::isCopy).hasSize(1);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Knight")).hasSize(2);
        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("One permanent that is both an artifact and an enchantment makes two copies")
    void artifactEnchantmentMakesTwoCopies() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent firstCopyTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondCopyTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new BidentOfThassa());
        prepareSpell();

        harness.castInstant(player1, 0, originalTarget.getId());
        harness.passBothPriorities();
        chooseNewTargetForCopy(firstCopyTarget);
        chooseNewTargetForCopy(secondCopyTarget);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Knight")).hasSize(3);
        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("An opponent's artifact and enchantment don't make copies")
    void opponentsPermanentsDoNotMakeCopies() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new BidentOfThassa());
        prepareSpell();

        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @DisplayName("If the copy keeps the target, the original has no legal target left and creates no Knight")
    void originalWithIllegalTargetCreatesNoKnight() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new Ornithopter());
        prepareSpell();

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Banish into Fable");
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @DisplayName("Still makes the copy if the original spell was countered before the ability resolves")
    void copiesEvenIfTheOriginalWasCountered() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new Ornithopter());
        BanishIntoFable spell = new BanishIntoFable();
        harness.setHand(player1, List.of(spell));
        addSpellMana();
        harness.setHand(player2, List.of(new DidntSayPlease()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0, target.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());
        harness.assertInGraveyard(player1, "Banish into Fable");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    @Test
    @DisplayName("The copy ability doesn't trigger when the spell is cast from the graveyard")
    void doesNotTriggerWhenCastFromGraveyard() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new BidentOfThassa());
        BanishIntoFable spell = new BanishIntoFable();
        harness.setGraveyard(player1, List.of(spell));
        harness.castFromHand(player1, new SnapcasterMage(), "{1}{U}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(spell.getId()));
        harness.passBothPriorities();
        addSpellMana();

        harness.castFlashback(player1, 0, target.getId());
        assertThat(gd.stack).hasSize(1)
                .noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
        resolveAllTriggers();

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new BanishIntoFable()));
        addSpellMana();
    }

    private void addSpellMana() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }

    private void chooseNewTargetForCopy(Permanent target) {
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
    }
}
