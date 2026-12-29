package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.a.AncestralVision;
import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.d.DamnablePact;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AncestralVision.class, AngelOfJubilation.class, PlatinumEmperion.class, Forest.class,
        MarshlandBloodcaster.class, GrizzlyBears.class, DamnablePact.class, SphereOfResistance.class})
class MarshlandBloodcasterTest extends BaseCardTest {

    @Test
    @DisplayName("The next spell can be cast by paying life equal to its mana value")
    void letsTheNextSpellPayLifeEqualToItsManaValue() {
        harness.setLife(player1, 20);
        addCreatureReady(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        castForLife(() -> harness.castCreature(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("The permission is used up by the next spell")
    void permissionIsConsumedByTheNextSpell() {
        harness.setLife(player1, 20);
        addCreatureReady(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        castForLife(() -> harness.castCreature(player1, 0));
        harness.passBothPriorities();

        assertThatThrownBy(() -> castForLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A next spell cast for its mana cost uses up the permission too")
    void payingManaConsumesThePermissionEvenWhenLifeWasAvailable() {
        resolveBloodcasterAbility();
        harness.setHand(player1, List.of(new MarshlandBloodcaster(), new MarshlandBloodcaster()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThatThrownBy(() -> castForLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Life its caster doesn't have can't be paid, and the failed cast keeps the permission")
    void cannotPayMoreLifeThanThePlayerHasAndFailedCastDoesNotConsumePermission() {
        resolveBloodcasterAbility();
        harness.setLife(player1, 4);
        harness.setHand(player1, List.of(new MarshlandBloodcaster()));

        assertThatThrownBy(() -> castForLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getLife(player1.getId())).isEqualTo(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        harness.setLife(player1, 6);
        castForLife(() -> harness.castCreature(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The permission ends with the turn")
    void permissionExpiresAtTheEndOfTheTurn() {
        resolveBloodcasterAbility();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new MarshlandBloodcaster()));

        assertThatThrownBy(() -> castForLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Paying life casts a spell with X equal to zero")
    void lifePaymentAllowsAnXSpellWithXZero() {
        resolveBloodcasterAbility();
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new DamnablePact()));

        castForLife(() -> harness.castSorcery(player1, 0, 0, player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Paying life can't cast a spell with X above zero")
    void lifePaymentCannotCastAnXSpellWithNonzeroX() {
        resolveBloodcasterAbility();
        harness.setHand(player1, List.of(new DamnablePact()));

        assertThatThrownBy(() -> castForLife(() -> harness.castSorcery(player1, 0, 3, player2.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A spell cast for life still pays its cost increases in mana")
    void lifePaymentStillSpendsManaForCostIncreases() {
        resolveBloodcasterAbility();
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new MarshlandBloodcaster()));

        castForLife(() -> harness.castCreature(player1, 0));

        assertThat(gd.getLife(player1.getId())).isEqualTo(15);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("Its tap ability can't be activated while it is summoning sick")
    void activationCannotBeUsedWhileSummoningSick() {
        harness.addToBattlefield(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Its ability taps it, so it can't be activated again until it untaps")
    void activationTapsBloodcasterAndCannotBeRepeatedWithoutUntapping() {
        resolveBloodcasterAbility();
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTapped()).isTrue();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Several resolved activations all apply to the same next spell")
    void multipleResolvedActivationsAllApplyToTheSameNextSpell() {
        resolveBloodcasterAbility();
        addCreatureReady(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new MarshlandBloodcaster(), new MarshlandBloodcaster()));

        castForLife(() -> harness.castCreature(player1, 0));
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(15);
        assertThatThrownBy(() -> castForLife(() -> harness.castCreature(player1, 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    private void resolveBloodcasterAbility() {
        harness.setLife(player1, 20);
        addCreatureReady(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
    }

    private void castForLife(Runnable cast) {
        harness.castNaming("next-spell-life", cast);
    }

    @Test
    @DisplayName("A spell with mana value 0 is offered and cast for 0 life while players can't pay life")
    void zeroLifeIsPaidWhilePlayersCantPayLife() {
        addCreatureReady(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.addToBattlefield(player1, new AngelOfJubilation());
        harness.setHand(player1, List.of(new AncestralVision()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId())).contains(0);
        castForLife(() -> harness.castSorcery(player1, 0, player1.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("A spell with mana value 0 is offered and cast for 0 life while its caster can't lose life")
    void zeroLifeIsPaidWhileItsCasterCantLoseLife() {
        addCreatureReady(player1, new MarshlandBloodcaster());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.addToBattlefield(player1, new PlatinumEmperion());
        harness.setHand(player1, List.of(new AncestralVision()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId())).contains(0);
        castForLife(() -> harness.castSorcery(player1, 0, player1.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }
}
