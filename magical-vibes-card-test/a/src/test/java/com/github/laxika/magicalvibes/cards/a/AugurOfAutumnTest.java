package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CatharCommando;
import com.github.laxika.magicalvibes.cards.c.Consider;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.DemonOfCatastrophes;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InfernalGrasp;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.OrderOfMidnight;
import com.github.laxika.magicalvibes.cards.s.StitchedDrake;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AugurOfAutumn.class, Forest.class, GrizzlyBears.class, HillGiant.class, LlanowarElves.class,
        CatharCommando.class, Consider.class, StitchedDrake.class, DemonOfCatastrophes.class,
        InfernalGrasp.class, OrderOfMidnight.class})
class AugurOfAutumnTest extends BaseCardTest {

    @Test
    @DisplayName("Can play a land from the top of the library")
    void playsLandFromLibraryTop() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Coven allows casting a creature from the top of the library")
    void castsCreatureFromLibraryTopWithCoven() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("Cannot cast a creature from the top without Coven")
    void cannotCastCreatureFromLibraryTopWithoutCoven() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(bears);
    }

    @Test
    @DisplayName("Shows the top card only to its controller, even without coven or priority")
    void privatelyShowsTopCardWithoutCovenOrPriority() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.setLibrary(player1, List.of(new Consider()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Consider"));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains("Consider"));
    }

    @Test
    @DisplayName("Shows the new top card after a land is played from the library")
    void showsNewTopCardAfterPlayingLand() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.setLibrary(player1, List.of(new Forest(), new Consider()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromLibraryTop(player1);
        harness.clearMessages();
        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Consider"));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains("Consider"));
    }

    @Test
    @DisplayName("Playing a land from the library uses the land play for the turn")
    void doesNotGrantAdditionalLandPlay() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setLibrary(player1, List.of(first, second));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromLibraryTop(player1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot play a land from the library during upkeep")
    void cannotPlayLandDuringUpkeep() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
    }

    @Test
    @DisplayName("Three creatures with only two different powers do not enable coven")
    void threeCreaturesWithOnlyTwoDifferentPowersDoNotEnableCoven() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new LlanowarElves());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("An opponent's creatures do not count toward coven")
    void opponentsCreaturesDoNotEnableCoven() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.addToBattlefield(player2, new HillGiant());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("Coven compares powers including +1/+1 counters")
    void covenUsesPowerIncludingCounters() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        var battlefieldBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        battlefieldBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        GrizzlyBears topBears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topBears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveFromLibraryTop(player1);

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(2);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(topBears);
    }

    @Test
    @DisplayName("Coven allows several creature casts in a turn, even with extra creatures of equal power")
    void allowsMultipleCreatureCastsEvenWithDuplicatePowers() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castAndResolveFromLibraryTop(player1);
        harness.castAndResolveFromLibraryTop(player1);

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(3);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Coven does not allow casting a noncreature spell from the library")
    void cannotCastNoncreatureSpellWithCoven() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        Consider consider = new Consider();
        harness.setLibrary(player1, List.of(consider));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(consider);
    }

    @Test
    @DisplayName("Cannot cast a creature without flash from the library during an opponent's turn")
    void covenDoesNotGrantFlash() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("Can cast a creature with flash from the library during an opponent's turn")
    void castsFlashCreatureDuringOpponentsTurnWithCoven() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        harness.setLibrary(player1, List.of(new CatharCommando()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Cathar Commando");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A creature spell that can't be paid for stays on top of the library")
    void failedManaPaymentKeepsTopCardInLibrary() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        GrizzlyBears bears = new GrizzlyBears();
        Forest nextCard = new Forest();
        harness.setLibrary(player1, List.of(bears, nextCard));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears, nextCard);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot cast a creature from the library without paying its additional cost")
    void cannotCastCreatureWithUnpayableAdditionalCost() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        StitchedDrake drake = new StitchedDrake();
        harness.setLibrary(player1, List.of(drake));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(drake);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Losing coven ends the permission to cast creatures but not to play lands")
    void losingCovenEndsOnlyCreaturePermission() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        var elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.setHand(player1, List.of(new InfernalGrasp()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveInstant(player1, 0, elves.getId());
        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);

        harness.setLibrary(player1, List.of(new Forest()));
        harness.castFromLibraryTop(player1);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Coven allows casting an adventurer card as a creature but not as its sorcery Adventure")
    void adventurerCardCanBeCastOnlyAsCreature() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        GrizzlyBears target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        OrderOfMidnight order = new OrderOfMidnight();
        harness.setLibrary(player1, List.of(order));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castAdventureFromLibraryTop(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(order);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Order of Midnight");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target);
    }

    @Test
    @DisplayName("Can cast a creature from the library by paying its additional cost, even if that ends coven")
    void canBeginCastingCreatureWithPayableAdditionalCost() {
        harness.addToBattlefield(player1, new AugurOfAutumn());
        var sacrifice = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.addToBattlefield(player1, new HillGiant());
        DemonOfCatastrophes demon = new DemonOfCatastrophes();
        harness.setLibrary(player1, List.of(demon));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromLibraryTopWithAdditionalCost(player1, sacrifice.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(sacrifice);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sacrifice.getCard());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(demon.getId()));
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Demon of Catastrophes");
    }
}
