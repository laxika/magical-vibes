package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.r.Reanimate;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AbbyMercilessSoldier.class, AngelicChorus.class, Cancel.class, Clone.class, Humility.class,
        Reanimate.class})
class AbbyMercilessSoldierTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Abby creates one Cordyceps Infected token per mana spent")
    void createsTokensEqualToManaSpent() {
        harness.setHand(player1, List.of(new AbbyMercilessSoldier()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Cordyceps Infected")).hasSize(3);
        Permanent token = findPermanent(player1, "Cordyceps Infected");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(token.getCard().getColors()).containsExactly(CardColor.BLACK);
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.FUNGUS, CardSubtype.ZOMBIE);
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
    }

    @Test
    @DisplayName("Abby enters under an opponent's control")
    void entersUnderOpponentsControl() {
        harness.castFromHand(player1, new AbbyMercilessSoldier(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Abby, Merciless Soldier");
        harness.assertOnBattlefield(player2, "Abby, Merciless Soldier");
    }

    @Test
    @DisplayName("Abby enters under an opponent's control without a control-transfer trigger")
    void opponentControlsAbbyAsSoonAsSpellResolves() {
        harness.castFromHand(player1, new AbbyMercilessSoldier(), "{1}{R}{G}");

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Abby, Merciless Soldier");
        harness.assertOnBattlefield(player2, "Abby, Merciless Soldier");
        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Cordyceps Infected")).hasSize(3);
        assertThat(findPermanents(player2, "Cordyceps Infected")).isEmpty();
    }

    @Test
    @DisplayName("Countering Abby doesn't stop her cast trigger from creating tokens for the mana spent")
    void createsTokensWhenSpellIsCountered() {
        AbbyMercilessSoldier abby = new AbbyMercilessSoldier();
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.castFromHand(player1, abby, "{1}{R}{G}");

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, abby.getId());
        harness.assertInGraveyard(player1, "Abby, Merciless Soldier");
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Cordyceps Infected")).hasSize(3);
        harness.assertNotOnBattlefield(player2, "Abby, Merciless Soldier");
    }

    @Test
    @DisplayName("Abby put onto the battlefield without being cast creates no tokens and enters under an opponent's control")
    void reanimatedAbbyEntersUnderOpponentsControlWithoutTokens() {
        reanimateAbby();

        harness.assertNotOnBattlefield(player1, "Abby, Merciless Soldier");
        harness.assertOnBattlefield(player2, "Abby, Merciless Soldier");
        harness.assertLife(player1, 17);
        assertThat(findPermanents(player1, "Cordyceps Infected")).isEmpty();
        assertThat(findPermanents(player2, "Cordyceps Infected")).isEmpty();
    }

    @Test
    @DisplayName("A cast Abby triggers the opponent's ability for a creature they control entering")
    void castAbbyTriggersOpponentsEnterAbility() {
        harness.addToBattlefield(player2, new AngelicChorus());
        harness.castFromHand(player1, new AbbyMercilessSoldier(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 24);
    }

    @Test
    @DisplayName("A reanimated Abby triggers the opponent's ability for a creature they control entering")
    void reanimatedAbbyTriggersOpponentsEnterAbility() {
        harness.addToBattlefield(player2, new AngelicChorus());

        reanimateAbby();
        harness.assertOnBattlefield(player2, "Abby, Merciless Soldier");
        harness.passBothPriorities();

        harness.assertLife(player2, 24);
    }

    @Test
    @DisplayName("A Clone copying Abby enters under an opponent's control")
    void cloneOfAbbyEntersUnderOpponentsControl() {
        cloneAbby();

        assertThat(findPermanents(player1, "Abby, Merciless Soldier")).hasSize(1);
        assertThat(findPermanents(player2, "Abby, Merciless Soldier")).hasSize(1);
        assertThat(findPermanent(player2, "Abby, Merciless Soldier").getOriginalCard()).isInstanceOf(Clone.class);
        assertThat(findPermanents(player1, "Cordyceps Infected")).isEmpty();
    }

    @Test
    @DisplayName("A Clone copying Abby triggers the opponent's ability for a creature they control entering")
    void cloneOfAbbyTriggersOpponentsEnterAbility() {
        harness.addToBattlefield(player2, new AngelicChorus());

        cloneAbby();
        assertThat(findPermanents(player2, "Abby, Merciless Soldier")).hasSize(1);
        harness.passBothPriorities();

        harness.assertLife(player2, 24);
    }

    @Test
    @DisplayName("Abby enters under her caster's control when creatures lose all abilities")
    void entersUnderCastersControlWithoutAbilities() {
        harness.addToBattlefield(player1, new Humility());
        harness.castFromHand(player1, new AbbyMercilessSoldier(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Cordyceps Infected")).hasSize(3);
        harness.assertOnBattlefield(player1, "Abby, Merciless Soldier");
        harness.assertNotOnBattlefield(player2, "Abby, Merciless Soldier");
    }

    private void reanimateAbby() {
        AbbyMercilessSoldier abby = new AbbyMercilessSoldier();
        harness.setGraveyard(player1, List.of(abby));
        harness.setHand(player1, List.of(new Reanimate()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castAndResolveSorcery(player1, 0, abby.getId());
    }

    /** Player 1 keeps the copied Abby, so the legend rule doesn't apply to the copy player 2 gets. */
    private void cloneAbby() {
        Permanent abby = harness.addToBattlefieldAndReturn(player1, new AbbyMercilessSoldier());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, abby.getId());
    }
}
