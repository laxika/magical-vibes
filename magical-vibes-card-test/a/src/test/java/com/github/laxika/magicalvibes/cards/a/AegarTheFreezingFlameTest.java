package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BasaltRavager;
import com.github.laxika.magicalvibes.cards.c.Combust;
import com.github.laxika.magicalvibes.cards.d.DemonBolt;
import com.github.laxika.magicalvibes.cards.e.EmberHauler;
import com.github.laxika.magicalvibes.cards.e.ExquisiteFirecraft;
import com.github.laxika.magicalvibes.cards.f.FearlessPup;
import com.github.laxika.magicalvibes.cards.f.FrostBite;
import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.n.NikoAris;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AegarTheFreezingFlame.class, ExquisiteFirecraft.class, GrizzlyBears.class,
        HillGiant.class, Shock.class, BasaltRavager.class, DemonBolt.class,
        FearlessPup.class, FrostBite.class, NikoAris.class, Combust.class,
        EmberHauler.class, GideonBlackblade.class, MaskwoodNexus.class})
class AegarTheFreezingFlameTest extends BaseCardTest {

    @Test
    @DisplayName("Draws when your spell deals excess damage to an opponent's creature")
    void drawsWhenSpellDealsExcessDamageToOpponentCreature() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new ExquisiteFirecraft()));
        harness.addMana(player1, ManaColor.RED, 3);
        int librarySizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castAndResolveSorcery(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySizeBefore - 1);
    }

    @Test
    @DisplayName("Does not draw when the damage is less than lethal")
    void doesNotDrawWhenNoExcessDamageIsDealt() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        int librarySizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySizeBefore);
    }

    @Test
    @DisplayName("Draws when your Giant deals excess combat damage to an opponent's creature")
    void drawsWhenGiantDealsExcessCombatDamageToOpponentCreature() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        giant.setSummoningSick(false);
        giant.setAttacking(true);
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        blocker.setSummoningSick(false);
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int librarySizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySizeBefore - 1);
    }

    @Test
    @DisplayName("Draws when an ability of your Giant Wizard deals excess noncombat damage")
    void drawsWhenGiantWizardDealsExcessNoncombatDamage() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FearlessPup());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new BasaltRavager()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castCreature(player1, 0, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fearless Pup");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when only an opponent's spell dealt the damage")
    void doesNotTriggerForOpponentSpellWithoutEarlierQualifyingDamage() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FearlessPup());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player2, List.of(new FrostBite()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, target.getId());

        harness.assertInGraveyard(player2, "Fearless Pup");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Draws when an opponent deals the excess damage after your spell damaged the creature this turn")
    void earlierSpellDamageQualifiesWhenOpponentLaterDealsExcessDamage() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AegarTheFreezingFlame());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new FrostBite()));
        harness.setHand(player2, List.of(new FrostBite()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());
        assertThat(gd.stack).isEmpty();
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger for excess damage to your own creature")
    void doesNotDrawForExcessDamageToOwnCreature() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new FearlessPup());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new FrostBite()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger for exactly lethal damage")
    void exactlyLethalDamageDoesNotTrigger() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BasaltRavager());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new FrostBite()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInGraveyard(player2, "Basalt Ravager");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Still draws if Aegar leaves the battlefield before the ability resolves")
    void stillDrawsIfAegarLeavesBeforeAbilityResolves() {
        Permanent aegar = harness.addToBattlefieldAndReturn(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FearlessPup());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new FrostBite()));
        harness.setHand(player2, List.of(new DemonBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.castAndResolveInstant(player2, 0, aegar.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aegar, the Freezing Flame");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Draws when an any-target spell deals a planeswalker more damage than its loyalty")
    void drawsWhenAnyTargetSpellDealsExcessDamageToPlaneswalker() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new NikoAris());
        target.setCounterCount(CounterType.LOYALTY, 3);
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new ExquisiteFirecraft()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Niko Aris");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Draws when a creature-or-planeswalker spell deals a planeswalker more damage than its loyalty")
    void drawsWhenCreatureOrPlaneswalkerSpellDealsExcessDamageToPlaneswalker() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new NikoAris());
        target.setCounterCount(CounterType.LOYALTY, 3);
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new DemonBolt()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Niko Aris");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger when an ability of your creature that is no Giant or Wizard deals the excess damage")
    void doesNotTriggerForAbilityOfNonGiantNonWizard() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent hauler = harness.addToBattlefieldAndReturn(player1, new EmberHauler());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FearlessPup());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbilityOfPermanent(player1, hauler, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fearless Pup");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Triggers when a creature that was a Giant as it was sacrificed deals the excess damage")
    void triggersForSacrificedSourceThatWasGiant() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        Permanent hauler = harness.addToBattlefieldAndReturn(player1, new EmberHauler());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FearlessPup());
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbilityOfPermanent(player1, hauler, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fearless Pup");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Triggers when a planeswalker creature is dealt more than lethal damage but less than its loyalty")
    void triggersForPlaneswalkerCreatureDealtMoreThanLethalDamage() {
        harness.addToBattlefield(player1, new AegarTheFreezingFlame());
        Permanent gideon = harness.addToBattlefieldAndReturn(player2, new GideonBlackblade());
        gideon.setCounterCount(CounterType.LOYALTY, 6);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new FearlessPup()));
        harness.setHand(player1, List.of(new Combust()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, gideon.getId());

        assertThat(gideon.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }
}
