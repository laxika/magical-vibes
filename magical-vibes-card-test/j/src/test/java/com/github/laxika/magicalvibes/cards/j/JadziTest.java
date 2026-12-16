package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.a.AngelicChorus;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.TeachByExample;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.TendThePests;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.r.RuleOfLaw;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Jadzi.class, Forest.class, GrizzlyBears.class, Shock.class})
class JadziTest extends BaseCardTest {

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, WearTear.class, AngelicChorus.class})
    @DisplayName("A revealed split card is cast as one half, and Thalia's tax applies to its {1}")
    void splitCardHalfPaysTheTaxedAlternativeCost() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player2, new AngelicChorus());
        WearTear topCard = new WearTear();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, "Tear — Destroy target enchantment");
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Angelic Chorus"));

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Tear"));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Magecraft puts a revealed land onto the battlefield without playing it")
    void magecraftPutsLandOntoBattlefield() {
        addCreatureReady(player1, new Jadzi());
        Forest topLand = new Forest();
        harness.setLibrary(player1, List.of(topLand, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertOnBattlefield(player1, topLand.getName());
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    @Test
    @DisplayName("Magecraft may cast a revealed nonland card for one mana")
    void magecraftCastsRevealedNonlandForOneMana() {
        addCreatureReady(player1, new Jadzi());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();

        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, topCard.getName());
    }

    @Test
    @DisplayName("Declining the offered cast leaves the revealed nonland card on top of the library")
    void decliningTheCastLeavesTheCardOnTop() {
        addCreatureReady(player1, new Jadzi());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, -1);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == topCard);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(topCard);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class})
    @DisplayName("Thalia's tax applies to the {1} alternative cost, so the noncreature spell costs {2}")
    void costIncreaseAppliesToTheAlternativeCost() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Pyroclasm topCard = new Pyroclasm();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == topCard);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(topCard);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class})
    @DisplayName("With only {1} left under Thalia, the noncreature spell isn't offered and stays on top")
    void unpayableTaxedCostIsNotOffered() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Pyroclasm topCard = new Pyroclasm();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == topCard);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(topCard);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class, Mountain.class})
    @DisplayName("The taxed {2} may be paid by tapping lands while the payment is asked")
    void taxedCostIsPaidWithUntappedLands() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Pyroclasm topCard = new Pyroclasm();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(first));
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(second));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == topCard);
        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Mountain.class})
    @DisplayName("A revealed targeted spell chooses its target before its taxed {2} is asked")
    void targetedSpellChoosesTargetBeforeTheTaxedCost() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Shock topCard = new Shock();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(first));
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(second));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        // Casting it triggers Jadzi's magecraft again, so the trigger sits above the spell.
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == topCard
                && player2.getId().equals(entry.getTargetId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Pyroclasm.class, Mountain.class})
    @DisplayName("Declining the taxed payment leaves the spell uncast on top of the library")
    void decliningTheTaxedPaymentLeavesTheCardOnTop() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        Pyroclasm topCard = new Pyroclasm();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == topCard);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(topCard);
    }

    @Test
    @DisplayName("With no way to pay the {1}, nothing is asked and the revealed nonland card stays on top")
    void decliningRevealedNonlandLeavesItOnTop() {
        addCreatureReady(player1, new Jadzi());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(topCard);
    }

    @Test
    @DisplayName("A revealed modal double-faced card can be cast using its back face")
    void revealedModalCardCanUseBackFace() {
        addCreatureReady(player1, new Jadzi());
        Jadzi topCard = new Jadzi();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();

        harness.handleListChoice(player1, "Cast Journey to the Oracle");

        // The back face is cast as a sorcery spell (CR 712.6e), so the battlefield Jadzi's magecraft triggers
        // for it and puts the next revealed land (the Forest) onto the battlefield.
        assertThat(gd.stack.getLast().getDescription()).contains("ability");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Journey to the Oracle");
    }

    @Test
    @DisplayName("Journey to the Oracle returns itself after putting in the eighth land")
    void journeyReturnsAfterPuttingInEighthLand() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefield(player1, new Forest());
        }

        Jadzi card = new Jadzi();
        Forest land = new Forest();
        harness.setHand(player1, List.of(card, land, new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(8);
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(handCard -> handCard.getName().equals(card.getName()));
    }

    @Test
    @DisplayName("Jadzi's discard ability returns it to its owner's hand")
    void discardAbilityReturnsJadzi() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent jadzi = addCreatureReady(player1, new Jadzi());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getName().equals(jadzi.getCard().getName()));
    }

    @Test
    @DisplayName("Journey to the Oracle returns itself as part of its resolution, not by a separate trigger")
    void journeyReturnsDuringItsResolutionWithoutASeparateTrigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 8; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        Jadzi journey = new Jadzi();
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setHand(player1, List.of(journey, discarded));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castModalSorcery(player1, 0, 1, List.of());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(journey);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Journey to the Oracle with fewer than eight lands offers no discard")
    void journeyBelowEightLandsDoesNotOfferDiscard() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        Jadzi journey = new Jadzi();
        GrizzlyBears retained = new GrizzlyBears();
        harness.setHand(player1, List.of(journey, retained));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castModalSorcery(player1, 0, 1, List.of());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(retained);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(journey);
    }

    @Test
    @CardUsed({TendThePests.class})
    @DisplayName("A revealed spell whose sacrifice cost can't be paid isn't cast and stays on top")
    void magecraftCannotCastASacrificeSpellWithoutACreature() {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        Permanent jadzi = addCreatureReady(player1, new Jadzi());
        TendThePests top = new TendThePests();
        harness.setLibrary(player1, List.of(top, new Forest()));
        harness.castInstant(player1, 0, player2.getId());
        gd.playerBattlefields.get(player1.getId()).remove(jadzi);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(top);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(top);
    }

    @Test
    @CardUsed({TeachByExample.class})
    @DisplayName("Magecraft triggers both for casting an instant and for copying it")
    void magecraftTriggersForBothCastingAndCopyingAnInstant() {
        harness.setHand(player1, List.of(new TeachByExample(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveInstant(player1, 0);
        addCreatureReady(player1, new Jadzi());
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setLibrary(player1, List.of(first, second, new GrizzlyBears()));
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).contains(first, second);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isInstanceOf(GrizzlyBears.class);
    }

    @Test
    @DisplayName("Journey to the Oracle with eight lands may decline the discard and stays in the graveyard")
    void journeyMayDeclineDiscardWithEightLands() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        for (int i = 0; i < 8; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
        Jadzi journey = new Jadzi();
        GrizzlyBears retained = new GrizzlyBears();
        harness.setHand(player1, List.of(journey, retained));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castModalSorcery(player1, 0, 1, List.of());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(retained);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(journey);
    }

    @Test
    @DisplayName("Magecraft with an empty library does nothing")
    void magecraftWithAnEmptyLibraryDoesNothing() {
        addCreatureReady(player1, new Jadzi());
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player1, "Jadzi, Oracle of Arcavios");
    }

    @Test
    @CardUsed({RuleOfLaw.class})
    @DisplayName("Under Rule of Law the revealed nonland card can't be cast after the instant, and it stays on top")
    void ruleOfLawStopsTheCastAndTheCardStaysOnTop() {
        addCreatureReady(player1, new Jadzi());
        harness.addToBattlefield(player2, new RuleOfLaw());
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == topCard);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(topCard);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }
}
