package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AccordersShield;
import com.github.laxika.magicalvibes.cards.l.LiquimetalCoating;
import com.github.laxika.magicalvibes.cards.m.MarthaJones;
import com.github.laxika.magicalvibes.cards.s.SarahJaneSmith;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.cards.t.TheFourthDoctor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FugitiveOfTheJudoon.class, AccordersShield.class, MarthaJones.class,
        SarahJaneSmith.class, TheFourthDoctor.class, SwordsToPlowshares.class, LiquimetalCoating.class})
class FugitiveOfTheJudoonTest extends BaseCardTest {

    @Test
    @DisplayName("The Human that is the only artifact can't be chosen as the Human")
    void humanThatIsTheOnlyArtifactIsLeftForTheArtifactChoice() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent otherHuman = harness.addToBattlefieldAndReturn(player1, new MarthaJones());
        harness.addToBattlefield(player2, new LiquimetalCoating());
        harness.setLibrary(player1, List.of(new TheFourthDoctor()));

        advanceToNextChapter();
        harness.activateAbility(player2, 0, 0, null, human.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.exiledCards).extracting(exiled -> exiled.card().getId())
                .contains(human.getCard().getId(), otherHuman.getCard().getId());
    }

    @Test
    @DisplayName("Chapters I and II create the Human and Alien Rhino tokens, then a Clue")
    void chaptersOneAndTwoCreateThePrintedTokens() {
        addSagaWithLore(0);

        advanceToNextChapter();
        harness.passBothPriorities();

        Permanent humanToken = findPermanents(player1, "Human").getFirst();
        Permanent rhinoToken = findPermanents(player1, "Alien Rhino").getFirst();
        assertThat(humanToken.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, humanToken)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, humanToken)).isEqualTo(1);
        assertThat(gqs.hasEffectiveSubtype(gd, humanToken, CardSubtype.HUMAN)).isTrue();
        assertThat(gqs.getEffectivePower(gd, rhinoToken)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, rhinoToken)).isEqualTo(4);
        assertThat(gqs.getEffectiveCardTypes(gd, rhinoToken)).containsExactly(CardType.CREATURE);
        assertThat(gqs.hasEffectiveSubtype(gd, rhinoToken, CardSubtype.ALIEN)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, rhinoToken, CardSubtype.RHINO)).isTrue();

        advanceToNextChapter();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Clue")).hasSize(1);
    }

    @Test
    @DisplayName("Chapter III exiles the chosen Human and artifact, then puts a Doctor from the library onto the battlefield")
    void chapterThreeExilesChosenHumanAndArtifactThenFindsADoctor() {
        Permanent saga = addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent secondHuman = harness.addToBattlefieldAndReturn(player1, new MarthaJones());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        Permanent secondArtifact = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        TheFourthDoctor doctor = new TheFourthDoctor();
        harness.setLibrary(player1, List.of(doctor));

        advanceToNextChapter();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(firstChoice.validIds()).contains(human.getId(), secondHuman.getId());
        harness.handlePermanentChosen(player1, human.getId());

        PendingInteraction.PermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondChoice.validIds()).contains(artifact.getId(), secondArtifact.getId());
        harness.handlePermanentChosen(player1, artifact.getId());

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(doctor);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.exiledCards).extracting(exiled -> exiled.card().getId())
                .contains(human.getCard().getId(), artifact.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(doctor.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getId().equals(saga.getId()));
    }

    @Test
    @DisplayName("Chapter III may be declined, exiling nothing")
    void chapterThreeMayBeDeclined() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AccordersShield());

        advanceToNextChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(human, artifact);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("The Human token's ward counters an opponent's spell whose controller doesn't pay")
    void humanWardCountersAnOpponentsSpellWhenPaymentIsDeclined() {
        Permanent human = createChapterOneHuman();
        harness.setHand(player2, List.of(new SwordsToPlowshares()));
        harness.addMana(player2, ManaColor.WHITE, 3);

        harness.castInstant(player2, 0, human.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Swords to Plowshares");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(human);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Paying {2} for the Human token's ward lets the spell resolve")
    void payingTwoManaForHumanWardAllowsTheSpellToResolve() {
        Permanent human = createChapterOneHuman();
        harness.setHand(player2, List.of(new SwordsToPlowshares()));
        harness.addMana(player2, ManaColor.WHITE, 3);

        harness.castInstant(player2, 0, human.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(human);
        harness.assertLife(player1, 21);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The Human token's ward doesn't trigger for its controller's own spell")
    void humanWardDoesNotTriggerForItsControllersSpell() {
        Permanent human = createChapterOneHuman();
        harness.setHand(player1, List.of(new SwordsToPlowshares()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, human.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(human);
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Chapter III can't exile an opponent's artifact, so nothing is exiled")
    void chapterThreeCannotUseAnOpponentsArtifact() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new AccordersShield());
        TheFourthDoctor doctor = new TheFourthDoctor();
        harness.setLibrary(player1, List.of(doctor));

        advanceToNextChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(human);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(artifact);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(doctor);
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("Chapter III still exiles both permanents when no Doctor can be found")
    void chapterThreeStillExilesBothPermanentsWhenNoDoctorCanBeFound() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        MarthaJones nonDoctor = new MarthaJones();
        harness.setLibrary(player1, List.of(nonDoctor));

        advanceToNextChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(human, artifact);
        assertThat(gd.exiledCards).extracting(exiled -> exiled.card().getId())
                .contains(human.getCard().getId(), artifact.getCard().getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonDoctor);
    }

    @Test
    @DisplayName("A Human that is also an artifact is exiled as the Human beside another artifact")
    void chapterThreeMustExileDistinctHumanAndArtifactPermanents() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AccordersShield());
        harness.addToBattlefield(player2, new LiquimetalCoating());
        TheFourthDoctor doctor = new TheFourthDoctor();
        harness.setLibrary(player1, List.of(doctor));

        advanceToNextChapter();
        harness.activateAbility(player2, 0, 0, null, human.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.exiledCards).extracting(exiled -> exiled.card().getId())
                .contains(human.getCard().getId(), artifact.getCard().getId());
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(doctor.getId()));
    }
    @Test
    @DisplayName("A lone Human that is also the only artifact can't be both, so nothing is exiled and no Doctor is found")
    void loneHumanArtifactCannotPayForBoth() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        harness.addToBattlefield(player2, new LiquimetalCoating());
        TheFourthDoctor doctor = new TheFourthDoctor();
        harness.setLibrary(player1, List.of(doctor));

        advanceToNextChapter();
        harness.activateAbility(player2, 0, 0, null, human.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(human);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(doctor);
    }

    @Test
    @DisplayName("A Human with no artifact to go with it isn't exiled on its own")
    void humanWithoutAnArtifactIsNotExiled() {
        addSagaWithLore(2);
        Permanent human = harness.addToBattlefieldAndReturn(player1, new SarahJaneSmith());
        Permanent otherHuman = harness.addToBattlefieldAndReturn(player1, new MarthaJones());

        advanceToNextChapter();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(human, otherHuman);
        assertThat(gd.exiledCards).isEmpty();
    }

    private Permanent createChapterOneHuman() {
        addSagaWithLore(0);
        advanceToNextChapter();
        harness.passBothPriorities();
        return findPermanents(player1, "Human").getFirst();
    }
    private Permanent addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new FugitiveOfTheJudoon());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.passBothPriorities();
    }
}
