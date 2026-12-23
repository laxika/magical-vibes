package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.g.GiantKiller;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.TheFourthDoctor;
import com.github.laxika.magicalvibes.cards.t.ThinkingCap;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.CastPermissionView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AssembleThePlayers.class, GrizzlyBears.class, SerraAngel.class, DogWalker.class, Aluren.class,
        DryadArbor.class, GiantKiller.class, Memnite.class, TheFourthDoctor.class, ThinkingCap.class})
class AssembleThePlayersTest extends BaseCardTest {

    @Test
    @DisplayName("Casts a creature with power 2 or less from the top of the library")
    void castsEligibleCreatureFromLibraryTop() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("Rejects a creature with power greater than 2")
    void rejectsCreatureWithPowerGreaterThanTwo() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        SerraAngel angel = new SerraAngel();
        harness.setLibrary(player1, List.of(angel));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(angel);
    }

    @Test
    @DisplayName("Allows only one matching creature cast from the top each turn")
    void allowsOnlyOneMatchingCreatureCastEachTurn() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveFromLibraryTop(player1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
    }

    @Test
    void onlyControllerCanLookAtIneligibleTopCardWithoutMana() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.setLibrary(player1, List.of(new SerraAngel()));
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Serra Angel"));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains("Serra Angel"));
    }

    @Test
    void canStillLookAfterUsingCastingPermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveFromLibraryTop(player1);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Serra Angel"));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains("Serra Angel"));
    }

    @Test
    void rejectsNoncreatureSpell() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        AssembleThePlayers topCard = new AssembleThePlayers();
        harness.setLibrary(player1, List.of(topCard));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
    }

    @Test
    void doesNotGrantFlash() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    void eachCopyGrantsAnIndependentCastingPermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        GrizzlyBears third = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second, third));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveFromLibraryTop(player1);
        harness.castAndResolveFromLibraryTop(player1);

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(2);
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
    }

    @Test
    void castingPermissionResetsOnTheNextTurn() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears drawn = new GrizzlyBears();
        GrizzlyBears next = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, drawn, next));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveFromLibraryTop(player1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveFromLibraryTop(player1);

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void alternativeManaCostStillUsesTheOncePerTurnPermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.addToBattlefield(player1, new Aluren());
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second));

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
    }

    @Test
    void offersDisguiseFromLibraryEvenWhenFaceUpPowerExceedsTwo() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.setLibrary(player1, List.of(new DogWalker()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"playableLibraryTopCards\":[{")
                        && message.contains("Dog Walker"));

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().castFaceDown(true).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Dog Walker")
                        && permanent.isFaceDown());
    }

    @Test
    @DisplayName("A face-down cast uses the once-per-turn permission")
    void faceDownCastUsesTheOncePerTurnPermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new DogWalker(), bears));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.GREEN, 1);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().castFaceDown(true).build());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("A land creature can't be played from the top of the library")
    void rejectsLandCreature() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        DryadArbor arbor = new DryadArbor();
        harness.setLibrary(player1, List.of(arbor));

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(arbor);
    }

    @Test
    @DisplayName("An adventurer creature can be cast from the top, but not as its instant Adventure")
    void allowsAdventurerCreatureButNotItsAdventure() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        GiantKiller killer = new GiantKiller();
        harness.setLibrary(player1, List.of(killer));
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castAdventureFromLibraryTop(player1, angel.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(killer);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Giant Killer");
        harness.assertOnBattlefield(player2, "Serra Angel");
    }

    @Test
    @DisplayName("A cast that can't be paid for doesn't use the once-per-turn permission")
    void failedPaymentDoesNotUsePermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);

        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature cast through Assemble the Players leaves The Fourth Doctor's own permission available for another spell")
    void castLeavesAnotherPermanentsPermissionAvailable() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.addToBattlefield(player1, new TheFourthDoctor());
        harness.setLibrary(player1, List.of(new Memnite(), new ThinkingCap()));

        harness.castFromLibraryTop(player1);
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Memnite");

        // Only The Fourth Doctor allows this noncreature artifact.
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromLibraryTop(player1);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Thinking Cap");
    }

    @Test
    @DisplayName("The player chooses which permanent's permission a cast uses, and only that one is used up")
    void castUsesTheNamedPermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        Permanent doctor = harness.addToBattlefieldAndReturn(player1, new TheFourthDoctor());
        harness.setLibrary(player1, List.of(new Memnite(), new ThinkingCap()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards().getFirst().castPermissions())
                .extracting(CastPermissionView::label)
                .containsExactlyInAnyOrder("Assemble the Players", "The Fourth Doctor");

        harness.castThrough(doctor.getId().toString(), () -> harness.castFromLibraryTop(player1));
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Memnite");

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1)).isInstanceOf(IllegalStateException.class);

        // Assemble the Players' own permission is still there for another creature.
        harness.setLibrary(player1, List.of(new Memnite()));
        harness.castFromLibraryTop(player1);
        resolveAllTriggers();
        assertThat(countPermanents(player1, "Memnite")).isEqualTo(2);
    }

    @Test
    @DisplayName("A cast can't name a permission that doesn't cover the card")
    void namedPermissionMustCoverTheCard() {
        Permanent assemble = harness.addToBattlefieldAndReturn(player1, new AssembleThePlayers());
        harness.addToBattlefield(player1, new TheFourthDoctor());
        ThinkingCap cap = new ThinkingCap();
        harness.setLibrary(player1, List.of(cap));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castThrough(assemble.getId().toString(),
                () -> harness.castFromLibraryTop(player1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("doesn't let the card be cast");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(cap);
    }

    @Test
    @DisplayName("Two copies each let one creature be cast from the top each turn")
    void eachCopyGivesItsOwnPermission() {
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.addToBattlefield(player1, new AssembleThePlayers());
        harness.setLibrary(player1, List.of(new Memnite(), new Memnite(), new Memnite()));

        harness.castAndResolveFromLibraryTop(player1);
        harness.castAndResolveFromLibraryTop(player1);

        assertThat(countPermanents(player1, "Memnite")).isEqualTo(2);
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1)).isInstanceOf(IllegalStateException.class);
    }
}
