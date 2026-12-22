package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FacelessHaven;
import com.github.laxika.magicalvibes.cards.f.FrostBite;
import com.github.laxika.magicalvibes.cards.g.GatesOfIstfell;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredForest;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvalancheCaller.class, SnowCoveredForest.class, GatesOfIstfell.class, FacelessHaven.class, FrostBite.class})
class AvalancheCallerTest extends BaseCardTest {

    @Test
    @DisplayName("Animates a snow land you control into a 4/4 Elemental with hexproof and haste")
    void animatesSnowLandYouControl() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.isLand(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(4);
        assertThat(gqs.getEffectiveSubtypes(gd, snowLand)).contains(CardSubtype.ELEMENTAL);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Animation wears off at end of turn")
    void animationWearsOffAtEndOfTurn() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isFalse();
        assertThat(gqs.isLand(gd, snowLand)).isTrue();
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Cannot target a snow land controlled by an opponent")
    void cannotTargetOpponentsSnowLand() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, snowLand.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a nonsnow land")
    void cannotTargetNonsnowLand() {
        addCallerReady(player1);
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new GatesOfIstfell());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a nonland permanent")
    void cannotTargetNonlandPermanent() {
        addCallerReady(player1);
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new AvalancheCaller());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bear.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The ability can be activated while Avalanche Caller is tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent caller = harness.addToBattlefieldAndReturn(player1, new AvalancheCaller());
        caller.setSummoningSick(true);
        caller.tap();
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(4);
        assertThat(caller.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The ability still resolves after Avalanche Caller leaves the battlefield")
    void resolvesAfterCallerLeavesBattlefield() {
        Permanent caller = addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        gd.playerBattlefields.get(player1.getId()).remove(caller);
        gd.playerGraveyards.get(player1.getId()).add(caller.getCard());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HEXPROOF)).isTrue();
    }

    @Test
    @DisplayName("Can target a snow land that is already animated")
    void canAnimateAnAlreadyAnimatedSnowLand() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, snowLand.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, snowLand)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, snowLand)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Does nothing if an opponent gains control of the land before the ability resolves")
    void doesNotAnimateLandThatChangesControllerBeforeResolution() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, snowLand.getId());
        gd.playerBattlefields.get(player1.getId()).remove(snowLand);
        gd.playerBattlefields.get(player2.getId()).add(snowLand);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, snowLand)).isFalse();
        assertThat(gqs.hasKeyword(gd, snowLand, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("The ability can't be activated with only one mana")
    void cannotActivateWithoutTwoMana() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, snowLand.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gqs.isCreature(gd, snowLand)).isFalse();
    }

    @Test
    @DisplayName("Haste lets a newly controlled animated land attack for 4")
    void newlyControlledLandCanAttack() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        snowLand.setSummoningSick(true);
        harness.setLife(player2, 20);
        animate(snowLand);

        declareAttackers(List.of(1));
        resolveCombat();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("A newly controlled animated land keeps its land type and can still tap for mana")
    void newlyControlledLandStillTapsForMana() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        snowLand.setSummoningSick(true);
        animate(snowLand);

        assertThat(snowLand.isTapped()).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, snowLand, CardSubtype.FOREST)).isTrue();
        harness.tapPermanent(player1, 1);

        assertThat(snowLand.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A tapped land stays tapped when it is animated")
    void doesNotUntapLand() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        snowLand.tap();

        animate(snowLand);

        assertThat(gqs.isCreature(gd, snowLand)).isTrue();
        assertThat(snowLand.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An opponent can't target the animated land with a spell")
    void opponentCannotTargetAnimatedLand() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        animate(snowLand);
        harness.setHand(player2, List.of(new FrostBite()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, snowLand.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The land's controller can target the animated land with a spell")
    void controllerCanTargetAnimatedLand() {
        addCallerReady(player1);
        Permanent snowLand = addSnowLand(player1);
        animate(snowLand);
        harness.setHand(player1, List.of(new FrostBite()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, snowLand.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Animating an animated Faceless Haven makes it 4/4 and keeps its vigilance and creature types")
    void overridesPowerToughnessOfEarlierAnimation() {
        addCallerReady(player1);
        Permanent haven = harness.addToBattlefieldAndReturn(player1, new FacelessHaven());
        animateHaven();
        assertThat(gqs.getEffectiveToughness(gd, haven)).isEqualTo(3);

        animate(haven);

        assertThat(gqs.getEffectivePower(gd, haven)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, haven)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, haven, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, haven, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, haven, CardSubtype.GOBLIN)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, haven, CardSubtype.ELEMENTAL)).isTrue();
    }

    @Test
    @DisplayName("Faceless Haven's later animation makes it 4/3 but leaves it hexproof and haste")
    void laterAnimationOverridesPowerToughness() {
        addCallerReady(player1);
        Permanent haven = harness.addToBattlefieldAndReturn(player1, new FacelessHaven());
        animate(haven);

        animateHaven();

        assertThat(gqs.getEffectivePower(gd, haven)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, haven)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, haven, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, haven, Keyword.HASTE)).isTrue();
    }

    /** Resolves the ability of player1's Avalanche Caller, their first permanent, on {@code land}. */
    private void animate(Permanent land) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, land.getId());
        harness.passBothPriorities();
    }

    /** Resolves the animation ability of player1's Faceless Haven, their second permanent. */
    private void animateHaven() {
        gd.playerManaPools.get(player1.getId())
                .add(ManaColor.COLORLESS, 3, ManaProvenance.of(ManaSourceTrait.SNOW));
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();
    }

    private Permanent addCallerReady(Player player) {
        Permanent caller = harness.addToBattlefieldAndReturn(player, new AvalancheCaller());
        caller.setSummoningSick(false);
        return caller;
    }

    private Permanent addSnowLand(Player player) {
        return harness.addToBattlefieldAndReturn(player, new SnowCoveredForest());
    }
}
