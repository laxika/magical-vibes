package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.d.DiscoveryDispersal;
import com.github.laxika.magicalvibes.cards.m.MeddlingMage;
import com.github.laxika.magicalvibes.cards.g.GrayOgre;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.a.AgadeemsAwakening;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HalvarGodOfBattle;
import com.github.laxika.magicalvibes.cards.h.Harrow;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FutureSight.class, Forest.class, GrizzlyBears.class, Shock.class, Harrow.class})
class FutureSightTest extends BaseCardTest {

    @Test
    @DisplayName("The controller may play a land from the top of their library")
    void playsLandFromLibraryTop() {
        harness.addToBattlefield(player1, new FutureSight());
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));

        harness.castFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("The controller may cast a spell from the top of their library")
    void castsSpellFromLibraryTop() {
        harness.addToBattlefield(player1, new FutureSight());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("The controller may cast an instant from the top of their library")
    void castsInstantFromLibraryTop() {
        harness.addToBattlefield(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(shock);
    }

    @Test
    @DisplayName("Future Sight does not grant its controller access to another player's library")
    void onlyControllerMayUseFutureSight() {
        harness.addToBattlefield(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player2, List.of(shock));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player2, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(shock);
    }

    @Test
    @DisplayName("Reveals the controller's top library card to both players")
    void revealsControllerTopLibraryCardToBothPlayers() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new Shock()));
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Shock"));
        assertThat(harness.getConn2().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Shock"));
    }

    @Test
    @DisplayName("Losing all abilities removes Future Sight's land-play permission")
    void losingAllAbilitiesRemovesLandPlayPermission() {
        Permanent futureSight = harness.addToBattlefieldAndReturn(player1, new FutureSight());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, futureSight);
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
    }

    @Test
    @DisplayName("Losing all abilities removes Future Sight's spell-casting permission")
    void losingAllAbilitiesRemovesSpellCastingPermission() {
        Permanent futureSight = harness.addToBattlefieldAndReturn(player1, new FutureSight());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, futureSight);
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
    }

    @Test
    @DisplayName("Losing all abilities stops Future Sight from revealing the top card")
    void losingAllAbilitiesStopsTopCardReveal() {
        Permanent futureSight = harness.addToBattlefieldAndReturn(player1, new FutureSight());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, futureSight);
        harness.setLibrary(player1, List.of(new Shock()));
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .noneMatch(message -> message.contains("\"revealedLibraryTopCards\"")
                        && message.contains("Shock"));
        assertThat(harness.getConn2().getSentMessages())
                .noneMatch(message -> message.contains("\"revealedLibraryTopCards\"")
                        && message.contains("Shock"));
    }

    @Test
    void doesNotGrantAdditionalLandPlays() {
        harness.addToBattlefield(player1, new FutureSight());
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setLibrary(player1, List.of(first, second));

        harness.castFromLibraryTop(player1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(first.getId()));
    }

    @Test
    void doesNotWaiveManaCosts() {
        harness.addToBattlefield(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void creatureStillRequiresSorceryTiming() {
        harness.addToBattlefield(player1, new FutureSight());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.forceStep(TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    void landStillRequiresMainPhaseTiming() {
        harness.addToBattlefield(player1, new FutureSight());
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
    }

    @Test
    void canCastInstantDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    void canCastSuccessiveTopCardsInSameTurn() {
        harness.addToBattlefield(player1, new FutureSight());
        Shock first = new Shock();
        Shock second = new Shock();
        harness.setLibrary(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castFromLibraryTop(player1, player2.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second);
        harness.castFromLibraryTop(player1, player2.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
    }

    @Test
    void cannotCastShockWithAnEnchantmentAsItsTarget() {
        Permanent futureSight = harness.addToBattlefieldAndReturn(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, futureSight.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotCastShockWithoutATarget() {
        harness.addToBattlefield(player1, new FutureSight());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void canPayMandatoryLandSacrificeCostFromLibraryTop() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Harrow harrow = new Harrow();
        harness.setLibrary(player1, List.of(harrow));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFromLibraryTopWithAdditionalCost(player1, forest.getId());

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({BoneSplinters.class, KalitasTraitorOfGhet.class, GravebaneZombie.class})
    @DisplayName("A spell cast from the top of the library asks its sacrifice's death replacement before anything is paid")
    void libraryTopSacrificeAsksTheDeathReplacementBeforePayment() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card splinters = new BoneSplinters();
        harness.setLibrary(player1, List.of(splinters));
        harness.addMana(player1, ManaColor.BLACK, 1);

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().targetId(target.getId())
                .pay(CostPayment.permanents(CostId.ADDITIONAL_COST_SACRIFICE, List.of(zombie.getId()))).build());

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player1, "Gravebane Zombie");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(splinters);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);

        harness.handleListChoice(player1, "Put it into its owner's library");

        harness.assertNotOnBattlefield(player1, "Gravebane Zombie");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(zombie.getCard().getId());
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).containsExactly(splinters.getId());

        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @CardUsed({HalvarGodOfBattle.class})
    @DisplayName("A modal double-faced top card is playable when only its back face is affordable, and is cast as that face")
    void modalDoubleFacedTopCardIsPlayableAndCastAsItsAffordableBackFace() {
        harness.addToBattlefield(player1, new FutureSight());
        // Halvar, God of Battle costs {2}{W}{W}; its back face, Sword of the Realms, costs {1}{W}.
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards())
                .singleElement()
                .satisfies(view -> assertThat(view.id()).isEqualTo(halvar.getId()));

        // The client names the back face as the cast's face, X = 1.
        gs.playCardFromLibraryTop(gd, player1, 1, null);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Sword of the Realms"));
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Sword of the Realms");
        harness.assertNotOnBattlefield(player1, "Halvar, God of Battle");
    }

    @Test
    @CardUsed({HalvarGodOfBattle.class})
    @DisplayName("A modal double-faced top card is not playable when neither face is affordable")
    void modalDoubleFacedTopCardIsNotPlayableWhenNeitherFaceIsAffordable() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new HalvarGodOfBattle()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards()).isEmpty();
    }

    @Test
    @CardUsed({AgadeemsAwakening.class})
    @DisplayName("A modal double-faced top card cast as its {X} front face gets the X its caster announces")
    void modalDoubleFacedTopCardFrontFaceGetsAnnouncedX() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new AgadeemsAwakening()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castModalFromLibraryTopForX(player1, 0, 3, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Agadeem's Awakening");
            assertThat(entry.getXValue()).isEqualTo(3);
        });
    }

    @Test
    @CardUsed({Friarball.class})
    @DisplayName("A land played from the top of the library counts among the lands played this turn")
    void landPlayedFromLibraryTopCountsAmongLandsPlayedThisTurn() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromLibraryTop(player1);

        // Friarball copies itself once for the Forest's mana value, 0.
        harness.castFromHand(player1, new Friarball(), "{3}{W}");
        resolveAllTriggers();

        assertThat(gd.landsPlayedThisTurn.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2);
    }

    @Test
    @CardUsed({RaiseDead.class})
    @DisplayName("A single graveyard-target spell cast from the library top returns the target announced with the cast")
    void libraryTopSingleGraveyardTargetSpellReturnsItsTarget() {
        harness.addToBattlefield(player1, new FutureSight());
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new RaiseDead()));
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        prepareMainPhase();

        harness.castFromLibraryTop(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(creature);
    }

    @Test
    @CardUsed({MorbidPlunder.class, LlanowarElves.class})
    @DisplayName("A multi graveyard-target spell cast from the library top asks for its graveyard targets as it is cast")
    void libraryTopMultiGraveyardTargetSpellChoosesItsTargets() {
        harness.addToBattlefield(player1, new FutureSight());
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(new MorbidPlunder()));
        harness.setGraveyard(player1, List.of(bears, elves));
        harness.addMana(player1, ManaColor.BLACK, 3);
        prepareMainPhase();

        harness.castFromLibraryTop(player1);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());
        assertThat(gd.stack).isEmpty();

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId()));
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getSourceZone()).isEqualTo(Zone.LIBRARY));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(bears, elves);
        harness.assertInGraveyard(player1, "Morbid Plunder");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({AgadeemsAwakening.class, Memnite.class, LlanowarElves.class})
    @DisplayName("Agadeem's Awakening cast from the library top asks for its graveyard targets, each of mana value X or less")
    void libraryTopAgadeemsAwakeningChoosesItsTargets() {
        harness.addToBattlefield(player1, new FutureSight());
        Card memnite = new Memnite();
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new AgadeemsAwakening()));
        harness.setGraveyard(player1, List.of(memnite, elves, bears));
        harness.addMana(player1, ManaColor.BLACK, 3);
        prepareMainPhase();

        harness.castModalFromLibraryTopForX(player1, 0, 0, null);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(1);
        assertThat(choice.validCardIds()).containsExactly(memnite.getId());

        harness.handleMultipleCardsChosen(player1, List.of(memnite.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(elves, bears);
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("A split card on top is playable when only one half is affordable, and is cast as that half")
    void libraryTopSplitCardIsPlayableAndCastWhenOnlyOneHalfIsAffordable() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card fireIce = new FireIce();
        harness.setLibrary(player1, List.of(fireIce));
        // Ice costs {1}{U}; Fire's {1}{R} can't be paid (CR 709.3a).
        harness.addMana(player1, ManaColor.BLUE, 2);
        prepareMainPhase();

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards())
                .singleElement()
                .satisfies(view -> assertThat(view.id()).isEqualTo(fireIce.getId()));

        gs.playCardFromLibraryTop(gd, player1, 1, bears.getId());
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Ice"));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("A split card on top cast as one half pays that half's mana cost, not the other half's")
    void libraryTopSplitHalfPaysItsOwnManaCost() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card fireIce = new FireIce();
        harness.setLibrary(player1, List.of(fireIce));
        // {R}{R} pays Fire's {1}{R}, not Ice's {1}{U} (CR 709.3b).
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();

        assertThatThrownBy(() -> gs.playCardFromLibraryTop(gd, player1, 1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fireIce);
    }

    @Test
    @CardUsed(DiscoveryDispersal.class)
    @DisplayName("On an opponent's turn a split card on top can be cast as its instant half but not as its sorcery half")
    void libraryTopSplitCardIsTimedByTheHalfCast() {
        harness.addToBattlefield(player1, new FutureSight());
        Card discoveryDispersal = new DiscoveryDispersal();
        harness.setLibrary(player1, List.of(discoveryDispersal));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);

        // Only the chosen half is evaluated to see if it can be cast (CR 709.3a): Discovery is a sorcery.
        assertThatThrownBy(() -> harness.castModalFromLibraryTopForX(player1, 0, 0, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(discoveryDispersal);

        harness.castModalFromLibraryTopForX(player1, 1, 0, null);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dispersal"));
    }

    @Test
    @CardUsed({DiscoveryDispersal.class, MeddlingMage.class})
    @DisplayName("A spell name chosen for Meddling Mage stops only the split half of that name from being cast from the top")
    void libraryTopSplitCardNamedHalfIsForbiddenOnlyAsThatHalf() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent mage = harness.addToBattlefieldAndReturn(player2, new MeddlingMage());
        mage.setChosenName("Discovery");
        harness.setLibrary(player1, List.of(new DiscoveryDispersal()));
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castModalFromLibraryTopForX(player1, 0, 0, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.castModalFromLibraryTopForX(player1, 1, 0, null);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dispersal"));
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("A split card on top is not playable when neither half is affordable")
    void libraryTopSplitCardIsNotPlayableWhenNeitherHalfIsAffordable() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new FireIce()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        prepareMainPhase();

        assertThat(harness.publishedGameState(player1).playableLibraryTopCards()).isEmpty();
    }

    @Test
    @CardUsed({AgadeemsAwakening.class, Memnite.class, LlanowarElves.class, RuneclawBear.class, GrayOgre.class,
            HillGiant.class})
    @DisplayName("Agadeem's Awakening cast from the library top with X 3 offers creature cards of mana value 3 or less and returns the chosen ones")
    void libraryTopAgadeemsAwakeningChoosesItsTargetsWithXThree() {
        Card memnite = new Memnite();
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        Card runeclaw = new RuneclawBear();
        Card ogre = new GrayOgre();
        Card giant = new HillGiant();
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new AgadeemsAwakening()));
        harness.setGraveyard(player1, List.of(memnite, elves, bears, runeclaw, ogre, giant));
        prepareMainPhase();
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castModalFromLibraryTopForX(player1, 0, 3, null);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(4);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(memnite.getId(), elves.getId(), bears.getId(),
                runeclaw.getId(), ogre.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), runeclaw.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different mana values");

        harness.handleMultipleCardsChosen(player1, List.of(memnite.getId(), elves.getId(), bears.getId(), ogre.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Gray Ogre");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(runeclaw, giant);
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
