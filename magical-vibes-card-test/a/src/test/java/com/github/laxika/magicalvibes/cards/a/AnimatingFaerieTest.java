package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BringToLife;
import com.github.laxika.magicalvibes.cards.c.CrystalSlipper;
import com.github.laxika.magicalvibes.cards.g.GoldenEgg;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.i.IronMyr;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.s.SkySkiff;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnimatingFaerie.class, BringToLife.class, GoldenEgg.class, HardenedScales.class,
        IronMyr.class, MindStone.class, CrystalSlipper.class, SkySkiff.class})
class AnimatingFaerieTest extends BaseCardTest {

    @Test
    @DisplayName("The artifact is already a creature when the counters are put on it, so Hardened Scales adds one")
    void animationHappensBeforeCreatureCounterReplacement() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.setHand(player1, List.of(new AnimatingFaerie()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAdventure(player1, 0, egg.getId());
        harness.passBothPriorities();

        assertThat(egg.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, egg)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, egg)).isEqualTo(5);
    }

    @Test
    @DisplayName("A resolved Bring to Life is exiled and Animating Faerie can then be cast from exile")
    void adventureExilesCardAndAllowsCastingCreatureFace() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        AnimatingFaerie card = new AnimatingFaerie();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAdventure(player1, 0, egg.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotInGraveyard(player1, "Animating Faerie");

        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Animating Faerie");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(gqs.isCreature(gd, egg)).isTrue();
    }

    @Test
    @DisplayName("Animating Faerie can be cast from hand as a creature without going on an Adventure")
    void creatureFaceCanBeCastWithoutTakingAdventure() {
        harness.setHand(player1, List.of(new AnimatingFaerie()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Animating Faerie");
    }

    @Test
    @DisplayName("Bring to Life can't target a permanent that isn't an artifact")
    void adventureCannotTargetNonartifactPermanent() {
        Permanent faerie = harness.addToBattlefieldAndReturn(player1, new AnimatingFaerie());
        harness.setHand(player1, List.of(new AnimatingFaerie()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, faerie.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Bring to Life adds four counters to those the artifact already has")
    void animationAddsFourCountersWithoutRemovingExistingCounters() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        egg.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setHand(player1, List.of(new AnimatingFaerie()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAdventure(player1, 0, egg.getId());
        harness.passBothPriorities();

        assertThat(egg.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, egg)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, egg)).isEqualTo(6);
    }

    @Test
    @DisplayName("The animation and the counters last beyond the end of the turn")
    void animationAndCountersPersistAfterTurnEnds() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        harness.setHand(player1, List.of(new AnimatingFaerie()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAdventure(player1, 0, egg.getId());
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.isCreature(gd, egg)).isTrue();
        assertThat(egg.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, egg)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, egg)).isEqualTo(4);
    }

    @Test
    @DisplayName("Bring to Life whose target is gone goes to the graveyard and can't be cast from exile")
    void adventureWithRemovedTargetGoesToGraveyardInsteadOfExile() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        AnimatingFaerie card = new AnimatingFaerie();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAdventure(player1, 0, egg.getId());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Golden Egg");
        harness.assertInGraveyard(player1, "Animating Faerie");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    @DisplayName("Bring to Life makes a noncreature artifact you control a 0/0 creature with four +1/+1 counters")
    void bringToLifeAnimatesControlledNoncreatureArtifactWithFourCounters() {
        Permanent mindStone = harness.addToBattlefieldAndReturn(player1, new MindStone());
        AnimatingFaerie card = new AnimatingFaerie();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, mindStone.getId());
        harness.passBothPriorities();

        assertThat(mindStone.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.isCreature(gd, mindStone)).isTrue();
        assertThat(gqs.getEffectivePower(gd, mindStone)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, mindStone)).isEqualTo(4);
        assertThat(mindStone.getCard().hasType(CardType.ARTIFACT)).isTrue();
    }

    @Test
    @DisplayName("Bring to Life can't target an artifact creature or an opponent's artifact")
    void bringToLifeCannotTargetArtifactCreatureOrOpponentsArtifact() {
        Permanent artifactCreature = harness.addToBattlefieldAndReturn(player1, new IronMyr());
        AnimatingFaerie firstCard = new AnimatingFaerie();
        harness.setHand(player1, List.of(firstCard));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, artifactCreature.getId()))
                .isInstanceOf(IllegalStateException.class);

        Permanent opponentArtifact = harness.addToBattlefieldAndReturn(player2, new MindStone());
        AnimatingFaerie secondCard = new AnimatingFaerie();
        harness.setHand(player1, List.of(secondCard));

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, opponentArtifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An attached Equipment that becomes a creature becomes unattached and stops boosting its creature")
    void animatedEquipmentBecomesUnattached() {
        Permanent slipper = harness.addToBattlefieldAndReturn(player1, new CrystalSlipper());
        Permanent faerie = addCreatureReady(player1, new AnimatingFaerie());
        slipper.setAttachedTo(faerie.getId());
        assertThat(gqs.getEffectivePower(gd, faerie)).isEqualTo(3);

        castBringToLife(slipper);

        assertThat(slipper.isAttached()).isFalse();
        assertThat(gqs.isCreature(gd, slipper)).isTrue();
        assertThat(gqs.isArtifact(gd, slipper)).isTrue();
        assertThat(gqs.getEffectivePower(gd, slipper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, slipper)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, faerie)).isEqualTo(2);
    }

    @Test
    @DisplayName("Equipping with an Equipment that is a creature doesn't attach it")
    void animatedEquipmentCannotBecomeAttached() {
        Permanent slipper = harness.addToBattlefieldAndReturn(player1, new CrystalSlipper());
        Permanent faerie = addCreatureReady(player1, new AnimatingFaerie());
        castBringToLife(slipper);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, faerie.getId());
        harness.passBothPriorities();

        assertThat(slipper.isAttached()).isFalse();
        assertThat(gqs.getEffectivePower(gd, faerie)).isEqualTo(2);
    }

    @Test
    @DisplayName("A Vehicle's base power and toughness become 0/0 and stay 0/0 when it is crewed afterwards")
    void vehicleKeepsZeroBasePowerAndToughnessWhenCrewed() {
        Permanent skiff = harness.addToBattlefieldAndReturn(player1, new SkySkiff());
        Permanent crew = addCreatureReady(player1, new AnimatingFaerie());
        castBringToLife(skiff);
        assertThat(gqs.getEffectivePower(gd, skiff)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, skiff)).isEqualTo(4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(crew.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, skiff)).isTrue();
        assertThat(gqs.getEffectivePower(gd, skiff)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, skiff)).isEqualTo(4);
    }

    @Test
    @DisplayName("An animated artifact that came under your control this turn can't attack")
    void newlyControlledAnimatedArtifactCannotAttack() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        // A ready creature keeps the attacker declaration open, so only the Egg can make it illegal.
        addCreatureReady(player1, new AnimatingFaerie());
        castBringToLife(egg);

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(egg.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("An animated artifact controlled since the turn began can attack the turn it becomes a creature")
    void animatedArtifactControlledSinceTurnBeganCanAttack() {
        Permanent egg = harness.addToBattlefieldAndReturn(player1, new GoldenEgg());
        egg.setSummoningSick(false);
        castBringToLife(egg);

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player2, 16);
    }

    private void castBringToLife(Permanent target) {
        harness.setHand(player1, List.of(new AnimatingFaerie()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castAdventure(player1, 0, target.getId());
        harness.passBothPriorities();
    }
}
