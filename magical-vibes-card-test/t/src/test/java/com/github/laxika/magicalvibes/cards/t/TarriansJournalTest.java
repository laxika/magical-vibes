package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsubstantiate;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TarriansJournal.class, TheTombOfAclazotz.class, GrizzlyBears.class, Forest.class, TithingBlade.class, Unsubstantiate.class})
class TarriansJournalTest extends BaseCardTest {

    @Test
    @DisplayName("The front face sacrifices another artifact or creature and draws a card")
    void sacrificesAnotherArtifactOrCreatureAndDraws() {
        Permanent journal = harness.addToBattlefieldAndReturn(player1, new TarriansJournal());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears.getCard());
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(journal.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The front face discards the hand and transforms")
    void discardsHandAndTransforms() {
        Permanent journal = harness.addToBattlefieldAndReturn(player1, new TarriansJournal());
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 1, null, null);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passBothPriorities();

        assertThat(journal.isTransformed()).isTrue();
        assertThat(journal.getCard()).isInstanceOf(TheTombOfAclazotz.class);
    }

    @Test
    @DisplayName("The back face adds black mana")
    void backFaceAddsBlackMana() {
        addReadyTomb();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }

    @Test
    @DisplayName("The back face grants one finality counter and Vampire subtype to a graveyard creature cast")
    void graveyardCreatureEntersWithFinalityCounterAndVampireSubtype() {
        addReadyTomb();
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        prepareMainPhase();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        Permanent bears = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof GrizzlyBears)
                .findFirst().orElseThrow();
        assertThat(bears.getCounterCount(CounterType.FINALITY)).isEqualTo(1);
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.VAMPIRE);

        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The back face cannot grant casting permission for a noncreature card")
    void doesNotGrantPermissionForNoncreatureCard() {
        addReadyTomb();
        harness.setGraveyard(player1, List.of(new Forest()));
        prepareMainPhase();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void transformsDuringOpponentsEndStep() {
        Permanent journal = harness.addToBattlefieldAndReturn(player1, new TarriansJournal());
        Forest discarded = new Forest();
        harness.setHand(player1, List.of(discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(journal.isTapped()).isTrue();
        assertThat(journal.isTransformed()).isFalse();
        harness.passBothPriorities();
        assertThat(journal.isTransformed()).isTrue();
    }

    @Test
    void transformsWithEmptyHand() {
        Permanent journal = harness.addToBattlefieldAndReturn(player1, new TarriansJournal());
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        prepareMainPhase();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(journal.isTransformed()).isTrue();
        assertThat(journal.isTapped()).isTrue();
    }

    @Test
    void drawAbilityCannotSacrificeItselfLandOrOpponentsCreature() {
        harness.addToBattlefield(player1, new TarriansJournal());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        prepareMainPhase();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void drawAbilityCannotActivateDuringEndStep() {
        harness.addToBattlefield(player1, new TarriansJournal());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void sacrificesAnotherArtifactAsCostBeforeDrawing() {
        harness.addToBattlefield(player1, new TarriansJournal());
        Permanent blade = harness.addToBattlefieldAndReturn(player1, new TithingBlade());
        Forest drawn = new Forest();
        harness.setLibrary(player1, List.of(drawn));
        prepareMainPhase();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(blade);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(blade.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawn);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    void permissionSurvivesSourceLeavingAndAppliesToCreatureAddedLater() {
        Permanent tomb = addReadyTomb();
        prepareMainPhase();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(tomb);
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        Permanent bears = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(bears.getCounterCount(CounterType.FINALITY)).isEqualTo(1);
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).contains(CardSubtype.BEAR, CardSubtype.VAMPIRE);
        bears.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(bears.getCard());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears.getCard());
    }

    private Permanent addReadyTomb() {
        TarriansJournal front = new TarriansJournal();
        Permanent tomb = harness.addToBattlefieldAndReturn(player1, front);
        tomb.setCard(front.getBackFaceCard());
        tomb.setTransformed(true);
        tomb.setSummoningSick(false);
        return tomb;
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("The creature spell is a Vampire on the stack, but not once returned to hand and cast from there")
    void vampireSpellCastAgainFromHandIsNoVampire() {
        addReadyTomb();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));
        prepareMainPhase();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.castFromGraveyard(player1, 0);
        assertThat(gd.stack.getLast().getGrantedSubtypesOnEntry()).containsExactly(CardSubtype.VAMPIRE);
        harness.setHand(player2, List.of(new Unsubstantiate()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.ensurePriority(player2);
        harness.castAndResolveInstant(player2, 0, bears.getId());

        harness.ensurePriority(player1);
        harness.setHand(player1, List.of(bears));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent permanent = findPermanent(player1, "Grizzly Bears");
        assertThat(permanent.getCounterCount(CounterType.FINALITY)).isZero();
        assertThat(gqs.effectiveCreatureSubtypes(gd, permanent)).doesNotContain(CardSubtype.VAMPIRE);
    }
}
