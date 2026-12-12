package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.c.Chaoslace;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.l.LavaSpike;
import com.github.laxika.magicalvibes.cards.m.Misfortune;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.p.PsionicBlast;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

@CardUsed({HarshJudgment.class, Shock.class, LavaSpike.class, HornetSting.class, ProdigalSorcerer.class,
        Chaoslace.class, PsionicBlast.class, Disenchant.class, Misfortune.class})
class HarshJudgmentTest extends BaseCardTest {

    @Test
    @DisplayName("Redirects damage from an instant of the chosen color to its controller")
    void redirectsChosenColorInstantDamage() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Keeps redirecting each matching spell, not only the first")
    void redirectsEveryMatchingSpell() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player2, List.of(new Shock(), new Shock()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Does not redirect matching spell damage dealt to another player")
    void doesNotRedirectDamageToAnotherPlayer() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Redirects damage from a sorcery of the chosen color to its controller")
    void redirectsChosenColorSorceryDamage() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player2, List.of(new LavaSpike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);

        harness.castAndResolveSorcery(player2, 0, player1.getId());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Does not redirect a spell of another color")
    void doesNotRedirectOtherColorSpellDamage() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player2, List.of(new HornetSting()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Redirects damage from a spell that becomes the chosen color on the stack")
    void redirectsDamageFromSpellWithChangedColor() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player2, List.of(new PsionicBlast()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castInstant(player2, 0, player1.getId());
        UUID psionicBlastId = gd.stack.getFirst().getCard().getId();

        harness.setHand(player1, List.of(new Chaoslace()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, psionicBlastId);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Does not redirect damage from an activated ability")
    void doesNotRedirectActivatedAbilityDamage() {
        castHarshJudgment(player1, CardColor.BLUE);
        Permanent pinger = addCreatureReady(player2, new ProdigalSorcerer());
        harness.forceActivePlayer(player2);

        int pingerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(pinger);
        harness.activateAbility(player2, pingerIndex, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Does not redirect a matching spell controlled by the protected player")
    void doesNotLoopWhenProtectedPlayerControlsSpell() {
        castHarshJudgment(player1, CardColor.RED);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Does not redirect matching spell damage dealt to a creature")
    void doesNotRedirectDamageToCreature() {
        castHarshJudgment(player1, CardColor.RED);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ProdigalSorcerer());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, creature.getId());

        harness.assertInGraveyard(player1, "Prodigal Sorcerer");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Stops redirecting when destroyed in response to a matching spell")
    void stopsRedirectingAfterLeavingBattlefield() {
        castHarshJudgment(player1, CardColor.RED);
        UUID judgmentId = harness.getPermanentId(player1, "Harsh Judgment");
        harness.setHand(player2, List.of(new Shock(), new Disenchant()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, player1.getId());
        harness.castAndResolveInstant(player2, 0, judgmentId);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Harsh Judgment");
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Redirects multicolored sorcery damage after an opponent chooses its mode")
    void redirectsMisfortuneDamageAfterModeChoice() {
        castHarshJudgment(player1, CardColor.RED);
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new Misfortune(), "{1}{B}{R}{G}");
        harness.passBothPriorities();

        harness.handleListChoice(player1, "You put a -1/-1 counter on each creature that player controls and Misfortune deals 4 damage to that player");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 16);
    }

    private void castHarshJudgment(Player player, CardColor color) {
        harness.castFromHand(player, new HarshJudgment(), "{2}{W}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player, color.name());
    }
}
