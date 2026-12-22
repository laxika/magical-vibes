package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.w.WalkingCorpse;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApostleOfPurifyingLight.class, Cancel.class, GrizzlyBears.class, Murder.class, Shock.class,
        WalkingCorpse.class})
class ApostleOfPurifyingLightTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles only the targeted card from an opponent's graveyard")
    void exilesTargetCardFromOpponentsGraveyard() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        Card target = new GrizzlyBears();
        Card remaining = new Cancel();
        harness.setGraveyard(player2, List.of(target, remaining));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int apostleIndex = gd.playerBattlefields.get(player1.getId()).indexOf(apostle);
        harness.activateAbility(player1, apostleIndex, 0, null, target.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(remaining);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Exiles a targeted card from its controller's own graveyard")
    void exilesTargetCardFromOwnGraveyard() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        Card target = new Cancel();
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int apostleIndex = gd.playerBattlefields.get(player1.getId()).indexOf(apostle);
        harness.activateAbility(player1, apostleIndex, 0, null, target.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Cancel");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(target);
    }

    @Test
    @DisplayName("Can't target a card that isn't in a graveyard")
    void rejectsTargetNotInGraveyard() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        Card target = new Cancel();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int apostleIndex = gd.playerBattlefields.get(player1.getId()).indexOf(apostle);
        assertThatThrownBy(() -> harness.activateAbility(
                player1, apostleIndex, 0, null, target.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Exiles nothing if the target left the graveyard before resolution")
    void fizzlesIfTargetLeavesGraveyardBeforeResolution() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int apostleIndex = gd.playerBattlefields.get(player1.getId()).indexOf(apostle);
        harness.activateAbility(player1, apostleIndex, 0, null, target.getId(), Zone.GRAVEYARD);
        gd.playerGraveyards.get(player2.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("The ability still resolves after its source died in response")
    void abilityResolvesAfterSourceDies() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, target.getId(), Zone.GRAVEYARD);
        harness.castAndResolveInstant(player1, 0, apostle.getId());
        harness.assertInGraveyard(player1, "Apostle of Purifying Light");
        resolveAllTriggers();

        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Can't be targeted by an opponent's black spell")
    void opponentsBlackSpellCannotTargetApostle() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, apostle.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
        harness.assertOnBattlefield(player1, "Apostle of Purifying Light");
    }

    @Test
    @DisplayName("Can't be targeted by its controller's black spell")
    void controllersBlackSpellCannotTargetApostle() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, apostle.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("Can be targeted and dealt damage by a nonblack spell")
    void nonBlackSpellCanDamageApostle() {
        Permanent apostle = addCreatureReady(player2, new ApostleOfPurifyingLight());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, apostle.getId());

        harness.assertNotOnBattlefield(player2, "Apostle of Purifying Light");
        harness.assertInGraveyard(player2, "Apostle of Purifying Light");
    }

    @Test
    @DisplayName("Can't be blocked by a black creature")
    void blackCreatureCannotBlockApostle() {
        addCreatureReady(player1, new ApostleOfPurifyingLight());
        addCreatureReady(player2, new WalkingCorpse());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("Can be blocked by a nonblack creature")
    void nonBlackCreatureCanBlockApostle() {
        addCreatureReady(player1, new ApostleOfPurifyingLight());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Blocks a black creature, dealing damage to it and taking none")
    void takesNoCombatDamageFromBlackCreature() {
        addCreatureReady(player1, new WalkingCorpse());
        addCreatureReady(player2, new ApostleOfPurifyingLight());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Walking Corpse");
        harness.assertOnBattlefield(player2, "Apostle of Purifying Light");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The ability can be activated repeatedly while tapped and summoning sick")
    void tappedSummoningSickApostleCanActivateRepeatedly() {
        Permanent apostle = harness.addToBattlefieldAndReturn(player1, new ApostleOfPurifyingLight());
        apostle.setSummoningSick(true);
        apostle.tap();
        Card first = new Murder();
        Card second = new Shock();
        harness.setGraveyard(player2, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        int apostleIndex = gd.playerBattlefields.get(player1.getId()).indexOf(apostle);

        harness.activateAbility(player1, apostleIndex, 0, null, first.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.activateAbility(player1, apostleIndex, 0, null, second.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(first, second);
        assertThat(apostle.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability can't be activated with only one mana")
    void cannotActivateWithOnlyOneMana() {
        Permanent apostle = addCreatureReady(player1, new ApostleOfPurifyingLight());
        Card target = new Murder();
        harness.setGraveyard(player2, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int apostleIndex = gd.playerBattlefields.get(player1.getId()).indexOf(apostle);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, apostleIndex, 0, null, target.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(target);
        assertThat(gd.stack).isEmpty();
    }
}
