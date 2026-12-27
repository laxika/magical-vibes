package com.github.laxika.magicalvibes.cards.s;

import java.util.UUID;
import com.github.laxika.magicalvibes.cards.r.Regrowth;
import com.github.laxika.magicalvibes.cards.f.FabledHero;
import com.github.laxika.magicalvibes.cards.a.AkkiRaider;
import com.github.laxika.magicalvibes.cards.c.ChandraPyromaster;
import com.github.laxika.magicalvibes.cards.f.FirstVolley;
import com.github.laxika.magicalvibes.cards.f.FrostOgre;
import com.github.laxika.magicalvibes.cards.g.GnarledMass;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ShiningShoal.class, AkkiRaider.class, FirstVolley.class, FrostOgre.class, GnarledMass.class,
        ChandraPyromaster.class, Shock.class})
class ShiningShoalTest extends BaseCardTest {

    @Test
    @DisplayName("The chosen source's combat damage is dealt to the target instead")
    void redirectsCombatDamageToTargetPlayer() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player2, new FrostOgre());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castInstant(player1, 0, 3, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        // 3 of the 5 damage is redirected to player2; player1 takes the remaining 2.
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Redirected damage can be dealt to a creature target")
    void redirectsCombatDamageToTargetCreature() {
        harness.setLife(player1, 20);
        Permanent attacker = addCreatureReady(player2, new AkkiRaider());
        Permanent victim = addCreatureReady(player2, new GnarledMass());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castInstant(player1, 0, 2, victim.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(victim.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Exiling a white card with mana value X pays the alternative cost")
    void alternativeCostExilesWhiteCardWithManaValueX() {
        Permanent source = addCreatureReady(player2, new GnarledMass());
        harness.setHand(player1, List.of(new ShiningShoal(), new ShiningShoal()));

        // Shining Shoal's own mana value is 2, so exiling it pays for X = 2 with no mana spent.
        harness.castInstantWithAlternateExileFromHand(player1, 0, 2, player2.getId(), 1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, source.getId());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);
        assertThat(gd.shields(RedirectDamageEffect.class).getFirst().left()).isEqualTo(2);
    }

    @Test
    @DisplayName("The exiled card's mana value must equal the chosen X")
    void alternativeCostRejectsMismatchedManaValue() {
        addCreatureReady(player2, new GnarledMass());
        harness.setHand(player1, List.of(new ShiningShoal(), new ShiningShoal()));

        assertThatThrownBy(() ->
                harness.castInstantWithAlternateExileFromHand(player1, 0, 3, player2.getId(), 1))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The alternative cost rejects a nonwhite card with the right mana value")
    void alternativeCostRejectsNonWhiteCardWithMatchingManaValue() {
        addCreatureReady(player2, new GnarledMass());
        harness.setHand(player1, List.of(new ShiningShoal(), new AkkiRaider()));

        assertThatThrownBy(() ->
                harness.castInstantWithAlternateExileFromHand(player1, 0, 2, player2.getId(), 1))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A zero-X cast resolves without creating a damage redirect shield")
    void zeroXCreatesNoShield() {
        Permanent source = addCreatureReady(player2, new GnarledMass());
        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castInstant(player1, 0, 0, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, source.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.shields(RedirectDamageEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("Damage to a creature you control is redirected")
    void redirectsDamageToControlledCreature() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player2, new GnarledMass());
        Permanent blocker = addCreatureReady(player1, new GnarledMass());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castInstant(player1, 0, 3, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        attacker.setAttacking(true);
        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(blocker);
        assertThat(blocker.getMarkedDamage()).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("A damage spell on the stack is a legal source choice")
    void allowsDamageSpellOnStackAsSourceChoice() {
        Permanent victim = addCreatureReady(player1, new GnarledMass());
        FirstVolley volley = new FirstVolley();
        harness.setHand(player2, List.of(volley));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, victim.getId());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castInstant(player1, 0, 1, player1.getId());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(volley.getId());
    }

    @Test
    @DisplayName("The redirect shield expires at end of turn")
    void shieldExpiresAtEndOfTurn() {
        Permanent source = addCreatureReady(player2, new GnarledMass());
        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, source.getId());
        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.shields(RedirectDamageEffect.class)).isEmpty();
    }

    @Test
    @DisplayName("Choosing a spell source completes resolution and redirects its damage")
    void redirectsDamageFromChosenSpell() {
        Permanent victim = addCreatureReady(player1, new GnarledMass());
        FirstVolley volley = new FirstVolley();
        harness.setHand(player2, List.of(volley));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castInstant(player2, 0, victim.getId());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, volley.getId());
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Damage is not redirected when the destination has left the battlefield")
    void doesNotRedirectToDepartedDestination() {
        Permanent attacker = addCreatureReady(player2, new FrostOgre());
        Permanent destination = addCreatureReady(player2, new AkkiRaider());
        harness.setHand(player1, List.of(new ShiningShoal(), new FirstVolley()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castInstant(player1, 0, 3, destination.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, destination.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Akki Raider");

        attacker.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("The alternative cost creates a working damage redirection effect")
    void alternativeCostRedirectsCombatDamage() {
        Permanent attacker = addCreatureReady(player2, new FrostOgre());
        harness.setHand(player1, List.of(new ShiningShoal(), new ShiningShoal()));
        harness.castInstantWithAlternateExileFromHand(player1, 0, 2, player2.getId(), 1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 18);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Damage from a source other than the chosen one is unaffected")
    void doesNotAffectOtherSources() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent chosen = addCreatureReady(player2, new GnarledMass());
        Permanent other = addCreatureReady(player2, new GnarledMass());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chosen.getId());

        other.setAttacking(true);
        resolveCombat(player2);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(17);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);
    }

    @Test
    @DisplayName("Damage the chosen source would deal to a planeswalker you control is not redirected")
    void doesNotRedirectDamageToControlledPlaneswalker() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player1, new ChandraPyromaster());
        chandra.setCounterCount(CounterType.LOYALTY, 5);
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, chandra.getId());

        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castInstant(player1, 0, 2, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, shock.getId());
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        harness.assertLife(player2, 20);
        assertThat(gd.shields(RedirectDamageEffect.class)).hasSize(1);
    }

    @Test
    @CardUsed(FabledHero.class)
    @DisplayName("What the first-strike damage leaves of it is redirected from the regular damage")
    void coversBothDamageStepsOfADoubleStriker() {
        Permanent attacker = addCreatureReady(player2, new FabledHero());
        castNaming(3, attacker.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 17);
    }

    @Test
    @CardUsed(Regrowth.class)
    @DisplayName("The chosen spell cast again is another source")
    void doesNotCoverTheChosenSpellCastAgain() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castInstant(player2, 0, player1.getId());
        castNaming(3, shock.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);

        harness.setHand(player2, List.of(new Regrowth()));
        harness.castAndResolveSorcery(player2, 0, shock.getId());
        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    private void castNaming(int x, UUID sourceId) {
        harness.setHand(player1, List.of(new ShiningShoal()));
        harness.addMana(player1, ManaColor.WHITE, x + 2);
        harness.castInstant(player1, 0, x, player2.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, sourceId);
    }
}
