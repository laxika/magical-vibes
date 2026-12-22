package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.cards.e.EarthSurge;
import com.github.laxika.magicalvibes.cards.g.GiantSolifuge;
import com.github.laxika.magicalvibes.cards.g.GruulSignet;
import com.github.laxika.magicalvibes.cards.g.GruulTurf;
import com.github.laxika.magicalvibes.cards.r.RestlessBones;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelOfDespair.class, DarksteelCitadel.class, EarthSurge.class, GiantSolifuge.class, GruulSignet.class,
        GruulTurf.class, RestlessBones.class})
class AngelOfDespairTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys target artifact when it enters")
    void entersAndDestroysTargetArtifact() {
        harness.addToBattlefield(player2, new GruulSignet());
        castAngel(harness.getPermanentId(player2, "Gruul Signet"));

        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Angel of Despair");
        harness.assertNotOnBattlefield(player2, "Gruul Signet");
        harness.assertInGraveyard(player2, "Gruul Signet");
    }

    @Test
    @DisplayName("Destroys target land when it enters")
    void entersAndDestroysTargetLand() {
        harness.addToBattlefield(player2, new GruulTurf());
        castAngel(harness.getPermanentId(player2, "Gruul Turf"));

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Gruul Turf");
        harness.assertInGraveyard(player2, "Gruul Turf");
    }

    @Test
    @DisplayName("Can destroy an enchantment its controller controls")
    void canDestroyOwnTargetPermanent() {
        harness.addToBattlefield(player1, new EarthSurge());
        castAngel(harness.getPermanentId(player1, "Earth Surge"));

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Earth Surge");
        harness.assertInGraveyard(player1, "Earth Surge");
    }

    @Test
    @DisplayName("The trigger does nothing if its target is gone before it resolves")
    void etbFizzlesIfTargetIsRemovedBeforeResolution() {
        harness.addToBattlefield(player2, new GruulSignet());
        castAngel(harness.getPermanentId(player2, "Gruul Signet"));

        gd.playerBattlefields.get(player2.getId()).clear();
        harness.passBothPriorities();

        assertThat(gameLogContains("fizzles")).isTrue();
        harness.assertOnBattlefield(player1, "Angel of Despair");
    }

    @Test
    @DisplayName("Must target and destroy itself when it is the only permanent")
    void mustTargetItselfWhenEnteringAnEmptyBattlefield() {
        harness.castFromHand(player1, new AngelOfDespair(), "{3}{W}{W}{B}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Angel of Despair"));
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Angel of Despair");
        harness.assertInGraveyard(player1, "Angel of Despair");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Destroys target creature when it enters")
    void entersAndDestroysTargetCreature() {
        harness.addToBattlefield(player2, new AngelOfDespair());
        castAngel(harness.getPermanentId(player2, "Angel of Despair"));

        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Angel of Despair");
        harness.assertNotOnBattlefield(player2, "Angel of Despair");
        harness.assertInGraveyard(player2, "Angel of Despair");
    }

    @Test
    @DisplayName("Can target itself even when another permanent is available")
    void canTargetItselfEvenWhenAnotherPermanentIsAvailable() {
        harness.addToBattlefield(player2, new GruulSignet());
        harness.castFromHand(player1, new AngelOfDespair(), "{3}{W}{W}{B}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Angel of Despair"));

        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Angel of Despair");
        harness.assertNotOnBattlefield(player1, "Angel of Despair");
        harness.assertOnBattlefield(player2, "Gruul Signet");
    }

    @Test
    @DisplayName("Triggers when it enters without being cast")
    void triggersWhenEnteringWithoutBeingCast() {
        harness.addToBattlefield(player2, new GruulSignet());
        harness.enterBattlefieldAndReturn(player1, new AngelOfDespair());
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Gruul Signet"));

        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Angel of Despair");
        harness.assertNotOnBattlefield(player2, "Gruul Signet");
        harness.assertInGraveyard(player2, "Gruul Signet");
    }

    @Test
    @DisplayName("The trigger still destroys its target after Angel of Despair leaves the battlefield")
    void destructionTriggerResolvesAfterAngelLeavesBattlefield() {
        harness.addToBattlefield(player2, new GruulSignet());
        castAngel(harness.getPermanentId(player2, "Gruul Signet"));
        gd.playerBattlefields.get(player1.getId()).clear();

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Gruul Signet");
        harness.assertInGraveyard(player2, "Gruul Signet");
    }

    @Test
    @DisplayName("Cannot target a permanent with shroud")
    void cannotTargetPermanentWithShroud() {
        Permanent solifuge = harness.addToBattlefieldAndReturn(player2, new GiantSolifuge());
        Permanent signet = harness.addToBattlefieldAndReturn(player2, new GruulSignet());
        harness.castFromHand(player1, new AngelOfDespair(), "{3}{W}{W}{B}{B}");
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, solifuge.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, signet.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Giant Solifuge");
        harness.assertInGraveyard(player2, "Gruul Signet");
    }

    @Test
    @DisplayName("Can target an indestructible permanent but does not destroy it")
    void doesNotDestroyIndestructiblePermanent() {
        Permanent citadel = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        castAngel(citadel.getId());

        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Darksteel Citadel");
        harness.assertNotInGraveyard(player2, "Darksteel Citadel");
    }

    @Test
    @DisplayName("A regeneration shield saves the target from being destroyed")
    void targetCanRegenerate() {
        Permanent bones = addCreatureReady(player2, new RestlessBones());
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.activateAbility(player2, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(gd.regenerationShieldCount(bones.getId())).isEqualTo(1);

        castAngel(bones.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Restless Bones");
        assertThat(bones.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(bones.getId())).isZero();
    }

    private void castAngel(UUID targetId) {
        harness.castFromHand(player1, new AngelOfDespair(), "{3}{W}{W}{B}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
    }
}
