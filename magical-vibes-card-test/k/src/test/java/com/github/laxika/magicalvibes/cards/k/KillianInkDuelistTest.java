package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BeamingDefiance;
import com.github.laxika.magicalvibes.cards.e.EidolonOfCountlessBattles;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IntoTheVoid;
import com.github.laxika.magicalvibes.cards.l.LullmagesDomination;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.n.NyxbornShieldmate;
import com.github.laxika.magicalvibes.cards.p.PillardropWarden;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KillianInkDuelist.class, NyxbornShieldmate.class, GrizzlyBears.class, IntoTheVoid.class, MindRot.class,
        LullmagesDomination.class, PillardropWarden.class, BeamingDefiance.class, EidolonOfCountlessBattles.class})
class KillianInkDuelistTest extends BaseCardTest {

    @Test
    @DisplayName("Reduces a spell targeting creatures by two generic mana, once for multiple targets")
    void reducesCreatureTargetingSpellOnce() {
        harness.addToBattlefield(player1, new KillianInkDuelist());
        Permanent firstBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, List.of(firstBear.getId(), secondBear.getId()));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .filteredOn(card -> card.getName().equals("Grizzly Bears"))
                .hasSize(2);
    }

    @Test
    @DisplayName("Reduces an alternative cost: a bestow cost of {2}{W} targeting a creature costs only {W}")
    void reducesBestowCostOfCreatureTargetingSpell() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new NyxbornShieldmate()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castWithAlternateCost(player1, 0, bear.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.addToBattlefield(player1, new KillianInkDuelist());
        harness.castWithAlternateCost(player1, 0, bear.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Nyxborn Shieldmate"))
                .singleElement()
                .satisfies(aura -> assertThat(aura.getAttachedTo()).isEqualTo(bear.getId()));
    }

    @Test
    @DisplayName("A bestow cost reduced below the mana cost makes the card castable: {2}{W}{W} for {W}{W}")
    void reducedBestowCostMakesCardPlayable() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new EidolonOfCountlessBattles()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .doesNotContain(0);

        harness.addToBattlefield(player1, new KillianInkDuelist());

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .contains(0);
        harness.castWithAlternateCost(player1, 0, bear.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Does not reduce a spell targeting a player")
    void doesNotReducePlayerTargetingSpell() {
        harness.addToBattlefield(player1, new KillianInkDuelist());
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reducesSpellTargetingOwnCreature() {
        Permanent killian = harness.addToBattlefieldAndReturn(player1, new KillianInkDuelist());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of(killian.getId()));

        harness.assertInHand(player1, "Killian, Ink Duelist");
        harness.assertNotOnBattlefield(player1, "Killian, Ink Duelist");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void doesNotReduceOpponentsSpell() {
        harness.addToBattlefield(player2, new KillianInkDuelist());
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(bear.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doesNotReduceSpellWithNoChosenTargets() {
        harness.addToBattlefield(player1, new KillianInkDuelist());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotReplaceColoredManaWithGenericMana() {
        Permanent killian = harness.addToBattlefieldAndReturn(player1, new KillianInkDuelist());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(killian.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reducesInstantWithoutReducingItsColoredRequirement() {
        Permanent killian = harness.addToBattlefieldAndReturn(player1, new KillianInkDuelist());
        harness.setHand(player1, List.of(new BeamingDefiance()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, killian.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, killian)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, killian)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Beaming Defiance");
    }

    @Test
    void combinesDiscountWithSpellsOwnTargetBasedDiscount() {
        harness.addToBattlefield(player1, new KillianInkDuelist());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PillardropWarden());
        harness.setGraveyard(player2, List.of(new PillardropWarden(), new PillardropWarden(),
                new PillardropWarden(), new PillardropWarden(), new PillardropWarden(),
                new PillardropWarden(), new PillardropWarden(), new PillardropWarden()));
        harness.setHand(player1, List.of(new LullmagesDomination()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 4, target.getId());

        harness.assertOnBattlefield(player1, "Pillardrop Warden");
        harness.assertNotOnBattlefield(player2, "Pillardrop Warden");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A face-down Killian has no text, so a creature-targeting spell costs full price")
    void faceDownKillianReducesNothing() {
        harness.addToBattlefieldAndReturn(player1, new KillianInkDuelist()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new IntoTheVoid()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(bear.getId())))
                .isInstanceOf(IllegalStateException.class);
    }
}
