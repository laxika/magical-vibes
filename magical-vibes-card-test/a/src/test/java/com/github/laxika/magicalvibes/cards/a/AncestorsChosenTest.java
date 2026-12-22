package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.t.Terror;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({AncestorsChosen.class, CrawWurm.class, Plains.class, SuntailHawk.class, Terror.class})
class AncestorsChosenTest extends BaseCardTest {

    @Test
    @DisplayName("ETB gains 1 life for each card in its controller's graveyard")
    void gainsLifeForEachCardInControllerGraveyard() {
        harness.setGraveyard(player1, List.of(
                new AncestorsChosen(), new AncestorsChosen(), new AncestorsChosen()));
        harness.setGraveyard(player2, List.of(new AncestorsChosen(), new AncestorsChosen()));
        harness.setLife(player1, 10);

        castAndResolveAncestorsChosen();

        harness.assertLife(player1, 13);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("ETB gains no life with an empty controller graveyard")
    void gainsNoLifeWithEmptyControllerGraveyard() {
        harness.setGraveyard(player1, List.of());

        castAndResolveAncestorsChosen();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("ETB gains one life for each card in its controller's graveyard")
    void etbGainsLifeForEachCardInControllerGraveyard() {
        harness.setLife(player1, 10);
        harness.setGraveyard(player1, List.of(
                new SuntailHawk(), new CrawWurm(), new SuntailHawk()));
        harness.setGraveyard(player2, List.of(new CrawWurm(), new SuntailHawk()));

        castAndResolveAncestorsChosen();

        harness.assertLife(player1, 13);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("ETB gains no life when its controller's graveyard is empty")
    void etbGainsNoLifeWithEmptyControllerGraveyard() {
        harness.setLife(player1, 10);
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of(new CrawWurm(), new SuntailHawk()));

        castAndResolveAncestorsChosen();

        harness.assertLife(player1, 10);
    }

    @Test
    @DisplayName("ETB counts cards added before its trigger resolves")
    void etbCountsCardsAtResolution() {
        harness.setLife(player1, 10);
        harness.setGraveyard(player1, List.of(new SuntailHawk()));

        harness.castFromHand(player1, new AncestorsChosen(), "{5}{W}{W}");
        harness.passBothPriorities();
        harness.setGraveyard(player1, List.of(new SuntailHawk(), new CrawWurm()));
        harness.passBothPriorities();

        harness.assertLife(player1, 12);
    }

    @Test
    @DisplayName("ETB counts noncreature cards as well as creature cards")
    void etbCountsAllCardTypes() {
        harness.setLife(player1, 10);
        harness.setGraveyard(player1, List.of(new Plains(), new SuntailHawk(), new Plains()));

        castAndResolveAncestorsChosen();

        harness.assertLife(player1, 13);
    }

    @Test
    @DisplayName("ETB does not count cards removed before its trigger resolves")
    void etbCountsCardsRemainingAtResolution() {
        harness.setLife(player1, 10);
        harness.setGraveyard(player1, List.of(new SuntailHawk(), new Plains()));

        harness.castFromHand(player1, new AncestorsChosen(), "{5}{W}{W}");
        harness.passBothPriorities();
        harness.assertLife(player1, 10);
        harness.setGraveyard(player1, List.of());
        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertOnBattlefield(player1, "Ancestor's Chosen");
    }

    @Test
    @DisplayName("ETB still resolves and counts Ancestor's Chosen itself when it is destroyed in response")
    void etbCountsItselfWhenDestroyedInResponse() {
        harness.setLife(player1, 10);
        harness.setGraveyard(player1, List.of(new SuntailHawk()));

        harness.castFromHand(player1, new AncestorsChosen(), "{5}{W}{W}");
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new Terror()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Ancestor's Chosen"));

        harness.assertInGraveyard(player1, "Ancestor's Chosen");
        harness.assertLife(player1, 10);
        resolveAllTriggers();

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("ETB uses the second player's graveyard when that player controls it")
    void etbGainsLifeForSecondPlayerController() {
        harness.forceActivePlayer(player2);
        harness.setLife(player2, 10);
        harness.setGraveyard(player1, List.of(new Plains(), new SuntailHawk(), new CrawWurm()));
        harness.setGraveyard(player2, List.of(new Plains()));

        harness.castFromHand(player2, new AncestorsChosen(), "{5}{W}{W}");
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 11);
    }

    @Test
    @DisplayName("First strike deals combat damage before a non-first-strike creature")
    void firstStrikeDealsCombatDamageBeforeRegularDamage() {
        Permanent attacker = addCreatureReady(player1, new AncestorsChosen());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new CrawWurm());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        harness.assertOnBattlefield(player1, "Ancestor's Chosen");
        harness.assertInGraveyard(player2, "Craw Wurm");
    }

    private void castAndResolveAncestorsChosen() {
        harness.castFromHand(player1, new AncestorsChosen(), "{5}{W}{W}");
        resolveAllTriggers();
    }
}
