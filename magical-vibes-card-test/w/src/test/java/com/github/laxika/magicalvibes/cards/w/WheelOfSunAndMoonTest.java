package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.b.BadDeal;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.c.CruelEdict;
import com.github.laxika.magicalvibes.cards.c.CruelUltimatum;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.d.Demystify;
import com.github.laxika.magicalvibes.cards.d.DistortionStrike;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.s.StealTheShow;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WheelOfSunAndMoon.class, CruelEdict.class, GrizzlyBears.class, Millstone.class,
        Demystify.class, DistortionStrike.class, MindRot.class, RuleOfLaw.class})
class WheelOfSunAndMoonTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Wheel of Sun and Moon attaches it to the target player")
    void resolvingAttachesToPlayer() {
        harness.setHand(player1, List.of(new WheelOfSunAndMoon()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Wheel of Sun and Moon")
                        && p.isAttached()
                        && p.getAttachedTo().equals(player2.getId()));
    }

    @Test
    @DisplayName("Enchanted player's milled card is put on the bottom of their library, not the graveyard")
    void milledCardGoesToBottomOfLibrary() {
        placeWheelOnPlayer(player2, player2); // controlled by and enchanting player2
        addReadyMillstone(player1);            // player1's only permanent → index 0
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        // Nothing hit the graveyard
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        // The milled card is now on the bottom of the library
        List<Card> deck = gd.playerDecks.get(player2.getId());
        assertThat(deck).hasSize(2);
        assertThat(deck.get(deck.size() - 1).getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("Enchanted player's creature is put on the bottom of their library instead of dying")
    void dyingCreatureGoesToBottomOfLibrary() {
        placeWheelOnPlayer(player1, player2);
        harness.addToBattlefield(player2, new GrizzlyBears());
        int deckSizeBefore = gd.playerDecks.get(player2.getId()).size();

        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(deckSizeBefore + 1);
        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("A non-enchanted player's milled cards still go to the graveyard")
    void nonEnchantedPlayerUnaffected() {
        placeWheelOnPlayer(player2, player2); // Wheel enchants player2, not player1
        addReadyMillstone(player1);           // player1's only permanent → index 0
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        // Wheel enchants player2, so player1's milled card hits the graveyard normally
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A destroyed Wheel enchanting its owner replaces its own graveyard move")
    void destroyedWheelGoesToItsOwnersLibrary() {
        Permanent wheel = placeWheelOnPlayer(player2, player2);
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new Demystify()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, wheel.getId());

        harness.assertNotOnBattlefield(player2, "Wheel of Sun and Moon");
        harness.assertNotInGraveyard(player2, "Wheel of Sun and Moon");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(wheel.getCard());
    }

    @Test
    @DisplayName("The enchanted player chooses the bottom order of simultaneously milled cards")
    void enchantedPlayerChoosesMilledCardOrder() {
        placeWheelOnPlayer(player1, player2);
        addReadyMillstone(player1);
        GrizzlyBears first = new GrizzlyBears();
        RuleOfLaw second = new RuleOfLaw();
        CruelEdict remaining = new CruelEdict();
        harness.setLibrary(player2, List.of(first, second, remaining));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        var choice = gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.toBottom()).isTrue();
        assertThat(choice.cards()).containsExactly(first, second);
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(remaining, second, first);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A resolving sorcery goes to the bottom of its enchanted owner's library")
    void resolvedSpellGoesToBottom() {
        placeWheelOnPlayer(player2, player1);
        CruelEdict spell = new CruelEdict();
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Discarded cards go to the bottom of the enchanted player's library")
    void discardedCardsGoToBottom() {
        placeWheelOnPlayer(player1, player2);
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.setLibrary(player2, List.of());
        harness.setHand(player2, List.of(first, second));
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Destroying a Wheel enchanting another player ends its replacement effect")
    void replacementStopsWhenWheelLeavesBattlefield() {
        Permanent wheel = placeWheelOnPlayer(player1, player2);
        harness.setHand(player1, List.of(new Demystify()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, wheel.getId());
        harness.assertInGraveyard(player1, "Wheel of Sun and Moon");

        addReadyMillstone(player1);
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.setLibrary(player2, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class})
    @DisplayName("A dying creature's controller is offered both Wheel of Sun and Moon and Kalitas")
    void dyingCreatureOffersWheelAndKalitasReplacements() {
        placeWheelOnPlayer(player2, player2);
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card filler = new Millstone();
        harness.setLibrary(player2, List.of(filler));
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder(
                "Put it on the bottom of its owner's library", "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player2, "Grizzly Bears");

        harness.handleListChoice(player2, "Put it on the bottom of its owner's library");

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getId)
                .containsExactly(filler.getId(), bears.getCard().getId());
        assertThat(gd.findExiledCard(bears.getCard().getId())).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class})
    @DisplayName("Choosing Kalitas over Wheel of Sun and Moon exiles the dying creature and makes a Zombie")
    void choosingKalitasOverWheelExilesTheCreature() {
        placeWheelOnPlayer(player2, player2);
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new CruelEdict()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleListChoice(player2, "Kalitas, Traitor of Ghet");

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.findExiledCard(bears.getCard().getId())).isNotNull();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken());
    }

    private Permanent placeWheelOnPlayer(Player controller, Player enchantedPlayer) {
        Permanent wheel = harness.addToBattlefieldAndReturn(controller, new WheelOfSunAndMoon());
        wheel.setAttachedTo(enchantedPlayer.getId());
        return wheel;
    }

    private Permanent addReadyMillstone(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new Millstone());
        perm.setSummoningSick(false);
        return perm;
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({LeylineOfTheVoid.class})
    @DisplayName("A destroyed Wheel enchanting its owner lets its controller choose between itself and Leyline of the Void")
    void destroyedWheelsControllerChoosesBetweenWheelAndLeyline() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        Permanent wheel = placeWheelOnPlayer(player2, player2);
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new Demystify()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, wheel.getId());

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder(
                "Put it on the bottom of its owner's library", "Exile it");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(wheel);

        harness.handleListChoice(player2, "Exile it");

        harness.assertNotOnBattlefield(player2, "Wheel of Sun and Moon");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(wheel.getCard());
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({LeylineOfTheVoid.class})
    @DisplayName("Choosing Wheel of Sun and Moon over Leyline of the Void puts the destroyed Wheel into its owner's library")
    void choosingWheelOverLeylinePutsTheWheelIntoTheLibrary() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        Permanent wheel = placeWheelOnPlayer(player2, player2);
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new Demystify()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, wheel.getId());
        harness.handleListChoice(player2, "Put it on the bottom of its owner's library");

        harness.assertNotOnBattlefield(player2, "Wheel of Sun and Moon");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(wheel.getCard());
        assertThat(gd.findExiledCard(wheel.getCard().getId())).isNull();
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({LeylineOfTheVoid.class, HolyStrength.class, Unsummon.class})
    @DisplayName("An Aura left enchanting nothing lets its controller choose between Wheel and Leyline before it leaves")
    void orphanedAurasControllerChoosesBetweenWheelAndLeyline() {
        Permanent aura = setUpOrphanedAuraUnderWheelAndLeyline();

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder(
                "Put it on the bottom of its owner's library", "Exile it");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(aura);

        harness.handleListChoice(player2, "Put it on the bottom of its owner's library");

        harness.assertNotOnBattlefield(player2, "Holy Strength");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(aura.getCard());
        assertThat(gd.findExiledCard(aura.getCard().getId())).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({LeylineOfTheVoid.class, HolyStrength.class, Unsummon.class})
    @DisplayName("Choosing Leyline of the Void over Wheel exiles the Aura left enchanting nothing")
    void choosingLeylineExilesTheOrphanedAura() {
        Permanent aura = setUpOrphanedAuraUnderWheelAndLeyline();

        harness.handleListChoice(player2, "Exile it");

        harness.assertNotOnBattlefield(player2, "Holy Strength");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(aura.getCard());
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed({HolyStrength.class, Unsummon.class})
    @DisplayName("An Aura left enchanting nothing goes to the bottom of its enchanted owner's library without a question")
    void orphanedAuraWithOnlyTheWheelGoesToTheLibrary() {
        placeWheelOnPlayer(player2, player2);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(bears.getId());
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertNotOnBattlefield(player2, "Holy Strength");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(aura.getCard());
    }

    @Test
    @FailOnLegacyDepartureFallback
    @CardUsed({LeylineOfTheVoid.class, HolyStrength.class, Forest.class})
    @DisplayName("An Aura attached to an illegal object lets its controller choose between Wheel and Leyline before it leaves")
    void illegallyAttachedAurasControllerChoosesBetweenWheelAndLeyline() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        placeWheelOnPlayer(player2, player2);
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(forest.getId());
        harness.setLibrary(player2, List.of());

        harness.runStateBasedActions();

        var choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder(
                "Put it on the bottom of its owner's library", "Exile it");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(aura);

        harness.handleListChoice(player2, "Put it on the bottom of its owner's library");

        harness.assertNotOnBattlefield(player2, "Holy Strength");
        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(aura.getCard());
        assertThat(gd.findExiledCard(aura.getCard().getId())).isNull();
    }

    private Permanent setUpOrphanedAuraUnderWheelAndLeyline() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        placeWheelOnPlayer(player2, player2);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(bears.getId());
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        return aura;
    }

    @Test
    @DisplayName("Nonland cards milled for rad counters cost life and counters when they go to the library")
    void radCountersCountNonlandCardsPutIntoTheLibrary() {
        placeWheelOnPlayer(player1, player2);
        gd.playerRadCounters.put(player2.getId(), 2);
        harness.setLibrary(player2, List.of(new Forest(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.forceActivePlayer(player2);
        gd.turnNumber = 2;
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();

        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player2.getId())).hasSize(3);
        assertThat(gd.playerRadCounters.getOrDefault(player2.getId(), 0)).isZero();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A rebound spell's controller chooses between rebound and the bottom of their library")
    void reboundCompetesWithTheWheel() {
        placeWheelOnPlayer(player2, player1);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card strike = new DistortionStrike();
        harness.setHand(player1, List.of(strike));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, bears.getId());

        assertThat(harness.optionLabels(player1)).containsExactly("Put it on the bottom of its owner's library",
                "Exile it with rebound");
        harness.handleListChoice(player1, "Put it on the bottom of its owner's library");
        assertThat(gd.playerDecks.get(player1.getId())).last().isEqualTo(strike);
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("The enchanted player chooses the bottom order of cards picked for one discard")
    void enchantedPlayerChoosesDiscardedCardOrder() {
        placeWheelOnPlayer(player1, player2);
        GrizzlyBears first = new GrizzlyBears();
        RuleOfLaw second = new RuleOfLaw();
        CruelEdict top = new CruelEdict();
        harness.setLibrary(player2, List.of(top));
        harness.setHand(player2, List.of(first, second));
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        orderBottomReversed(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(top, second, first);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(WitsEnd.class)
    @DisplayName("The enchanted player chooses the bottom order of a whole hand discarded together")
    void enchantedPlayerChoosesDiscardedHandOrder() {
        placeWheelOnPlayer(player1, player2);
        GrizzlyBears first = new GrizzlyBears();
        RuleOfLaw second = new RuleOfLaw();
        harness.setLibrary(player2, List.of());
        harness.setHand(player2, List.of(first, second));
        harness.setHand(player1, List.of(new WitsEnd()));
        harness.addMana(player1, ManaColor.BLACK, 7);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        orderBottomReversed(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second, first);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(BadDeal.class)
    @DisplayName("The rest of a spell that makes each opponent discard waits for the bottom order")
    void restOfTheSpellWaitsForTheOrderOfAnEachOpponentDiscard() {
        placeWheelOnPlayer(player1, player2);
        GrizzlyBears first = new GrizzlyBears();
        RuleOfLaw second = new RuleOfLaw();
        harness.setLibrary(player2, List.of());
        harness.setHand(player2, List.of(first, second));
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new BadDeal()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 1);

        harness.assertLife(player2, 20);
        orderBottomReversed(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second, first);
        harness.assertLife(player2, 18);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(CruelUltimatum.class)
    @DisplayName("The rest of a spell that makes one player discard waits for the bottom order")
    void restOfTheSpellWaitsForTheOrderOfATargetedDiscard() {
        placeWheelOnPlayer(player1, player2);
        GrizzlyBears first = new GrizzlyBears();
        RuleOfLaw second = new RuleOfLaw();
        harness.setLibrary(player2, List.of());
        harness.setHand(player2, List.of(first, second));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new CruelUltimatum()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        harness.assertLife(player2, 20);
        orderBottomReversed(first, second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second, first);
        harness.assertLife(player2, 15);
        harness.assertLife(player1, 25);
    }

    @Test
    @CardUsed({StealTheShow.class, Forest.class})
    @DisplayName("Drawing as many as were discarded waits for the bottom order")
    void drawingThatManyWaitsForTheOrder() {
        placeWheelOnPlayer(player1, player2);
        GrizzlyBears first = new GrizzlyBears();
        RuleOfLaw second = new RuleOfLaw();
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player2, List.of(first, second));
        harness.setHand(player1, List.of(new StealTheShow()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0}, List.of(player2.getId()), null);
        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 2);
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        orderBottomReversed(first, second);
        assertThat(gd.playerHands.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Forest", "Rule of Law");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(first);
    }

    private void orderBottomReversed(Card first, Card second) {
        var choice = gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.toBottom()).isTrue();
        assertThat(choice.cards()).containsExactly(first, second);
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(List.of(1, 0)));
    }
}
