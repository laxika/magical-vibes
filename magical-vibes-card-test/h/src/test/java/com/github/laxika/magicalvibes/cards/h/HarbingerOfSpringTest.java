package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.c.CryptRats;
import com.github.laxika.magicalvibes.cards.f.FrostOgre;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KamiOfFalseHope;
import com.github.laxika.magicalvibes.cards.k.KamiOfTheHonoredDead;
import com.github.laxika.magicalvibes.cards.l.Lifespinner;
import com.github.laxika.magicalvibes.cards.t.TorrentOfStone;
import com.github.laxika.magicalvibes.cards.t.TwinshotSniper;
import com.github.laxika.magicalvibes.cards.u.UlamogTheInfiniteGyre;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HarbingerOfSpring.class, FrostOgre.class, KamiOfFalseHope.class,
        KamiOfTheHonoredDead.class, Lifespinner.class, TorrentOfStone.class, CryptRats.class,
        GrizzlyBears.class, TwinshotSniper.class, UlamogTheInfiniteGyre.class, WoodlandChangeling.class})
class HarbingerOfSpringTest extends BaseCardTest {

    private void killHarbinger() {
        harness.setHand(player1, List.of(new TorrentOfStone()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Harbinger of Spring"));
    }

    @Test
    @DisplayName("Protection from non-Spirit creatures prevents a non-Spirit creature from blocking")
    void nonSpiritCreatureCannotBlock() {
        addCreatureReady(player1, new HarbingerOfSpring());
        addCreatureReady(player2, new FrostOgre());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("A Spirit creature can block Harbinger of Spring")
    void spiritCreatureCanBlock() {
        addCreatureReady(player1, new HarbingerOfSpring());
        Permanent blocker = addCreatureReady(player2, new KamiOfFalseHope());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Protection prevents combat damage when Harbinger blocks a non-Spirit")
    void nonSpiritCombatDamageIsPrevented() {
        addCreatureReady(player1, new FrostOgre());
        Permanent harbinger = addCreatureReady(player2, new HarbingerOfSpring());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertOnBattlefield(player2, "Harbinger of Spring");
        assertThat(harbinger.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Frost Ogre");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Protection does not prevent combat damage from a Spirit")
    void spiritCombatDamageIsNotPrevented() {
        addCreatureReady(player1, new HarbingerOfSpring());
        addCreatureReady(player2, new KamiOfFalseHope());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Harbinger of Spring");
        harness.assertInGraveyard(player2, "Kami of False Hope");
    }

    @Test
    @DisplayName("A changeling is a Spirit, so it can block Harbinger of Spring")
    void changelingCanBlock() {
        addCreatureReady(player1, new HarbingerOfSpring());
        Permanent blocker = addCreatureReady(player2, new WoodlandChangeling());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Damage a non-Spirit creature's ability deals to each creature is prevented")
    void nonSpiritAbilityDamageIsPrevented() {
        Permanent harbinger = harness.addToBattlefieldAndReturn(player2, new HarbingerOfSpring());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new CryptRats());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, 2, null);
        harness.passBothPriorities();

        assertThat(harbinger.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player2, "Harbinger of Spring");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A non-Spirit creature card's ability from the hand can't target it")
    void nonSpiritCardAbilityOffTheBattlefieldCannotTarget() {
        Permanent harbinger = harness.addToBattlefieldAndReturn(player2, new HarbingerOfSpring());
        harness.setHand(player1, List.of(new TwinshotSniper()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, harbinger.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
        harness.assertInHand(player1, "Twinshot Sniper");
    }

    @Test
    @DisplayName("A non-Spirit creature spell's cast trigger can't target it")
    void nonSpiritCreatureSpellCannotTarget() {
        Permanent harbinger = harness.addToBattlefieldAndReturn(player2, new HarbingerOfSpring());
        harness.setHand(player1, List.of(new UlamogTheInfiniteGyre()));
        harness.addMana(player1, ManaColor.COLORLESS, 11);

        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.castCreature(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .contains(bears.getId())
                .doesNotContain(harbinger.getId());
    }

    @Test
    @DisplayName("Soulshift can return a Spirit with mana value exactly four")
    void soulshiftReturnsSpiritAtManaValueLimit() {
        harness.addToBattlefield(player1, new HarbingerOfSpring());
        Card eligible = new Lifespinner();
        harness.setGraveyard(player1, List.of(eligible));

        killHarbinger();
        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Lifespinner");
        harness.assertNotInGraveyard(player1, "Lifespinner");
    }

    @Test
    @DisplayName("Soulshift returns a targeted Spirit with mana value 4 or less from your graveyard to your hand")
    void soulshiftReturnsEligibleSpirit() {
        harness.addToBattlefield(player1, new HarbingerOfSpring());
        Card eligible = new KamiOfFalseHope();
        Card nonSpirit = new FrostOgre();
        Card tooExpensive = new KamiOfTheHonoredDead();
        Card opponentSpirit = new KamiOfFalseHope();
        harness.setGraveyard(player1, List.of(eligible, nonSpirit, tooExpensive));
        harness.setGraveyard(player2, List.of(opponentSpirit));

        killHarbinger();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactly(eligible.getId());

        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Kami of False Hope");
        harness.assertInGraveyard(player1, "Frost Ogre");
        harness.assertInGraveyard(player1, "Kami of the Honored Dead");
        harness.assertInGraveyard(player2, "Kami of False Hope");
    }

    @Test
    @DisplayName("Soulshift may be declined on resolution after choosing its target")
    void soulshiftCanBeDeclined() {
        harness.addToBattlefield(player1, new HarbingerOfSpring());
        Card eligible = new KamiOfFalseHope();
        harness.setGraveyard(player1, List.of(eligible));

        killHarbinger();

        harness.handleMultipleCardsChosen(player1, List.of(eligible.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Kami of False Hope");
        harness.assertNotInHand(player1, "Kami of False Hope");
    }

    @Test
    @DisplayName("Soulshift does not present a choice without a legal target")
    void noEligibleTargetMeansNoChoice() {
        harness.addToBattlefield(player1, new HarbingerOfSpring());
        harness.setGraveyard(player1, List.of(new FrostOgre(), new KamiOfTheHonoredDead()));

        killHarbinger();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
    }
}
