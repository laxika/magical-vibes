package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.e.EverflowingChalice;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.Fling;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IzzetCharm;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SunbirdsInvocation.class, GrizzlyBears.class, LlanowarElves.class, Memnite.class,
        Shock.class, Forest.class, Mountain.class, Plains.class, Blaze.class, Fling.class})
class SunbirdsInvocationTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a spell from hand triggers Sunbird's Invocation")
    void castFromHandTriggers() {
        setupSunbirdsOnBattlefield();

        // Cast a creature from hand (Grizzly Bears — MV 2)
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        // Stack should have: creature spell + triggered ability
        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getLast().getDescription()).contains("Sunbird's Invocation");
    }

    @Test
    @DisplayName("Reveals top X cards where X is the triggering spell's mana value")
    void revealsTopXCards() {
        setupSunbirdsOnBattlefield();

        // Put known cards on top of library (MV 2 spell → reveal 2)
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new GrizzlyBears(), new Mountain(), new Forest()));

        // Cast Grizzly Bears (MV 2)
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        // Resolve trigger (top of stack)
        harness.passBothPriorities();

        // Should be awaiting library search with castable cards
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind()).isTrue();

        // Only Llanowar Elves (MV 1) should be castable (≤ 2, non-land);
        // Grizzly Bears (MV 2) is also castable
        List<String> castableNames = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().stream()
                .map(Card::getName).toList();
        assertThat(castableNames).containsExactlyInAnyOrder("Llanowar Elves", "Grizzly Bears");

        // Revealing cards doesn't move them (CR 701.20b)
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Choosing a card casts it without paying its mana cost")
    void choosingCardCastsIt() {
        setupSunbirdsOnBattlefield();

        // Put Llanowar Elves (MV 1) and a land on top of library
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Forest(), new Mountain()));

        // Cast Grizzly Bears (MV 2)
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        // Resolve trigger
        harness.passBothPriorities();

        // Choose Llanowar Elves (index 0)
        harness.handleCardChosen(player1, 0);

        // Llanowar Elves should be on the stack as a creature spell (cast without paying)
        assertThat(gd.stack).anyMatch(se ->
                se.getCard().getName().equals("Llanowar Elves")
                && se.getEntryType() == StackEntryType.CREATURE_SPELL);
    }

    @Test
    @CardUsed({WearTear.class, FountainOfYouth.class, AngelicChorus.class})
    @DisplayName("Only a split card's halves within the mana value are offered (CR 709.3a)")
    void offersOnlySplitHalvesWithinTheManaValue() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        WearTear wearTear = new WearTear();
        harness.setLibrary(player1, List.of(wearTear, new Forest()));

        // Llanowar Elves has mana value 1: Wear // Tear's is 3, Wear's 2 and Tear's 1.
        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        // Tear, the only half that may be cast, is cast without a question and targets an enchantment, not Wear's
        // artifact.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(chorusId).doesNotContain(harness.getPermanentId(player2, "Fountain of Youth"));
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
        harness.assertOnBattlefield(player2, "Fountain of Youth");
    }

    @Test
    @DisplayName("Player may decline to cast and all cards go to bottom")
    void declineToCast() {
        setupSunbirdsOnBattlefield();

        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new GrizzlyBears(), new Mountain()));

        // Cast Grizzly Bears (MV 2)
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        // Resolve trigger
        harness.passBothPriorities();

        // Decline (index -1)
        harness.handleCardChosen(player1, -1);

        // All 2 revealed cards should be on the bottom of the library
        // (only Mountain was NOT revealed — it stayed in library)
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Lands are not offered as castable choices")
    void landsNotCastable() {
        setupSunbirdsOnBattlefield();

        // Put only lands on top of library
        harness.setLibrary(player1, List.of(
                new Forest(), new Mountain(), new Plains()));

        // Cast Grizzly Bears (MV 2)
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        // Resolve trigger
        harness.passBothPriorities();

        // No castable cards (all lands) — should NOT be awaiting library search
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        // All cards should be on bottom of library (random order)
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Cards with mana value greater than X are not offered")
    void manaValueFilter() {
        setupSunbirdsOnBattlefield();

        // Shock is MV 1, Grizzly Bears is MV 2
        // Put Grizzly Bears on top — if we cast a spell with MV 1, Bears (MV 2) should not be offered
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new Forest()));

        // Cast Llanowar Elves (MV 1) — reveal 1 card
        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);

        // Resolve trigger
        harness.passBothPriorities();

        // Grizzly Bears MV 2 > MV 1 → no castable cards
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Does not trigger when casting a spell not from hand (e.g., from Sunbird's itself)")
    void doesNotTriggerForNonHandCasts() {
        setupSunbirdsOnBattlefield();

        // Put known cards on top
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new Shock(), new Mountain()));

        // Cast Shock (MV 1) from hand — triggers Sunbird's
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        // Resolve Sunbird's trigger (it's on top of stack above Shock)
        harness.passBothPriorities();

        // Should be awaiting library search (1 card revealed — Llanowar Elves MV 1 ≤ 1)
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);

        // Choose Llanowar Elves (index 0) — cast without paying
        harness.handleCardChosen(player1, 0);

        // Llanowar Elves should be on the stack
        // The Sunbird's trigger should NOT fire again for this free cast (not from hand)
        long sunbirdTriggerCount = gd.stack.stream()
                .filter(se -> se.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                        && se.getDescription().contains("Sunbird's Invocation"))
                .count();
        assertThat(sunbirdTriggerCount).isZero();
    }

    @Test
    @DisplayName("Remaining revealed cards go to bottom of library (not awaiting reorder)")
    void remainingCardsToBottomNotReorder() {
        setupSunbirdsOnBattlefield();

        // 3 cards on top: LlanowarElves, GrizzlyBears, Mountain
        LlanowarElves elf = new LlanowarElves();
        GrizzlyBears bears = new GrizzlyBears();
        Mountain mountain = new Mountain();
        Forest extraForest = new Forest();
        harness.setLibrary(player1, List.of(elf, bears, mountain, extraForest));

        // Cast a 3-MV spell from hand to reveal 3 cards
        // Use Shock (MV 1) + add extra mana to cast something bigger...
        // Actually let's just use Grizzly Bears (MV 2) to reveal 2
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        // Resolve trigger
        harness.passBothPriorities();

        // Choose LlanowarElves (index 0) from revealed [LlanowarElves, GrizzlyBears]
        harness.handleCardChosen(player1, 0);

        // Should NOT be awaiting LIBRARY_REORDER (random order, no player interaction)
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class)).isNull();

        // Remaining revealed card (GrizzlyBears) + extraForest + Mountain should be in library
        // GrizzlyBears was remaining after choosing LlanowarElves, placed on bottom
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("MV 0 spell reveals no cards and library is unchanged")
    void manaValueZeroRevealsNothing() {
        setupSunbirdsOnBattlefield();

        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        // Cast Memnite (MV 0) — triggers Sunbird's but reveals 0 cards
        harness.setHand(player1, List.of(new Memnite()));
        harness.castCreature(player1, 0);

        // Stack: creature spell + triggered ability
        assertThat(gd.stack).hasSize(2);

        // Resolve Sunbird's trigger — should reveal 0 cards, nothing happens
        harness.passBothPriorities();

        // Library size unchanged (no cards revealed)
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);
        // Should not be awaiting library search
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Opponent casting a spell does not trigger Sunbird's Invocation")
    void opponentCastDoesNotTrigger() {
        setupSunbirdsOnBattlefield();

        // Give opponent a spell to cast
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);

        // Stack should only have the creature spell, no Sunbird's trigger
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("The chosen X contributes to the mana value of the triggering spell")
    void triggeringSpellIncludesChosenX() {
        setupSunbirdsOnBattlefield();
        Forest first = new Forest();
        GrizzlyBears bears = new GrizzlyBears();
        Mountain third = new Mountain();
        Plains fourth = new Plains();
        harness.setLibrary(player1, List.of(first, bears, third, fourth));
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        // Revealing cards doesn't move them (CR 701.20b).
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(first, bears, third, fourth);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class))
                .isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(bears);
    }

    @Test
    @DisplayName("A short library reveals all available cards without drawing or losing")
    void shortLibraryRevealsAvailableCards() {
        setupSunbirdsOnBattlefield();
        LlanowarElves elf = new LlanowarElves();
        harness.setLibrary(player1, List.of(elf));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(elf);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(elf);
        harness.handleCardChosen(player1, -1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(elf);
    }

    @Test
    @DisplayName("An empty library makes the trigger do nothing")
    void emptyLibraryDoesNothing() {
        setupSunbirdsOnBattlefield();
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining keeps unrevealed cards on top and bottoms only the revealed cards")
    void declinePreservesUnrevealedOrder() {
        setupSunbirdsOnBattlefield();
        LlanowarElves elf = new LlanowarElves();
        GrizzlyBears bears = new GrizzlyBears();
        Mountain mountain = new Mountain();
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(elf, bears, mountain, forest));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player1.getId()).subList(0, 2))
                .containsExactly(mountain, forest);
        assertThat(gd.playerDecks.get(player1.getId()).subList(2, 4))
                .containsExactlyInAnyOrder(elf, bears);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A revealed instant chooses a target and resolves before the original spell")
    void revealedInstantResolvesBeforeOriginalSpell() {
        setupSunbirdsOnBattlefield();
        Shock shock = new Shock();
        Forest forest = new Forest();
        Mountain mountain = new Mountain();
        harness.setLibrary(player1, List.of(shock, forest, mountain));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(mountain, forest);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Casting Fling for free still pays its sacrifice cost and uses the creature's power")
    void freeCastPaysMandatorySacrificeCost() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player1, new GrizzlyBears());
        var sacrificeId = harness.getPermanentId(player1, "Grizzly Bears");
        Fling fling = new Fling();
        harness.setLibrary(player1, List.of(fling, new Forest(), new Mountain()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        for (int choice = 0; choice < 2 && gd.interaction.isAwaitingInput(); choice++) {
            var pending = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(pending).isNotNull();
            harness.handlePermanentChosen(player1,
                    pending.validIds().contains(player2.getId()) ? player2.getId() : sacrificeId);
        }

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getId().equals(sacrificeId));
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack.getLast().getCard()).isSameAs(fling);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, FountainOfYouth.class})
    @DisplayName("A spell cast with the trigger pays its cost increase from the mana pool")
    void freeCastPaysCostIncreaseFromThePool() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        FountainOfYouth fountain = new FountainOfYouth();
        harness.setLibrary(player1, List.of(fountain, new Forest()));

        castGrizzlyBears();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == fountain);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, FountainOfYouth.class})
    @DisplayName("A spell whose cost increase can't be paid isn't cast and goes to the bottom")
    void unpayableCostIncreaseLeavesTheSpellUncast() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        FountainOfYouth fountain = new FountainOfYouth();
        harness.setLibrary(player1, List.of(fountain, new Forest()));

        castGrizzlyBears();
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class) != null) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.stack).noneMatch(se -> se.getCard() == fountain);
        assertThat(gd.playerDecks.get(player1.getId())).contains(fountain);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, FountainOfYouth.class})
    @DisplayName("A spell's cost increase may be paid by tapping a land while the payment is asked")
    void costIncreaseIsPaidWithAnUntappedLand() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        FountainOfYouth fountain = new FountainOfYouth();
        harness.setLibrary(player1, List.of(fountain, new Forest()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == fountain);
        assertThat(mountain.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, FountainOfYouth.class})
    @DisplayName("Declining to pay the cost increase leaves the spell uncast, on the bottom with the rest")
    void decliningTheCostIncreaseBottomsTheSpell() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        FountainOfYouth fountain = new FountainOfYouth();
        LlanowarElves untouched = new LlanowarElves();
        harness.setLibrary(player1, List.of(fountain, new Forest(), untouched));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard() == fountain);
        assertThat(mountain.isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3).contains(fountain);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(untouched);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, WearTear.class, AngelicChorus.class})
    @DisplayName("A split card's half cast with the trigger pays its cost increase")
    void splitHalfPaysCostIncrease() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        harness.setLibrary(player1, List.of(new WearTear(), new Forest()));

        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class})
    @DisplayName("A targeted spell chooses its target before its cost increase is asked")
    void targetIsChosenBeforeTheCostIncreaseIsAsked() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new Forest(), new Plains()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player2.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, BloodPet.class})
    @DisplayName("Sacrificing the chosen target for mana while the cost increase is asked doesn't stop the cast")
    void manaAbilityRemovingTheTargetStillCastsTheSpell() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new Forest(), new Plains()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, bloodPet.getId());
        gs.activateAbility(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(bloodPet), null, 0, null, null, null, null, null, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(bloodPet.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(mountain.isTapped()).isFalse();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Shock");
        harness.assertInGraveyard(player1, "Blood Pet");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class})
    @DisplayName("Declining the cost increase after choosing a target leaves the spell uncast, on the bottom")
    void decliningAfterTheTargetBottomsTheSpell() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new Forest(), new Plains()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard() == shock);
        assertThat(gd.playerDecks.get(player1.getId())).contains(shock);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, BloodPet.class, Abrade.class, Mountain.class, Millstone.class})
    @DisplayName("A modal spell chooses its mode and target before its cost increase is asked, and a mana ability removing the target doesn't stop the cast")
    void modalSpellChoosesModeAndTargetBeforeTheCostIncrease() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player2, new Millstone());
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Abrade abrade = new Abrade();
        harness.setLibrary(player1, List.of(abrade, new Forest(), new Plains()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Abrade deals 3 damage to target creature");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bloodPet.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        gs.activateAbility(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(bloodPet), null, 0, null, null, null, null, null, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(abrade.getId());
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(bloodPet.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(mountain.isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).noneMatch(card -> card.getId().equals(abrade.getId()));
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, IzzetCharm.class})
    @DisplayName("A modal spell's untargeted mode is chosen before its cost increase is asked")
    void untargetedModeIsChosenBeforeTheCostIncrease() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        IzzetCharm charm = new IzzetCharm();
        harness.setLibrary(player1, List.of(charm, new Forest(), new Plains()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "Draw two cards, then discard two cards");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(charm.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, IzzetCharm.class})
    @DisplayName("Declining the cost increase after choosing a mode leaves the spell uncast, on the bottom")
    void decliningAfterTheModeBottomsTheSpell() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        IzzetCharm charm = new IzzetCharm();
        harness.setLibrary(player1, List.of(charm, new Forest(), new Plains()));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, "Draw two cards, then discard two cards");
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard().getId().equals(charm.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).contains(charm);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void castGrizzlyBears() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
    }

    private void setupSunbirdsOnBattlefield() {
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new SunbirdsInvocation());
    }

    @Test
    @DisplayName("The other revealed cards stay on top of the library while the chosen spell is being cast (CR 701.20b)")
    void restStaysOnTopWhileTheSpellIsCast() {
        setupSunbirdsOnBattlefield();
        Card bears = new GrizzlyBears();
        Card shock = new Shock();
        Card below = new Forest();
        harness.setLibrary(player1, List.of(bears, shock, below));
        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerDecks.get(player1.getId())).first().isSameAs(bears);

        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(below, bears);
    }

    @Test
    @CardUsed(EverflowingChalice.class)
    @DisplayName("Casting a multikicked spell with the trigger uses up its one cast")
    void multikickedSpellIsTheOnlyCast() {
        setupSunbirdsOnBattlefield();
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        EverflowingChalice chalice = new EverflowingChalice();
        LlanowarElves elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(chalice, elves));

        castGrizzlyBears();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleXValueChosen(player1, 1);
        harness.tapPermanent(player1, 1);
        harness.tapPermanent(player1, 2);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).anyMatch(se -> se.getCard() == chalice);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(elves);
    }
}
