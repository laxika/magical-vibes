package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.m.MeddlingMage;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.k.KuldothaRebirth;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Slagstorm;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.CounterType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Galvanoth.class, GrizzlyBears.class, KuldothaRebirth.class, Pyroclasm.class, Shock.class, Slagstorm.class,
        Shatter.class})
class GalvanothTest extends BaseCardTest {

    // ===== Upkeep trigger — may look prompt =====

    @Test
    @DisplayName("Upkeep prompts with may ability to look at top card")
    void upkeepPromptsMayAbilityToLook() {
        harness.addToBattlefield(player1, new Galvanoth());

        advanceToUpkeep(player1);
        // MayEffect goes on the stack — resolve it to get prompt
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());
    }

    // ===== Declining to look =====

    @Test
    @DisplayName("A sorcery or instant on top with no legal target is not offered to cast")
    void spellWithNoLegalTargetIsNotOffered() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card shatter = new Shatter();
        gd.playerDecks.get(player1.getId()).addFirst(shatter);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.LibrarySearch).isFalse();
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(shatter);
    }

    @Test
    @DisplayName("Declining to look does nothing")
    void decliningToLookDoesNothing() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve MayEffect from stack
        harness.handleMayAbilityChosen(player1, false); // decline to look

        // Card is still on top of library
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(shock);
    }

    // ===== Non-instant/sorcery on top =====

    @Test
    @DisplayName("Looking at a creature card on top does not offer to cast")
    void nonInstantSorceryOnTopDoesNotOfferCast() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card bears = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(bears);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve MayEffect from stack
        harness.handleMayAbilityChosen(player1, true); // accept look — inner resolves inline, sees creature on top, no second may prompt

        // Card is still on top of library
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(bears);
    }

    // ===== Cast non-targeted sorcery from top =====

    @Test
    @DisplayName("Casting Pyroclasm from library deals 2 damage to all creatures without paying mana")
    void castNonTargetedSorceryFromLibrary() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefield(player2, new GrizzlyBears()); // 2/2

        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        advanceToUpkeep(player1);

        // MayEffect goes on stack — resolve it to get prompt
        harness.passBothPriorities();

        // First may: look at top card
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true); // inner resolves inline → sees Pyroclasm → cast offer

        // The cast offer: cast Pyroclasm
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0); // cast Pyroclasm

        // Pyroclasm is on the stack
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getCard()).isSameAs(pyroclasm);

        // Card removed from library
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(pyroclasm);

        // Resolve the spell
        harness.passBothPriorities();

        // Grizzly Bears (2/2) should be dead from 2 damage
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        // Pyroclasm goes to graveyard
        harness.assertInGraveyard(player1, "Pyroclasm");

        // No mana was spent
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    // ===== Cast targeted instant from top =====

    @Test
    @DisplayName("Casting Shock from library deals 2 damage to chosen target")
    void castTargetedInstantFromLibrary() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefield(player2, new GrizzlyBears()); // 2/2

        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        advanceToUpkeep(player1);

        // MayEffect goes on stack — resolve it to get prompt
        harness.passBothPriorities();

        // First may: look at top card
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true); // inner resolves inline → sees Shock → cast offer

        // The cast offer: cast Shock
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0); // cast Shock

        // Now should be prompted for target
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

        // Choose Grizzly Bears as target
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.handlePermanentChosen(player1, bearsId);

        // Shock is on the stack targeting Bears
        assertThat(gd.stack).isNotEmpty();
        assertThat(gd.stack.getLast().getCard()).isSameAs(shock);

        // Resolve the spell
        harness.passBothPriorities();

        // Grizzly Bears should be dead from 2 damage
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");

        // Shock goes to graveyard
        harness.assertInGraveyard(player1, "Shock");
    }

    // ===== Declining to cast =====

    @Test
    @DisplayName("Declining to cast leaves the card on top of library")
    void decliningToCastLeavesCardOnTop() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve MayEffect from stack
        harness.handleMayAbilityChosen(player1, true); // accept look — inner resolves inline → sees Shock → cast offer

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, -1); // decline to cast

        // Card is still on top of library
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(shock);
    }

    // ===== Empty library =====

    @Test
    @DisplayName("Empty library — looking does nothing")
    void emptyLibraryDoesNothing() {
        harness.addToBattlefield(player1, new Galvanoth());
        gd.playerDecks.get(player1.getId()).clear();

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve MayEffect from stack
        harness.handleMayAbilityChosen(player1, true); // accept look — inner resolves inline, library empty, nothing happens

        // No errors, game continues normally
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    // ===== Cast from library counts as spell cast =====

    @Test
    @DisplayName("Casting from library increments spells-cast-this-turn counter")
    void castFromLibraryCountsAsSpellCast() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);
        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve MayEffect from stack
        harness.handleMayAbilityChosen(player1, true); // accept look — inner resolves inline → cast offer
        harness.handleCardChosen(player1, 0); // cast Pyroclasm

        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isEqualTo(1);
    }

    // ===== Only triggers on controller's upkeep =====

    @Test
    @DisplayName("Does not trigger on opponent's upkeep")
    void doesNotTriggerOnOpponentUpkeep() {
        harness.addToBattlefield(player1, new Galvanoth());

        advanceToUpkeep(player2); // opponent's upkeep
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() instanceof Galvanoth);
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Looking at a creature on top privately shows its identity to the controller")
    void lookingAtCreatureShowsItOnlyToController() throws Exception {
        harness.addToBattlefield(player1, new Galvanoth());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        List<GameEventEnvelope> events = new ArrayList<>();

        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> events.addAll(batch.events()))) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(events)
                .filteredOn(event -> event.fact() instanceof GameEventFact.PrivateReveal reveal
                        && reveal.zone() == GameEventFact.RevealZone.LIBRARY
                        && reveal.subjectPlayerId().equals(player1.getId()))
                .isNotEmpty()
                .allSatisfy(event -> {
                    GameEventFact.PrivateReveal reveal = (GameEventFact.PrivateReveal) event.fact();
                    assertThat(reveal.cards()).extracting(GameEventFact.CardSnapshot::cardId)
                            .containsExactly(bears.getId());
                    assertThat(event.audience().playerIds()).containsExactly(player1.getId());
                });
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("A spell with a mandatory artifact sacrifice cannot be cast without an artifact")
    void cannotCastWithoutMandatorySacrifice() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card rebirth = new KuldothaRebirth();
        harness.setLibrary(player1, List.of(rebirth));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.LibrarySearch) {
            harness.handleCardChosen(player1, 0);
        }

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(rebirth);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == rebirth);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();
    }

    @Test
    @CardUsed({Ornithopter.class})
    @DisplayName("A spell cast from the top still pays its mandatory artifact sacrifice")
    void castFromTopPaysMandatorySacrifice() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefield(player1, new Ornithopter());
        UUID ornithopterId = harness.getPermanentId(player1, "Ornithopter");
        Card rebirth = new KuldothaRebirth();
        harness.setLibrary(player1, List.of(rebirth));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, ornithopterId);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == rebirth);
        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertInGraveyard(player1, "Ornithopter");
    }

    @Test
    @DisplayName("A modal sorcery's mode is chosen during casting before opponents can respond")
    void modalSpellChoosesModeBeforeGoingOnStack() {
        harness.addToBattlefield(player1, new Galvanoth());
        Card slagstorm = new Slagstorm();
        harness.setLibrary(player1, List.of(slagstorm));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleListChoice(player1, "Slagstorm deals 3 damage to each player");
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(slagstorm.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 17);
        harness.assertOnBattlefield(player1, "Galvanoth");
        harness.assertInGraveyard(player1, "Slagstorm");
    }

    @Test
    @CardUsed({WearTear.class, AngelicChorus.class})
    @DisplayName("A split card on top is cast as a half with a legal target, chosen before it is put on the stack")
    void splitCardOnTopIsCastAsAHalfWithALegalTarget() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefield(player2, new AngelicChorus());
        UUID chorusId = harness.getPermanentId(player2, "Angelic Chorus");
        WearTear wearTear = new WearTear();
        gd.playerDecks.get(player1.getId()).addFirst(wearTear);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        // Tear, the only half that may be cast, is cast without a question and targets an enchantment.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(chorusId);
        harness.handlePermanentChosen(player1, chorusId);

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Tear");
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(chorusId);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(wearTear);

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Angelic Chorus");
    }

    @Test
    @CardUsed({WearTear.class})
    @DisplayName("A split card on top with no castable half stays on top of the library")
    void splitCardWithNoCastableHalfStaysOnTop() {
        harness.addToBattlefield(player1, new Galvanoth());
        WearTear wearTear = new WearTear();
        gd.playerDecks.get(player1.getId()).addFirst(wearTear);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wearTear.getId()));
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(wearTear);
    }

    @Test
    @CardUsed({WearTear.class, AngelicChorus.class, FountainOfYouth.class, MeddlingMage.class})
    @DisplayName("A split card cast without paying offers no half with a forbidden name (CR 709.3a)")
    void splitCardOffersNoHalfWithForbiddenName() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefieldAndReturn(player2, new MeddlingMage()).setChosenName("Tear");
        harness.addToBattlefield(player2, new AngelicChorus());
        harness.addToBattlefield(player2, new FountainOfYouth());
        gd.playerDecks.get(player1.getId()).addFirst(new WearTear());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        // Wear, the only half not named, is cast without a question and targets an artifact.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(harness.getPermanentId(player2, "Fountain of Youth"));
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("An opponent's Teferi, Time Raveler stops the cast: the card isn't offered and stays on top of the library")
    void opponentsTeferiStopsTheCast() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card pyroclasm = new Pyroclasm();
        gd.playerDecks.get(player1.getId()).addFirst(pyroclasm);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.LibrarySearch).isFalse();

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(pyroclasm.getId()));
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(pyroclasm);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed({RuleOfLaw.class, WearTear.class, AngelicChorus.class})
    @DisplayName("Rule of Law after a spell this turn stops each half of a split card, which stays on top of the library")
    void ruleOfLawStopsEachHalfOfASplitCard() {
        harness.addToBattlefield(player1, new Galvanoth());
        harness.addToBattlefield(player1, new RuleOfLaw());
        harness.addToBattlefield(player2, new AngelicChorus());
        WearTear wearTear = new WearTear();
        gd.playerDecks.get(player1.getId()).addFirst(wearTear);
        harness.setHand(player1, List.of(new Shock()));

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wearTear.getId()));
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(wearTear);
    }
}
