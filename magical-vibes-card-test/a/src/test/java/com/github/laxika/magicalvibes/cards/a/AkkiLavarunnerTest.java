package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.c.Cytoshape;
import com.github.laxika.magicalvibes.cards.c.CacklingCounterpart;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.b.BoundByMoonsilver;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.s.SoulsFire;
import com.github.laxika.magicalvibes.cards.t.TokTokVolcanoBorn;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AkkiLavarunner.class, TokTokVolcanoBorn.class, GrizzlyBears.class, SoulsFire.class,
        BoundByMoonsilver.class, Clone.class, CacklingCounterpart.class, Cytoshape.class})
class AkkiLavarunnerTest extends BaseCardTest {

    @Test
    @DisplayName("Flips after dealing combat damage to the defending player")
    void flipsAfterCombatDamageToOpponent() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());

        declareAttackers(List.of(0));
        resolveCombat(player1);
        resolveAllTriggers(); // the damage trigger resolves

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(akki.isFlipped()).isTrue();
    }

    @Test
    @DisplayName("Does not flip when its combat damage only hits a blocker")
    void staysUnflippedWhenBlocked() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        harness.addToBattlefield(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(akki.isFlipped()).isFalse();
    }

    @Test
    @DisplayName("Flips after dealing noncombat damage to the opponent")
    void flipsAfterNoncombatDamageToOpponent() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        harness.setHand(player1, List.of(new SoulsFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, List.of(akki.getId(), player2.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(akki.isFlipped()).isTrue();
    }

    @Test
    @DisplayName("Does not flip when its noncombat damage hits its controller")
    void staysUnflippedWhenNoncombatDamageHitsController() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        harness.setHand(player1, List.of(new SoulsFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, List.of(akki.getId(), player1.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(akki.isFlipped()).isFalse();
    }

    @Test
    @DisplayName("Once flipped, its own later damage to a player is increased by 1")
    void flippedCreatureUsesFlippedAbilities() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        harness.setHand(player1, List.of(new SoulsFire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, List.of(akki.getId(), player2.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        declareAttackers(List.of(0));
        resolveCombat(player1);

        // 1 damage as Akki Lavarunner, then 2 plus 1 as Tok-Tok, Volcano Born.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("A Clone that copied it flips after dealing damage to an opponent")
    void cloneOfAkkiFlips() {
        Permanent akki = addCreatureReady(player2, new AkkiLavarunner());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, akki.getId());
        Permanent clone = findPermanent(player1, "Akki Lavarunner");

        harness.setHand(player1, List.of(new SoulsFire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, List.of(clone.getId(), player2.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(clone.getCard().getName()).isEqualTo("Tok-Tok, Volcano Born");
    }

    @Test
    @DisplayName("A restriction on transforming does not prevent flipping")
    void flipsWhileEnchantedByBoundByMoonsilver() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        harness.setHand(player1, List.of(new BoundByMoonsilver()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0, akki.getId());
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new SoulsFire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, List.of(akki.getId(), player2.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(akki.isFlipped()).isTrue();
    }

    @Test
    @DisplayName("A flipped copy keeps Akki Lavarunner's mana value and red color")
    void flippedCopyKeepsManaCost() {
        Permanent akki = addCreatureReady(player2, new AkkiLavarunner());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, akki.getId());
        Permanent clone = findPermanent(player1, "Akki Lavarunner");
        clone.setFlipped(true);

        assertThat(clone.getCard().getName()).isEqualTo("Tok-Tok, Volcano Born");
        assertThat(gqs.getPermanentManaValue(gd, clone)).isEqualTo(4);
        assertThat(clone.getEffectiveColor()).isEqualTo(akki.getEffectiveColor());
    }

    @Test
    @DisplayName("A token copy of a flipped Akki enters unflipped and can flip itself")
    void tokenCopyOfFlippedAkkiEntersUnflipped() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        akki.setFlipped(true);
        harness.setHand(player1, List.of(new CacklingCounterpart(), new SoulsFire()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castAndResolveInstant(player1, 0, akki.getId());

        Permanent token = findPermanent(player1, "Akki Lavarunner");
        assertThat(token.getCard().isToken()).isTrue();

        harness.addMana(player1, ManaColor.RED, 3);
        harness.castInstant(player1, 0, List.of(token.getId(), player2.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(token.getCard().getName()).isEqualTo("Tok-Tok, Volcano Born");
        assertThat(token.getCard().isToken()).isTrue();
    }

    @Test
    @DisplayName("A flipped Akki that was a copy of another creature this turn is Tok-Tok again when the copy ends")
    void staysFlippedAfterTemporaryCopy() {
        Permanent akki = addCreatureReady(player1, new AkkiLavarunner());
        akki.setFlipped(true);
        // The only nonlegendary creature, so the one it becomes a copy of.
        addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Cytoshape()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, akki.getId());
        assertThat(akki.getCard().getName()).isEqualTo("Grizzly Bears");

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(akki.getCard().getName()).isEqualTo("Tok-Tok, Volcano Born");
    }
}
