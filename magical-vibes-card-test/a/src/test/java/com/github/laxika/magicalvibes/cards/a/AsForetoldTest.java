package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChandraTorchOfDefiance;
import com.github.laxika.magicalvibes.cards.c.CutRibbons;
import com.github.laxika.magicalvibes.cards.d.DuneBeetle;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HalvarGodOfBattle;
import com.github.laxika.magicalvibes.cards.h.HarnessTheStorm;
import com.github.laxika.magicalvibes.cards.h.HazeOfPollen;
import com.github.laxika.magicalvibes.cards.l.LotusBloom;
import com.github.laxika.magicalvibes.cards.m.MagmaticChasm;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.p.PullFromTomorrow;
import com.github.laxika.magicalvibes.cards.s.SongOfTheDryads;
import com.github.laxika.magicalvibes.cards.t.TormentingVoice;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AsForetold.class, GrizzlyBears.class, Opt.class, HazeOfPollen.class,
        LotusBloom.class, PullFromTomorrow.class, SongOfTheDryads.class})
class AsForetoldTest extends BaseCardTest {

    @Test
    @CardUsed({HalvarGodOfBattle.class})
    @DisplayName("Offers the free cast of a modal double-faced card's cheaper back face alone")
    void handViewOffersTheFreeCastOfTheBackFaceAlone() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        // Halvar, God of Battle has mana value 4; its back face, Sword of the Realms, has mana value 2.
        harness.setHand(player1, List.of(new HalvarGodOfBattle()));

        assertThat(harness.publishedHand(player1).getFirst().freeCastOffered()).isFalse();
        assertThat(harness.publishedHand(player1).getFirst().freeCastOfferedFaces()).containsExactly(1);
    }

    @Test
    @CardUsed({HalvarGodOfBattle.class, FutureSight.class})
    @DisplayName("Marks the free cast offered to a modal double-faced card's back face alone on the library's top card")
    void libraryTopViewOffersTheFreeCastOfTheBackFaceAlone() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.addToBattlefield(player1, new FutureSight());
        // Halvar, God of Battle has mana value 4; its back face, Sword of the Realms, has mana value 2.
        harness.setLibrary(player1, List.of(new HalvarGodOfBattle()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        var topCard = harness.publishedGameState(player1).playableLibraryTopCards().getFirst();

        assertThat(topCard.freeCastOffered()).isFalse();
        assertThat(topCard.freeCastOfferedFaces()).containsExactly(1);
    }

    @Test
    @CardUsed({HalvarGodOfBattle.class})
    @DisplayName("Offers the free cast of both faces of a modal double-faced card when both qualify")
    void handViewOffersTheFreeCastOfBothFaces() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 4);
        harness.setHand(player1, List.of(new HalvarGodOfBattle(), new GrizzlyBears()));

        assertThat(harness.publishedHand(player1).get(0).freeCastOffered()).isTrue();
        assertThat(harness.publishedHand(player1).get(0).freeCastOfferedFaces()).containsExactly(0, 1);
        assertThat(harness.publishedHand(player1).get(1).freeCastOfferedFaces()).containsExactly(0);
    }

    @Test
    @DisplayName("A spell with mana value at most the time-counter count can be cast for {0}")
    void castsQualifyingSpellForFree() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        // Grizzly Bears costs {1}{G} (mana value 2). With 2 time counters it may be cast for {0}.
        GrizzlyBears spell = new GrizzlyBears();
        harness.setHand(player1, List.of(spell));
        // No mana added — it should still be castable.

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
    }

    @Test
    @DisplayName("Casting for {0} spends no mana")
    void freeCastSpendsNoMana() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castCreature(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(5);
    }

    @Test
    @DisplayName("A spell with mana value above the time-counter count cannot be cast for {0}")
    void spellAboveCounterCapIsNotFree() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 1);
        // Grizzly Bears (mana value 2) exceeds the single time counter, so it is not free.
        harness.setHand(player1, List.of(new GrizzlyBears()));
        // No mana — casting must fail.

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Only one spell per turn may be cast for {0}")
    void freeCastLimitedToOncePerTurn() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 1);
        // Opt costs {U} (mana value 1); both qualify for the {0} cost.
        harness.setHand(player1, List.of(new Opt(), new Opt()));
        // No mana — only the first cast can be free.

        harness.castInstant(player1, 0);
        assertThat(gd.stack).hasSize(1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A spell cast paying its mana cost leaves the once-each-turn free cast for a later spell")
    void payingManaCostKeepsTheFreeCast() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 1);
        harness.setHand(player1, List.of(new Opt(), new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        gs.castForAlternativeCost(gd, HandAlternativeCost.MANA_COST_ID, () -> harness.castInstant(player1, 0));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();

        harness.castInstant(player1, 0);
        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("At the beginning of the controller's upkeep, a time counter is added")
    void upkeepTriggerAddsTimeCounter() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve PutCountersEffect.onSelf

        assertThat(asForetold.getCounterCount(CounterType.TIME)).isEqualTo(1);
    }

    @Test
    @DisplayName("No time counter is added at the beginning of an opponent's upkeep")
    void opponentsUpkeepDoesNotAddTimeCounter() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(asForetold.getCounterCount(CounterType.TIME)).isZero();
    }

    @Test
    @DisplayName("An opponent can't cast spells for {0} with it")
    void opponentCannotUseTheAlternativeCost() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player2, List.of(new HazeOfPollen()));
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.castInstant(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Two copies each allow one spell to be cast for {0} each turn")
    void multipleCopiesEachAllowOneFreeSpell() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        first.setCounterCount(CounterType.TIME, 2);
        second.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen()));

        harness.castAndResolveInstant(player1, 0);
        harness.castAndResolveInstant(player1, 0);

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A cheap spell can use the As Foretold with fewer counters, leaving the other for a costlier spell")
    void cheapSpellCanUseTheCopyWithFewerCounters() {
        Permanent larger = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        Permanent smaller = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        larger.setCounterCount(CounterType.TIME, 2);
        smaller.setCounterCount(CounterType.TIME, 1);
        // Opt has mana value 1; Haze of Pollen has mana value 2 and only qualifies for the larger copy.
        harness.setHand(player1, List.of(new Opt(), new HazeOfPollen()));

        harness.castInstant(player1, 0);
        harness.castInstant(player1, 0);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getCard()).isInstanceOf(HazeOfPollen.class);
    }

    @Test
    @DisplayName("The player can name the As Foretold a spell uses, but not one that does not admit the spell")
    void playerNamesTheCopyUsed() {
        Permanent larger = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        Permanent smaller = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        larger.setCounterCount(CounterType.TIME, 2);
        smaller.setCounterCount(CounterType.TIME, 1);
        harness.setHand(player1, List.of(new Opt(), new HazeOfPollen()));

        gs.castForAlternativeCost(gd, HandAlternativeCost.freeCastId(larger.getId()),
                () -> harness.castInstant(player1, 0));

        assertThat(gd.turnRecords.freeCastPermissionsUsed).containsExactly(larger.getId());
        // The smaller copy doesn't admit Haze of Pollen, so naming it is refused.
        assertThatThrownBy(() -> gs.castForAlternativeCost(gd, HandAlternativeCost.freeCastId(smaller.getId()),
                () -> harness.castInstant(player1, 0))).isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.turnRecords.freeCastPermissionsUsed).containsExactly(larger.getId());
    }

    @Test
    @DisplayName("The hand view lists the As Foretolds to choose among only when several admit the spell")
    void handViewListsTheCopiesToChooseAmong() {
        Permanent larger = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        Permanent smaller = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        larger.setCounterCount(CounterType.TIME, 2);
        smaller.setCounterCount(CounterType.TIME, 1);
        harness.setHand(player1, List.of(new Opt(), new HazeOfPollen()));

        assertThat(harness.publishedHand(player1).get(0).freeCastSources())
                .extracting(source -> source.id())
                .containsExactly(HandAlternativeCost.freeCastId(larger.getId()),
                        HandAlternativeCost.freeCastId(smaller.getId()));
        assertThat(harness.publishedHand(player1).get(1).freeCastOffered()).isTrue();
        assertThat(harness.publishedHand(player1).get(1).freeCastSources()).isEmpty();
    }

    @Test
    @CardUsed({CutRibbons.class, FireIce.class})
    @DisplayName("The hand view offers the free cast of a split card one of whose castable halves qualifies")
    void handViewOffersTheFreeCastOfASplitCardsHalf() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new CutRibbons(), new FireIce()));

        assertThat(harness.publishedHand(player1)).allMatch(card -> card.freeCastOffered());

        asForetold.setCounterCount(CounterType.TIME, 1);
        assertThat(harness.publishedHand(player1)).noneMatch(card -> card.freeCastOffered());
    }

    @Test
    @DisplayName("Naming an As Foretold that doesn't admit the spell is refused even when its mana cost could be paid")
    void namedCopyThatDoesNotQualifyIsRefusedWithManaAvailable() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 1);
        harness.setHand(player1, List.of(new HazeOfPollen()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> gs.castForAlternativeCost(gd, HandAlternativeCost.freeCastId(asForetold.getId()),
                () -> harness.castInstant(player1, 0))).isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @CardUsed({CutRibbons.class, DuneBeetle.class})
    @DisplayName("The first half of an aftermath card is cast for {0} by that half's mana value alone")
    void aftermathCardsFirstHalfIsJudgedByItsOwnManaValue() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        Permanent beetle = harness.addToBattlefieldAndReturn(player2, new DuneBeetle());
        // Cut has mana value 2; Cut // Ribbons has mana value 4 everywhere but on the stack.
        harness.setHand(player1, List.of(new CutRibbons()));

        harness.castAndResolveSorcery(player1, 0, beetle.getId());

        harness.assertInGraveyard(player2, "Dune Beetle");
    }

    @Test
    @CardUsed({FireIce.class, DuneBeetle.class})
    @DisplayName("A half of a split card is cast for {0} by that half's mana value alone")
    void splitCardsHalfIsJudgedByItsOwnManaValue() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        Permanent beetle = harness.addToBattlefieldAndReturn(player2, new DuneBeetle());
        // Ice has mana value 2; Fire // Ice has mana value 4 everywhere but on the stack.
        harness.setHand(player1, List.of(new FireIce()));

        harness.castModalInstant(player1, 0, 1, List.of(beetle.getId()));
        harness.passBothPriorities();

        assertThat(beetle.isTapped()).isTrue();
    }

    @Test
    @CardUsed({FireIce.class, DuneBeetle.class})
    @DisplayName("A split card is hinted playable when only one half's mana value qualifies for the free cast")
    void splitCardIsHintedPlayableByOneHalfsManaValue() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.addToBattlefield(player2, new DuneBeetle());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new FireIce()));

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .containsExactly(0);
    }

    @Test
    @CardUsed({TormentingVoice.class})
    @DisplayName("A spell cast for {0} still pays its mandatory additional cost")
    void freeCastStillPaysMandatoryAdditionalCost() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setHand(player1, List.of(new TormentingVoice(), discarded));

        harness.castSorceryWithDiscard(player1, 0, 1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("The once-each-turn free cast is available again on the opponent's turn")
    void freeCastResetsOnOpponentsTurn() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new HazeOfPollen(), new HazeOfPollen()));
        harness.castAndResolveInstant(player1, 0);

        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.castInstant(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(asForetold.getCounterCount(CounterType.TIME)).isEqualTo(2);
    }

    @Test
    @DisplayName("A spell with X can't be cast for {0} with X greater than 0")
    void xMustBeZeroWhenUsingTheFreeCost() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 5);
        harness.setHand(player1, List.of(new PullFromTomorrow()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A spell with X can be cast for {0} with X equal to 0")
    void xSpellCanBeCastWithXZeroWithoutMana() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new PullFromTomorrow()));

        harness.castInstant(player1, 0, 0, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getXValue()).isZero();
    }

    @Test
    @DisplayName("Casting a spell with no mana cost uses up the once-each-turn free cast")
    void spellWithoutManaCostUsesTheOncePerTurnAllowance() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new LotusBloom(), new HazeOfPollen()));

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A spell with no mana cost can be cast for {0} with no time counters")
    void spellWithoutManaCostCanBeCastWithNoTimeCounters() {
        harness.addToBattlefield(player1, new AsForetold());
        harness.setHand(player1, List.of(new LotusBloom()));

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Lotus Bloom");
    }

    @Test
    @DisplayName("Paying mana for a spell with X greater than 0 leaves the free cast for a later spell")
    void payingNormallyForANonzeroXPreservesTheFreeCast() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 5);
        harness.setHand(player1, List.of(new PullFromTomorrow(), new HazeOfPollen()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castInstant(player1, 0, 2, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        harness.castInstant(player1, 0);
        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Losing its abilities removes the {0} alternative cost")
    void losingPrintedAbilitiesRemovesTheAlternativeCost() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player2, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new SongOfTheDryads()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castEnchantment(player1, 0, asForetold.getId());
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new HazeOfPollen()));

        assertThatThrownBy(() -> harness.castInstant(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({HarnessTheStorm.class, MagmaticChasm.class})
    @DisplayName("A card an effect lets be cast from a graveyard may be cast for {0}")
    void graveyardResolutionCastMayBeFree() {
        Permanent asForetold = offerGraveyardChasmThroughHarnessTheStorm();

        PendingInteraction.ColorChoice question = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(question.keys().getFirst()).isEqualTo(HandAlternativeCost.FREE_CAST_ID);
        harness.handleListChoice(player1, HandAlternativeCost.FREE_CAST_ID);

        assertThat(gd.stack.getLast().getCard()).isInstanceOf(MagmaticChasm.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(gd.turnRecords.freeCastPermissionsUsed).contains(asForetold.getId());
    }

    @Test
    @CardUsed({HarnessTheStorm.class, MagmaticChasm.class})
    @DisplayName("A card an effect lets be cast from a graveyard that names its mana cost pays it and keeps the free cast")
    void graveyardResolutionCastNamingItsManaCostDeclinesTheFreeCast() {
        Permanent asForetold = offerGraveyardChasmThroughHarnessTheStorm();

        harness.handleListChoice(player1, HandAlternativeCost.MANA_COST_ID);

        assertThat(gd.stack.getLast().getCard()).isInstanceOf(MagmaticChasm.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.turnRecords.freeCastPermissionsUsed).doesNotContain(asForetold.getId());
    }

    @Test
    @CardUsed({ChandraTorchOfDefiance.class})
    @DisplayName("A card an effect lets be cast from exile that names its mana cost pays it and keeps the free cast")
    void exileResolutionCastNamingItsManaCostDeclinesTheFreeCast() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player1, new ChandraTorchOfDefiance());
        chandra.setCounterCount(CounterType.LOYALTY, 4);
        chandra.setSummoningSick(false);
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        GrizzlyBears bears = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(bears);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.ColorChoice question = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(question.keys()).containsExactly(HandAlternativeCost.FREE_CAST_ID, HandAlternativeCost.MANA_COST_ID);
        harness.handleListChoice(player1, HandAlternativeCost.MANA_COST_ID);

        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.turnRecords.freeCastPermissionsUsed).doesNotContain(asForetold.getId());
    }

    /**
     * With As Foretold at two time counters and Harness the Storm, casts a Magmatic Chasm from hand paying its mana
     * cost, targets the Magmatic Chasm in the graveyard, adds {R}{R} and accepts the offer to cast it.
     */
    private Permanent offerGraveyardChasmThroughHarnessTheStorm() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.addToBattlefield(player1, new HarnessTheStorm());
        MagmaticChasm graveyardChasm = new MagmaticChasm();
        harness.setGraveyard(player1, List.of(graveyardChasm));
        harness.setHand(player1, List.of(new MagmaticChasm()));
        harness.addMana(player1, ManaColor.RED, 2);
        gs.castForAlternativeCost(gd, HandAlternativeCost.MANA_COST_ID, () -> harness.castSorcery(player1, 0));
        harness.handleMultipleCardsChosen(player1, List.of(graveyardChasm.getId()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        return asForetold;
    }
}
