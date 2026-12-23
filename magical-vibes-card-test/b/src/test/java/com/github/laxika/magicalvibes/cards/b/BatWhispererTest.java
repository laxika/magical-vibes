package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.p.PlayWithFire;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BatWhisperer.class, BloodPact.class, PlayWithFire.class})
class BatWhispererTest extends BaseCardTest {

    @Test
    @DisplayName("Does not create a Bat when no opponent lost life this turn")
    void noBatWithoutOpponentLifeLoss() {
        castBatWhisperer();

        assertThat(countPermanents(player1, "Bat")).isZero();
    }

    @Test
    @DisplayName("Creates a 1/1 black Bat creature token with flying after an opponent lost life")
    void createsBatAfterOpponentLifeLoss() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);

        castBatWhisperer();

        Permanent bat = findPermanent(player1, "Bat");
        assertThat(gqs.getEffectivePower(gd, bat)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, bat)).isEqualTo(1);
        assertThat(bat.getCard().getKeywords()).contains(Keyword.FLYING);
    }

    @Test
    @DisplayName("Does not create a Bat when only you lost life this turn")
    void noBatFromControllerLifeLoss() {
        LifeHistoryFixtures.lostLife(gd, player1.getId(), 1);

        castBatWhisperer();

        assertThat(countPermanents(player1, "Bat")).isZero();
    }

    @Test
    @DisplayName("Creates exactly one Bat after Blood Pact makes an opponent lose life")
    void createsOneBatAfterResolvedLifeLoss() {
        harness.setLibrary(player2, List.of(new BatWhisperer(), new BatWhisperer()));
        harness.setHand(player1, List.of(new BloodPact()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        castBatWhisperer();

        assertThat(countPermanents(player1, "Bat")).isEqualTo(1);
        assertThat(countPermanents(player2, "Bat")).isZero();
    }

    @Test
    @DisplayName("Life loss after entry cannot retroactively trigger the ability")
    void lifeLossAfterEntryDoesNotCreateBat() {
        harness.setHand(player1, List.of(new BatWhisperer()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);

        assertThat(countPermanents(player1, "Bat")).isZero();
    }

    @Test
    @DisplayName("Life gain does not undo earlier life loss for the entry condition")
    void createsBatEvenIfOpponentHasMoreLifeThanAtTurnStart() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 5);
        harness.setLife(player2, 25);

        castBatWhisperer();

        assertThat(countPermanents(player1, "Bat")).isEqualTo(1);
    }

    @Test
    @DisplayName("Damage dealt to an opponent while Bat Whisperer is on the stack satisfies the entry condition")
    void createsBatAfterDamageInResponseToCreatureSpell() {
        harness.setLibrary(player1, List.of(new BatWhisperer(), new BatWhisperer()));
        harness.setHand(player1, List.of(new BatWhisperer()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);

        harness.setHand(player1, List.of(new PlayWithFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Bat")).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates a Bat even if Bat Whisperer dies before its ability resolves")
    void createsBatAfterSourceDies() {
        LifeHistoryFixtures.lostLife(gd, player2.getId(), 1);
        harness.setHand(player1, List.of(new BatWhisperer()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new PlayWithFire()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Bat Whisperer").getId());
        assertThat(countPermanents(player1, "Bat Whisperer")).isZero();
        assertThat(countPermanents(player1, "Bat")).isZero();

        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Bat")).isEqualTo(1);
    }

    private void castBatWhisperer() {
        harness.setHand(player1, List.of(new BatWhisperer()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
