package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.t.TokTokVolcanoBorn;
import com.github.laxika.magicalvibes.cards.a.AutumnTailKitsuneSage;
import com.github.laxika.magicalvibes.cards.k.KitsuneMystic;
import com.github.laxika.magicalvibes.cards.a.AkkiLavarunner;
import com.github.laxika.magicalvibes.cards.b.BorosRecruit;
import com.github.laxika.magicalvibes.cards.c.Char;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.t.TatteredDrake;
import com.github.laxika.magicalvibes.cards.v.VedalkenDismisser;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DimirDoppelganger.class, TatteredDrake.class, BorosRecruit.class, Char.class,
        Clone.class, VedalkenDismisser.class, AkkiLavarunner.class, KitsuneMystic.class, AutumnTailKitsuneSage.class, TokTokVolcanoBorn.class})
class DimirDoppelgangerTest extends BaseCardTest {

    @Test
    void exilesCreatureFromAnyGraveyardAndBecomesCopyWithAbility() {
        Permanent doppelganger = addReadyDoppelganger();
        TatteredDrake target = new TatteredDrake();
        harness.setGraveyard(player2, List.of(target));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, target.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(target);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(doppelganger.getId())).isEqualTo(1);
    }

    @Test
    void retainedAbilityCanBeActivatedAgainAfterCopying() {
        Permanent doppelganger = addReadyDoppelganger();
        BorosRecruit firstTarget = new BorosRecruit();
        BorosRecruit secondTarget = new BorosRecruit();
        harness.setGraveyard(player2, List.of(firstTarget));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, firstTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        harness.setGraveyard(player1, List.of(secondTarget));
        addActivationMana();
        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, secondTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(secondTarget);
        assertThat(doppelganger.getCard().getActivatedAbilities(Zone.BATTLEFIELD)).hasSize(1);
    }

    @Test
    void rejectsNoncreatureGraveyardTarget() {
        Permanent doppelganger = addReadyDoppelganger();
        Char target = new Char();
        harness.setGraveyard(player2, List.of(target));
        addActivationMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, target.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doesNothingIfTargetLeavesGraveyardBeforeResolution() {
        Permanent doppelganger = addReadyDoppelganger();
        BorosRecruit target = new BorosRecruit();
        harness.setGraveyard(player2, List.of(target));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, target.getId(), Zone.GRAVEYARD);
        gd.playerGraveyards.get(player2.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(doppelganger.getCard().getActivatedAbilities(Zone.BATTLEFIELD)).hasSize(1);
    }

    @Test
    void exilesTargetEvenIfSourceLeavesBeforeResolution() {
        Permanent doppelganger = addReadyDoppelganger();
        BorosRecruit target = new BorosRecruit();
        harness.setGraveyard(player2, List.of(target));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, target.getId(), Zone.GRAVEYARD);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(harness.getGameData(), doppelganger));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(target);
    }

    @Test
    void replacesPreviouslyCopiedAbilitiesWhenCopyingAgain() {
        Permanent doppelganger = addReadyDoppelganger();
        TatteredDrake firstTarget = new TatteredDrake();
        BorosRecruit secondTarget = new BorosRecruit();
        harness.setGraveyard(player2, List.of(firstTarget, secondTarget));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, firstTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        addActivationMana();
        harness.activateAbility(player1, battlefieldIndex(doppelganger), 1,
                null, secondTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.BLACK, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(doppelganger),
                0, null, null)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.regenerationShieldCount(doppelganger.getId())).isZero();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(firstTarget, secondTarget);
    }

    @Test
    void becomingCopyDoesNotTriggerEntersAbility() {
        Permanent doppelganger = addReadyDoppelganger();
        Permanent otherCreature = addCreatureReady(player2, new BorosRecruit());
        VedalkenDismisser target = new VedalkenDismisser();
        harness.setGraveyard(player2, List.of(target));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, target.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(target);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(doppelganger);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(otherCreature);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({Clone.class, DimirDoppelganger.class, BorosRecruit.class})
    void cloneOfDoppelgangerRetainsCopyAbilityAfterUsingIt() {
        Permanent original = addCreatureReady(player2, new DimirDoppelganger());
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        Permanent clone = findPermanent(player1, "Dimir Doppelganger");
        BorosRecruit firstTarget = new BorosRecruit();
        BorosRecruit secondTarget = new BorosRecruit();
        harness.setGraveyard(player2, List.of(firstTarget, secondTarget));
        addActivationMana();

        harness.activateAbility(player1, battlefieldIndex(clone), 0,
                null, firstTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        addActivationMana();
        harness.activateAbility(player1, battlefieldIndex(clone), 0,
                null, secondTarget.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(firstTarget, secondTarget);
    }

    @Test
    @DisplayName("Once flipped, it stays flipped as it becomes a copy of another flip card, keeping its ability")
    void staysFlippedAsItCopiesAnotherFlipCard() {
        Permanent doppelganger = addReadyDoppelganger();
        AkkiLavarunner akki = new AkkiLavarunner();
        KitsuneMystic mystic = new KitsuneMystic();
        harness.setGraveyard(player2, List.of(akki, mystic));
        addActivationMana();
        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, akki.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        assertThat(doppelganger.getCard().getName()).isEqualTo("Akki Lavarunner");

        doppelganger.setFlipped(true);
        assertThat(doppelganger.getCard().getName()).isEqualTo("Tok-Tok, Volcano Born");

        addActivationMana();
        harness.activateAbility(player1, battlefieldIndex(doppelganger), 0,
                null, mystic.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(doppelganger.getCard().getName()).isEqualTo("Autumn-Tail, Kitsune Sage");
        assertThat(doppelganger.getCard().getActivatedAbilities(Zone.BATTLEFIELD)).hasSize(2);
    }

    private Permanent addReadyDoppelganger() {
        return addCreatureReady(player1, new DimirDoppelganger());
    }

    private void addActivationMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }
}
