package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.w.WordOfSeizing;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GideonTheOathless.class, GrizzlyBears.class, ChandraNalaar.class, Shock.class,
        WordOfSeizing.class})
class GideonTheOathlessTest extends BaseCardTest {

    @Test
    @DisplayName("A creature entering under an opponent's control deals 1 damage to that opponent")
    void opponentCreatureEntersDealsDamage() {
        harness.addToBattlefield(player1, new GideonTheOathless());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A creature entering under your control deals no damage")
    void ownCreatureEntersDoesNotTrigger() {
        harness.addToBattlefield(player1, new GideonTheOathless());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An opponent activating a loyalty ability is dealt 1 damage")
    void opponentLoyaltyAbilityDealsDamage() {
        harness.addToBattlefield(player1, new GideonTheOathless());
        Permanent chandra = addReadyPlaneswalker(player2, new ChandraNalaar(), 4);

        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(chandra),
                null, player1.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Your own loyalty abilities deal no damage")
    void ownLoyaltyAbilityDoesNotTrigger() {
        harness.addToBattlefield(player1, new GideonTheOathless());
        Permanent chandra = addReadyPlaneswalker(player1, new ChandraNalaar(), 4);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(chandra),
                null, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Ward counters an opponent's spell unless they discard a card")
    void wardCountersWhenOpponentDeclines() {
        Permanent gideon = harness.addToBattlefieldAndReturn(player1, new GideonTheOathless());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock(), new GrizzlyBears()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, gideon.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Shock");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gideon.getMarkedDamage()).isZero();
    }

    private Permanent addReadyPlaneswalker(Player player, Card card, int loyalty) {
        Permanent planeswalker = new Permanent(card);
        planeswalker.setCounterCount(CounterType.LOYALTY, loyalty);
        planeswalker.setSummoningSick(false);
        gd.playerBattlefields.get(player.getId()).add(planeswalker);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return planeswalker;
    }

    @Test
    @DisplayName("The opponent who activated the loyalty ability is dealt the damage after losing the planeswalker")
    void loyaltyDamageGoesToTheActivatingPlayer() {
        harness.addToBattlefield(player1, new GideonTheOathless());
        Permanent chandra = addReadyPlaneswalker(player2, new ChandraNalaar(), 4);
        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(chandra),
                null, player1.getId());

        harness.setHand(player1, List.of(new WordOfSeizing()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castAndResolveInstant(player1, 0, chandra.getId());
        harness.assertOnBattlefield(player1, "Chandra Nalaar");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("The opponent whose creature entered is dealt the damage after losing the creature")
    void enterDamageGoesToThePlayerItEnteredUnder() {
        harness.addToBattlefield(player1, new GideonTheOathless());
        Permanent bears = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new WordOfSeizing()));
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }
}
