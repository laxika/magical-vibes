package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AngelicFavor;
import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.d.DistortingLens;
import com.github.laxika.magicalvibes.cards.f.FootNinjas;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlimpseTheUnthinkablePlaytest;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HerosDownfall;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.l.LunarHatchling;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PatronOfTheAkki;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RibbonsOfTheReikai;
import com.github.laxika.magicalvibes.cards.s.SpiderManWebSlinger;
import com.github.laxika.magicalvibes.cards.t.TorrentOfStone;
import com.github.laxika.magicalvibes.cards.v.VeilOfSecrecy;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The permanents an alternative cost, a cost to cast from a graveyard and a splice cost take. */
@CardUsed({AngelicFavor.class, AshayaSoulOfTheWild.class, DistortingLens.class, FootNinjas.class, Forest.class,
        GlimpseTheUnthinkablePlaytest.class, GravebaneZombie.class, GrizzlyBears.class, HerosDownfall.class, JaceBeleren.class,
        KalitasTraitorOfGhet.class, LunarHatchling.class, Mountain.class, PatronOfTheAkki.class, Plains.class,
        RibbonsOfTheReikai.class, SpiderManWebSlinger.class, TorrentOfStone.class, VeilOfSecrecy.class})
@DisplayName("Permanents that pay a cost of a cast")
class PermanentCostsOfCastsTest extends BaseCardTest {

    private void castRibbonsSplicing(List<Card> spliced, List<Permanent> payment) {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PatronOfTheAkki());
        List<Card> hand = new ArrayList<>(List.of(new RibbonsOfTheReikai()));
        hand.addAll(spliced);
        harness.setHand(player1, hand);
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.casts().playCardWithSplice(player1, 0, 0, null, null, List.of(target.getId()), List.of(1, 2),
                payment.stream().map(Permanent::getId).toList());
    }

    @Test
    @DisplayName("A creature returned for one spliced card is not asked about as if it died for another's sacrifice")
    void returnedCreatureIsNotTreatedAsSacrificed() {
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
        harness.addToBattlefield(player1, new DistortingLens());
        Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
        harness.activateAbility(player1, 0, 0, null, zombie.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent otherMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());

        castRibbonsSplicing(List.of(new VeilOfSecrecy(), new TorrentOfStone()),
                List.of(zombie, mountain, otherMountain));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Gravebane Zombie");
        harness.assertNotOnBattlefield(player1, "Mountain");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Two spliced cards that each sacrifice two Mountains need four different ones")
    void twoSplicedSacrificesNeedDifferentPermanents() {
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent otherMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());

        assertThatThrownBy(() -> castRibbonsSplicing(List.of(new TorrentOfStone(), new TorrentOfStone()),
                List.of(mountain, otherMountain, mountain, otherMountain)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(mountain, otherMountain);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A creature that can't be chosen can't be returned for an alternative cost")
    void unchoosableCreatureIsNotReturned() {
        Permanent glimpse = harness.addToBattlefieldAndReturn(player1, new GlimpseTheUnthinkablePlaytest());
        glimpse.tap();
        harness.setHand(player1, List.of(new SpiderManWebSlinger()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, List.of(glimpse.getId())))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("can't be chosen");

        harness.assertInHand(player1, "Spider-Man, Web-Slinger");
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(glimpse);
    }

    @Test
    @DisplayName("A creature that can't be chosen can't be tapped for an alternative cost")
    void unchoosableCreatureIsNotTapped() {
        harness.addToBattlefield(player1, new Plains());
        Permanent glimpse = harness.addToBattlefieldAndReturn(player1, new GlimpseTheUnthinkablePlaytest());
        harness.setHand(player1, List.of(new AngelicFavor()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, List.of(glimpse.getId())))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("can't be chosen");

        assertThat(glimpse.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A land that can't be chosen can't be exiled for an escape cost")
    void unchoosableLandIsNotExiled() {
        harness.addToBattlefield(player1, new AshayaSoulOfTheWild());
        Permanent glimpse = harness.addToBattlefieldAndReturn(player1, new GlimpseTheUnthinkablePlaytest());
        harness.setGraveyard(player1, List.of(new LunarHatchling(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.permission(0), glimpse.getId()))
                .pay(CostPayment.graveyardCards(CostKey.permission(1), List.of(0, 1, 2, 3, 4))).build()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("can't be chosen");

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(glimpse);
    }

    @Test
    @DisplayName("An unblocked creature whose attacked planeswalker is gone can still be returned for sneak")
    void sneakReturnsAttackerWhosePlaneswalkerIsGone() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new FootNinjas(), new HerosDownfall()));
        harness.addMana(player1, ManaColor.BLACK, 6);
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.forceActivePlayer(player1);
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);
            harness.clearPriorityPassed();
            attacker.setAttacking(true);
            attacker.setAttackTarget(jace.getId());
            harness.castInstant(player1, 1, jace.getId());
            harness.passBothPriorities();
            harness.assertNotOnBattlefield(player2, "Jace Beleren");

            harness.castWithAlternateCost(player1, 0, List.of(attacker.getId()));
            harness.assertInHand(player1, "Grizzly Bears");
            harness.passBothPriorities();
        });

        Permanent ninjas = findPermanent(player1, "Foot Ninjas");
        assertThat(ninjas.isTapped()).isTrue();
        assertThat(ninjas.isAttacking()).isFalse();
    }
}
