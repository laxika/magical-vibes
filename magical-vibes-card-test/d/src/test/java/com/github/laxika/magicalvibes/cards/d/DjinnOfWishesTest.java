package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.r.ReactorRaid;
import com.github.laxika.magicalvibes.cards.m.MidgarCityOfMako;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.b.BarkchannelPathway;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.i.IzzetCharm;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.h.HaakonStromgaldScourge;
import com.github.laxika.magicalvibes.cards.k.KalonianBehemoth;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;

@CardUsed({ReactorRaid.class, MidgarCityOfMako.class, DjinnOfWishes.class, GrizzlyBears.class, Pyroclasm.class, Shock.class, Forest.class,
        DemonOfCatastrophes.class, HaakonStromgaldScourge.class, KalonianBehemoth.class})
class DjinnOfWishesTest extends BaseCardTest {

    private void addDjinnMana() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    private void addDjinnToBattlefield() {
        harness.addToBattlefieldAndReturn(player1, new DjinnOfWishes()).setCounterCount(CounterType.WISH, 3);
    }

    // ===== Enters with wish counters =====

    @Test
    @DisplayName("Enters the battlefield with 3 wish counters when cast")
    void entersWithThreeWishCounters() {
        harness.setHand(player1, List.of(new DjinnOfWishes()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castCreature(player1, 0);
        harness.passBothPriorities(); // resolve creature spell

        var permanents = gd.playerBattlefields.get(player1.getId());
        assertThat(permanents).hasSize(1);
        assertThat(permanents.getFirst().getCounterCount(CounterType.WISH)).isEqualTo(3);
    }

    // ===== Activate ability — non-targeted spell =====

    @Test
    @DisplayName("Activating ability reveals top card and can cast non-targeted sorcery for free")
    void activateAbilityCastsNonTargetedSorceryForFree() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new GrizzlyBears()); // 2/2
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // The free cast offer of Pyroclasm
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);

        // Pyroclasm is on the stack
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getCard()).isSameAs(pyroclasm);

        // Resolve Pyroclasm
        harness.passBothPriorities();

        // Grizzly Bears (2/2) should be dead
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        // Wish counter was removed
        var djinn = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(djinn.getCounterCount(CounterType.WISH)).isEqualTo(2);
    }

    // ===== Activate ability — targeted instant =====

    @Test
    @DisplayName("Activating ability with targeted instant prompts for target")
    void activateAbilityWithTargetedInstant() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new GrizzlyBears()); // 2/2
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // The free cast offer of Shock
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);

        // Target prompt
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.handlePermanentChosen(player1, bearsId);

        // Shock is on the stack
        assertThat(gd.stack).isNotEmpty();

        // Resolve Shock
        harness.passBothPriorities();

        // Grizzly Bears should be dead
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    // ===== Decline to play — card is exiled =====

    @Test
    @DisplayName("Declining to play exiles the top card")
    void decliningToPlayExilesCard() {
        addDjinnToBattlefield();
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // The free cast offer of Shock
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, -1); // decline

        // Card is exiled
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Shock"));
        // Card removed from library
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(shock);
    }

    // ===== Play a land from top =====

    @Test
    @DisplayName("Can play a land from top of library if no land played this turn")
    void canPlayLandFromTop() {
        addDjinnToBattlefield();
        Card forest = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(forest);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // May prompt: play Forest?
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        // Forest is on the battlefield
        harness.assertOnBattlefield(player1, "Forest");
        // Removed from library
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest);
        // Land play was consumed
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A revealed land may be played on its controller's turn outside a main phase, as their land play")
    void canPlayLandFromTopDuringCombat() {
        addDjinnToBattlefield();
        Card forest = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(forest);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId())).noneMatch(c -> c.getName().equals("Forest"));
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining to play a revealed land exiles it")
    void decliningLandExilesIt() {
        addDjinnToBattlefield();
        Card forest = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(forest);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getName().equals("Forest"));
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }

    // ===== Land already played — land gets exiled =====

    @Test
    @DisplayName("Land is exiled if player already played a land this turn")
    void landExiledIfAlreadyPlayedLand() {
        addDjinnToBattlefield();
        Card forest = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(forest);

        // Simulate having already played a land
        gd.payLandDrop(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // No may prompt — land is exiled directly
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Forest"));
        // Removed from library
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(forest);
    }

    // ===== Empty library =====

    @Test
    @DisplayName("Empty library — ability resolves without error")
    void emptyLibraryDoesNothing() {
        addDjinnToBattlefield();
        gd.playerDecks.get(player1.getId()).clear();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // No error, game continues
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    // ===== Cannot activate without wish counters =====

    @Test
    @DisplayName("Cannot activate ability without wish counters")
    void cannotActivateWithoutWishCounters() {
        addDjinnToBattlefield();
        // Remove all wish counters
        gd.playerBattlefields.get(player1.getId()).getFirst().setCounterCount(CounterType.WISH, 0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    // ===== Cast creature from top =====

    @Test
    @DisplayName("Can cast a creature from top of library without paying mana cost")
    void canCastCreatureFromTop() {
        addDjinnToBattlefield();
        Card bears = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(bears);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities(); // resolve the ability

        // The free cast offer of Grizzly Bears
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);

        // Grizzly Bears is on the stack
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getCard()).isSameAs(bears);

        // Resolve the creature spell
        harness.passBothPriorities();

        // Grizzly Bears is on the battlefield
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        // Removed from library
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    void landIsExiledOnOpponentsTurn() {
        addDjinnToBattlefield();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(forest);
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }

    @Test
    void canCastSorceryDuringOpponentsTurn() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().getCounterCount(CounterType.WISH))
                .isEqualTo(2);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.stack.getLast().getCard()).isSameAs(pyroclasm);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void mandatorySacrificeMustBePaidBeforeCastingRevealedCreature() {
        addDjinnToBattlefield();
        Card demon = new DemonOfCatastrophes();
        harness.setLibrary(player1, List.of(demon));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == demon);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Djinn of Wishes"));
        harness.assertNotOnBattlefield(player1, "Djinn of Wishes");
        assertThat(gd.stack.getLast().getCard()).isSameAs(demon);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Demon of Catastrophes");
    }

    @Test
    void cardThatCannotBeCastFromLibraryIsExiled() {
        addDjinnToBattlefield();
        Card haakon = new HaakonStromgaldScourge();
        harness.setLibrary(player1, List.of(haakon));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(haakon);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(haakon);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == haakon);
    }

    @Test
    void revealedSpellCannotTargetCreatureWithShroud() {
        addDjinnToBattlefield();
        UUID behemothId = harness.addToBattlefieldAndReturn(player2, new KalonianBehemoth()).getId();
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Shock()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        var choice = (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        List<UUID> offeredTargets = List.copyOf(choice.validPermanentIds());
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();

        assertThat(offeredTargets).doesNotContain(behemothId);
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Kalonian Behemoth");
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler stops the cast, so the revealed card is exiled")
    void opponentsTeferiStopsTheCastAndTheCardIsExiled() {
        addDjinnToBattlefield();
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(pyroclasm.getId()));
        assertThat(gd.findExiledCard(pyroclasm.getId())).isNotNull();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class})
    @DisplayName("The revealed spell played without paying its mana cost pays its cost increase from the pool")
    void freePlayPaysCostIncreaseFromThePool() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).anyMatch(se -> se.getCard() == pyroclasm);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("Declining to pay the revealed spell's cost increase leaves it unplayed, and it is exiled")
    void decliningTheCostIncreaseExilesTheCard() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard() == pyroclasm);
        assertThat(mountain.isTapped()).isFalse();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(pyroclasm);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(pyroclasm);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A targeted revealed spell chooses its target before its cost increase is asked")
    void targetIsChosenBeforeTheCostIncrease() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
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
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(shock);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("Declining the cost increase after the target is chosen leaves the spell unplayed, and it is exiled")
    void decliningAfterTheTargetExilesTheCard() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard() == shock);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(shock);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, BloodPet.class, Abrade.class, Mountain.class, Millstone.class})
    @DisplayName("A revealed modal spell chooses its mode and target before its cost increase is asked, and a mana ability removing the target doesn't stop the cast")
    void modalSpellChoosesModeAndTargetBeforeTheCostIncrease() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player2, new Millstone());
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player1, new BloodPet());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card abrade = new Abrade();
        gd.playerDecks.get(player1.getId()).addFirst(abrade);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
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
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(abrade);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class, IzzetCharm.class})
    @DisplayName("A revealed modal spell's untargeted mode is chosen before its cost increase is asked")
    void untargetedModeIsChosenBeforeTheCostIncrease() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card charm = new IzzetCharm();
        gd.playerDecks.get(player1.getId()).addFirst(charm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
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
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(charm);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class, IzzetCharm.class})
    @DisplayName("Declining the cost increase after choosing a mode leaves the spell unplayed, and it is exiled")
    void decliningAfterTheModeExilesTheCard() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        Card charm = new IzzetCharm();
        gd.playerDecks.get(player1.getId()).addFirst(charm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, "Draw two cards, then discard two cards");
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(se -> se.getCard().getId().equals(charm.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(charm);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(charm);
    }

    @Test
    @CardUsed({Abrade.class})
    @DisplayName("A revealed modal spell with one mode that has a legal target is cast in that mode without asking")
    void castsTheOnlyModeWithALegalTarget() {
        addDjinnToBattlefield();
        Card abrade = new Abrade();
        gd.playerDecks.get(player1.getId()).addFirst(abrade);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(gd.playerBattlefields.get(player1.getId()).getFirst().getId());
    }

    @Test
    @CardUsed({Abrade.class})
    @DisplayName("A revealed modal spell with no mode that has a legal target can't be played, and is exiled")
    void modalSpellWithoutALegalModeIsExiled() {
        addDjinnToBattlefield();
        Card abrade = new Abrade();
        gd.playerDecks.get(player1.getId()).addFirst(abrade);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).noneMatch(se -> se.getCard().getId().equals(abrade.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(abrade);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(abrade);
    }

    @Test
    @CardUsed({Abrade.class, FountainOfYouth.class})
    @DisplayName("A revealed modal spell's later mode is judged by its own target filter and can be cast")
    void laterModeIsJudgedByItsOwnTargetFilter() {
        addDjinnToBattlefield();
        harness.addToBattlefield(player2, new FountainOfYouth());
        Card abrade = new Abrade();
        gd.playerDecks.get(player1.getId()).addFirst(abrade);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Abrade deals 3 damage to target creature", "Destroy target artifact");
        harness.handleListChoice(player1, "Destroy target artifact");
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Fountain of Youth"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
    }

    /** Activates Djinn of Wishes with {@code card} on top of the library and accepts the offer to play it. */
    private void revealAndAccept(Card card) {
        addDjinnToBattlefield();
        gd.playerDecks.get(player1.getId()).addFirst(card);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        addDjinnMana();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
    }

    @Test
    @CardUsed({BarkchannelPathway.class})
    @DisplayName("A revealed modal double-faced land is played with the face its player chooses")
    void revealedModalLandIsPlayedAsTheChosenFace() {
        BarkchannelPathway pathway = new BarkchannelPathway();
        revealAndAccept(pathway);
        harness.handleListChoice(player1, "Play Tidechannel Pathway");

        assertThat(findPermanent(player1, "Tidechannel Pathway").getOriginalCard()).isSameAs(pathway);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(pathway);
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({KazanduMammoth.class})
    @DisplayName("A revealed creature card with a land back face can be played as the land")
    void revealedSpellWithLandBackFaceIsPlayedAsTheLand() {
        KazanduMammoth mammoth = new KazanduMammoth();
        revealAndAccept(mammoth);
        harness.handleListChoice(player1, "Play Kazandu Valley");

        assertThat(findPermanent(player1, "Kazandu Valley").getOriginalCard()).isSameAs(mammoth);
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({KazanduMammoth.class})
    @DisplayName("A revealed creature card with a land back face can be cast for free instead")
    void revealedSpellWithLandBackFaceIsCastInstead() {
        KazanduMammoth mammoth = new KazanduMammoth();
        revealAndAccept(mammoth);
        harness.handleListChoice(player1, "Cast Kazandu Mammoth");

        assertThat(gd.stack.getLast().getPhysicalCard()).isSameAs(mammoth);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Kazandu Mammoth");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }

    @Test
    @CardUsed({MidgarCityOfMako.class, ReactorRaid.class})
    @DisplayName("A revealed land card with an Adventure can be cast for free as that Adventure")
    void revealedLandWithAdventureIsCastAsTheAdventure() {
        MidgarCityOfMako midgar = new MidgarCityOfMako();
        revealAndAccept(midgar);
        harness.handleListChoice(player1, "Cast Reactor Raid");

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Reactor Raid");
        assertThat(gd.stack.getLast().getPhysicalCard()).isSameAs(midgar);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(midgar);
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isZero();
    }

    @Test
    @CardUsed({MidgarCityOfMako.class, ReactorRaid.class})
    @DisplayName("A revealed land card with an Adventure can still be played as the land")
    void revealedLandWithAdventureIsPlayedAsTheLand() {
        revealAndAccept(new MidgarCityOfMako());
        harness.handleListChoice(player1, "Play Midgar, City of Mako");

        harness.assertOnBattlefield(player1, "Midgar, City of Mako");
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }
}
