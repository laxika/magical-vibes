package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.AlphaMyr;
import com.github.laxika.magicalvibes.cards.b.BeaconOfUnrest;
import com.github.laxika.magicalvibes.cards.f.FangrenHunter;
import com.github.laxika.magicalvibes.cards.g.GreatFurnace;
import com.github.laxika.magicalvibes.cards.n.NimLasher;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ReiverDemon.class, FangrenHunter.class, AlphaMyr.class, NimLasher.class, GreatFurnace.class, BeaconOfUnrest.class, Regress.class})
class ReiverDemonTest extends BaseCardTest {

    @Test
    @DisplayName("When cast from hand, destroys nonartifact, nonblack creatures and they cannot be regenerated")
    void castFromHandDestroysNonartifactNonblackCreatures() {
        Permanent hunter = harness.addToBattlefieldAndReturn(player1, new FangrenHunter());
        WaitingEffects.addRegenerationShields(gd, hunter.getId(), 1);
        harness.addToBattlefield(player1, new GreatFurnace());
        harness.addToBattlefield(player1, new AlphaMyr());
        harness.addToBattlefield(player2, new NimLasher());
        harness.addToBattlefield(player2, new FangrenHunter());

        harness.castFromHand(player1, new ReiverDemon(), "{4}{B}{B}{B}{B}");
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Fangren Hunter");
        harness.assertOnBattlefield(player1, "Great Furnace");
        harness.assertOnBattlefield(player1, "Alpha Myr");
        harness.assertOnBattlefield(player2, "Nim Lasher");
        harness.assertInGraveyard(player2, "Fangren Hunter");
        harness.assertOnBattlefield(player1, "Reiver Demon");
    }

    @Test
    @DisplayName("When it enters without being cast from hand, its ability does not destroy creatures")
    void enteringWithoutBeingCastFromHandDoesNotDestroyCreatures() {
        harness.addToBattlefield(player2, new FangrenHunter());

        harness.enterBattlefieldAndReturn(player1, new ReiverDemon());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Reiver Demon");
        harness.assertOnBattlefield(player2, "Fangren Hunter");
    }

    @Test
    @DisplayName("Reanimating Reiver Demon does not destroy creatures")
    void reanimatingDoesNotDestroyCreatures() {
        harness.addToBattlefield(player2, new FangrenHunter());
        ReiverDemon target = new ReiverDemon();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new BeaconOfUnrest()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castAndResolveSorcery(player1, 0, 0, target.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Reiver Demon");
        harness.assertOnBattlefield(player2, "Fangren Hunter");
    }

    @Test
    @DisplayName("The destruction trigger resolves even after Reiver Demon leaves the battlefield")
    void triggerResolvesAfterSourceLeavesBattlefield() {
        harness.addToBattlefield(player2, new FangrenHunter());
        harness.castFromHand(player1, new ReiverDemon(), "{4}{B}{B}{B}{B}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Regress()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Reiver Demon"));
        harness.assertInHand(player1, "Reiver Demon");
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Fangren Hunter");
        harness.assertNotOnBattlefield(player1, "Reiver Demon");
    }

    @Test
    @DisplayName("The destruction trigger checks creatures present when it resolves")
    void destroysCreaturesEnteringAfterTriggerIsCreated() {
        harness.castFromHand(player1, new ReiverDemon(), "{4}{B}{B}{B}{B}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.enterBattlefieldAndReturn(player2, new FangrenHunter());

        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Fangren Hunter");
        harness.assertOnBattlefield(player1, "Reiver Demon");
    }
}
