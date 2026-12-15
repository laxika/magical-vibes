package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DenyReality.class, GrizzlyBears.class, Island.class, LlanowarElves.class, Mountain.class})
class DenyRealityTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving returns target creature to its owner's hand")
    void resolvingReturnsCreatureToHand() {
        setupCasterTurn();
        emptyCasterLibrary(); // cascade digs nothing so we isolate the bounce
        harness.addToBattlefield(player2, new GrizzlyBears());

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        castDenyReality(targetId);
        harness.passBothPriorities(); // resolve the cascade trigger (no-op, empty library)
        harness.passBothPriorities(); // resolve the bounce

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Can bounce a land (any permanent is a legal target)")
    void bouncesLand() {
        setupCasterTurn();
        emptyCasterLibrary();
        harness.addToBattlefield(player2, new Island());

        UUID targetId = harness.getPermanentId(player2, "Island");
        castDenyReality(targetId);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Island");
        harness.assertInHand(player2, "Island");
    }

    @Test
    @DisplayName("Fizzles if the target leaves the battlefield before resolution")
    void fizzlesIfTargetRemoved() {
        setupCasterTurn();
        emptyCasterLibrary();
        harness.addToBattlefield(player2, new GrizzlyBears());

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        castDenyReality(targetId);
        harness.passBothPriorities(); // resolve cascade trigger first

        gd.playerBattlefields.get(player2.getId()).clear(); // remove the bounce target
        harness.passBothPriorities(); // bounce tries to resolve

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        harness.assertInGraveyard(player1, "Deny Reality");
    }

    @Test
    @DisplayName("Cascade digs past lands and higher-cost nonlands to the first lesser-cost nonland")
    void cascadeOffersFirstLesserNonland() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());

        // Deny Reality is {3}{U}{B} = mana value 5. Dig should skip the land, stop at Llanowar Elves
        // (MV 1 < 5), and never touch the Grizzly Bears beneath it.
        GrizzlyBears belowHit = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Mountain(), new LlanowarElves(), belowHit));

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        castDenyReality(targetId);
        harness.passBothPriorities(); // resolve the cascade trigger

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        List<String> castable = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().stream().map(Card::getName).toList();
        assertThat(castable).containsExactly("Llanowar Elves");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(belowHit);
    }

    @Test
    @DisplayName("Casting the cascade hit puts it on the stack for free")
    void castingCascadeHitPutsItOnStack() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.setLibrary(player1, List.of(new Mountain(), new LlanowarElves()));

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        castDenyReality(targetId);
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).anyMatch(se -> se.getCard().getName().equals("Llanowar Elves")
                && se.getEntryType() == StackEntryType.CREATURE_SPELL);
    }


    @Test
    @DisplayName("Declining cascade returns every exiled card below the untouched library")
    void decliningCascadeBottomsAllExiledCards() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());
        Mountain skipped = new Mountain();
        LlanowarElves hit = new LlanowarElves();
        GrizzlyBears untouched = new GrizzlyBears();
        harness.setLibrary(player1, List.of(skipped, hit, untouched));

        castDenyReality(harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(untouched);
        assertThat(gd.playerDecks.get(player1.getId()).subList(1, 3))
                .containsExactlyInAnyOrder(skipped, hit);
        harness.passBothPriorities();
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cascade skips a card with equal mana value and stops at a lesser one")
    void cascadeSkipsEqualManaValue() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());
        DenyReality equalValue = new DenyReality();
        LlanowarElves hit = new LlanowarElves();
        harness.setLibrary(player1, List.of(equalValue, hit));

        castDenyReality(harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(hit);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(equalValue);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.passBothPriorities();
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cascade puts the skipped cards and the offered card into exile")
    void cascadeExilesCardsBeforeOfferingCast() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());
        Mountain skipped = new Mountain();
        LlanowarElves hit = new LlanowarElves();
        harness.setLibrary(player1, List.of(skipped, hit));

        castDenyReality(harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();

        assertThat(gd.exiledCards).extracting(entry -> entry.card())
                .containsExactlyInAnyOrder(skipped, hit);
        assertThat(ZoneMoveHistory.countArrivals(gd.turnHistory(), null, Zone.EXILE, move -> true)).isEqualTo(2);
    }

    @Test
    @DisplayName("The spell cast by cascade is recorded as cast from exile")
    void cascadeCastsFromExile() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new LlanowarElves()));

        castDenyReality(harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.getSpellsCastThisTurnCount(player1.getId(), Zone.EXILE)).isEqualTo(1);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId(), Zone.GRAVEYARD)).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.passBothPriorities();
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cascade with no qualifying card returns the entire library")
    void cascadeWithoutHitReturnsAllCards() {
        setupCasterTurn();
        harness.addToBattlefield(player2, new GrizzlyBears());
        Mountain land = new Mountain();
        DenyReality equalValue = new DenyReality();
        harness.setLibrary(player1, List.of(land, equalValue));

        castDenyReality(harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(land, equalValue);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        harness.assertInHand(player2, "Grizzly Bears");
    }

    private void setupCasterTurn() {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
    }

    private void emptyCasterLibrary() {
        harness.setLibrary(player1, List.of());
    }

    private void castDenyReality(UUID targetId) {
        harness.setHand(player1, List.of(new DenyReality()));
        harness.addMana(player1, ManaColor.BLUE, 4); // covers {U} + {3} generic
        harness.addMana(player1, ManaColor.BLACK, 1); // covers {B}
        harness.castSorcery(player1, 0, targetId);
    }
}
