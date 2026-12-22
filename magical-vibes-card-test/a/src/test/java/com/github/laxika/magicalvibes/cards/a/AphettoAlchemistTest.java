package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SlateOfAncestry;
import com.github.laxika.magicalvibes.cards.t.TribalGolem;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AphettoAlchemist.class, Forest.class, GlorySeeker.class, Pacifism.class,
        Shock.class, SlateOfAncestry.class, TribalGolem.class})
class AphettoAlchemistTest extends BaseCardTest {

    @Test
    @DisplayName("Untaps target creature, even one an opponent controls")
    void untapsTargetCreature() {
        addReadyAlchemist(player1);
        Permanent target = addCreatureReady(player2, new GlorySeeker());
        target.tap();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untaps target noncreature artifact")
    void untapsTargetArtifact() {
        addReadyAlchemist(player1);
        Permanent target = addReadyArtifact(player2);
        target.tap();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untaps target artifact creature")
    void untapsTargetArtifactCreature() {
        addReadyAlchemist(player1);
        Permanent target = addCreatureReady(player2, new TribalGolem());
        target.tap();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untaps a face-down creature")
    void untapsFaceDownCreature() {
        addReadyAlchemist(player1);
        Permanent target = faceDown(player2, new AphettoAlchemist());
        target.tap();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(target.isFaceDown()).isTrue();
    }

    @Test
    @DisplayName("Can't target an enchantment")
    void cannotTargetAnEnchantment() {
        Permanent alchemist = addReadyAlchemist(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        target.setAttachedTo(alchemist.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact or creature");
        assertThat(alchemist.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can't target a land")
    void cannotTargetALand() {
        Permanent alchemist = addReadyAlchemist(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact or creature");
        assertThat(alchemist.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can target and untap itself")
    void canUntapItself() {
        Permanent alchemist = addReadyAlchemist(player1);

        harness.activateAbility(player1, 0, null, alchemist.getId());
        assertThat(alchemist.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(alchemist.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can be cast face down for {3} and turned face up for {U}")
    void canBeMorphedFaceDownAndTurnedFaceUp() {
        harness.setHand(player1, List.of(new AphettoAlchemist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent alchemist = findPermanent(player1, "Aphetto Alchemist");
        assertThat(alchemist.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(alchemist));

        assertThat(alchemist.isFaceDown()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Can target a creature that is already untapped")
    void canTargetAnUntappedCreature() {
        Permanent alchemist = addReadyAlchemist(player1);
        Permanent target = addCreatureReady(player2, new GlorySeeker());

        harness.activateAbility(player1, 0, null, target.getId());
        assertThat(alchemist.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(alchemist.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can't be activated while summoning sick")
    void cannotActivateWhileSummoningSick() {
        Permanent alchemist = harness.addToBattlefieldAndReturn(player1, new AphettoAlchemist());
        Permanent target = addCreatureReady(player2, new GlorySeeker());
        target.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");

        assertThat(alchemist.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Turning it face up the turn it was cast doesn't remove its summoning sickness")
    void turningFaceUpDoesNotRemoveSummoningSickness() {
        Permanent alchemist = castFaceDownAlchemist();
        Permanent target = addCreatureReady(player2, new GlorySeeker());
        target.tap();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.turnFaceUp(player1, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");

        assertThat(alchemist.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability still untaps its target when the Alchemist dies in response")
    void abilityResolvesAfterAlchemistDies() {
        Permanent alchemist = addReadyAlchemist(player1);
        Permanent target = addCreatureReady(player1, new GlorySeeker());
        target.tap();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.castAndResolveInstant(player2, 0, alchemist.getId());

        harness.assertInGraveyard(player1, "Aphetto Alchemist");
        assertThat(target.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A face-down Alchemist doesn't have the untap ability")
    void faceDownAlchemistHasNoUntapAbility() {
        Permanent alchemist = castFaceDownAlchemist();
        alchemist.setSummoningSick(false);
        Permanent target = addCreatureReady(player2, new GlorySeeker());
        target.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(alchemist.isTapped()).isFalse();
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Turning it face up doesn't use the stack and restores the untap ability")
    void turningFaceUpRestoresUntapAbilityWithoutUsingTheStack() {
        Permanent alchemist = castFaceDownAlchemist();
        alchemist.setSummoningSick(false);
        Permanent target = addCreatureReady(player2, new GlorySeeker());
        target.tap();
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.turnFaceUp(player1, 0);

        assertThat(alchemist.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isFalse();
        assertThat(alchemist.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Colorless mana can't pay the {U} morph cost")
    void colorlessManaCannotPayTheMorphCost() {
        Permanent alchemist = castFaceDownAlchemist();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(alchemist.isFaceDown()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    private Permanent castFaceDownAlchemist() {
        harness.setHand(player1, List.of(new AphettoAlchemist()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();
        return findPermanent(player1, "Aphetto Alchemist");
    }

    private Permanent addReadyAlchemist(Player player) {
        return addCreatureReady(player, new AphettoAlchemist());
    }

    private Permanent addReadyArtifact(Player player) {
        return harness.addToBattlefieldAndReturn(player, new SlateOfAncestry());
    }
}
