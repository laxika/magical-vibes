package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Colossapede;
import com.github.laxika.magicalvibes.cards.e.EdificeOfAuthority;
import com.github.laxika.magicalvibes.cards.f.FinalReward;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AhnCropChampion.class, Colossapede.class, EdificeOfAuthority.class, FinalReward.class})
class AhnCropChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking offers the exert may prompt")
    void attackTriggersExertPrompt() {
        addCreatureReady(player1, new AhnCropChampion());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Exerting untaps other creatures and keeps the Champion exerted")
    void exertUntapsOthers() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        Permanent otherCreature = addCreatureReady(player1, new Colossapede());
        otherCreature.tap();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(otherCreature.isTapped()).isFalse();
        assertThat(champion.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, champion.getId())).isGreaterThan(0);
    }

    @Test
    @DisplayName("Declining exert leaves other creatures tapped")
    void decliningExertDoesNothing() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        Permanent otherCreature = addCreatureReady(player1, new Colossapede());
        otherCreature.tap();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(otherCreature.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, champion.getId())).isZero();
    }

    @Test
    @DisplayName("Exert is paid before the untap trigger resolves")
    void exertPreventsUntapBeforeTriggerResolution() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        Permanent other = addCreatureReady(player1, new Colossapede());
        other.tap();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMayAbilityChosen(player1, true);
        });

        assertThat(other.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, champion.getId())).isGreaterThan(0);
    }

    @Test
    @DisplayName("Exert skips only the next untap step of the attacking player")
    void exertSkipsOneUntapStep() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.performUntapStep(player2);
        assertThat(champion.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(champion.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(champion.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Exert untaps fellow attackers but not opposing creatures")
    void exertUntapsOtherAttackerOnlyOnControllersBattlefield() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        Permanent other = addCreatureReady(player1, new Colossapede());
        Permanent opponent = addCreatureReady(player2, new Colossapede());
        opponent.tap();

        declareAttackers(List.of(0, 1));
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(champion.isTapped()).isTrue();
        assertThat(other.isTapped()).isFalse();
        assertThat(opponent.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Changing control after exert does not freeze the new controller's untap step")
    void exertDoesNotPreventNewControllersUntap() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        gd.playerBattlefields.get(player1.getId()).remove(champion);
        gd.playerBattlefields.get(player2.getId()).add(champion);
        harness.performUntapStep(player2);

        assertThat(champion.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Exert doesn't untap a noncreature permanent you control")
    void exertDoesNotUntapNoncreaturePermanents() {
        addCreatureReady(player1, new AhnCropChampion());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new EdificeOfAuthority());
        artifact.tap();

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(artifact.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Two exerted Champions untap each other and both stay attacking")
    void twoExertedChampionsUntapEachOther() {
        Permanent first = addCreatureReady(player1, new AhnCropChampion());
        Permanent second = addCreatureReady(player1, new AhnCropChampion());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            harness.handleMayAbilityChosen(player1, true);
            harness.handleMayAbilityChosen(player1, true);
            assertThat(gd.stack).hasSize(2);
            resolveAllTriggers();
        });

        assertThat(first.isTapped()).isFalse();
        assertThat(second.isTapped()).isFalse();
        assertThat(first.isAttacking()).isTrue();
        assertThat(second.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Exert expires during the next untap step even if the Champion is already untapped")
    void exertExpiresWhileChampionIsUntapped() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        champion.untap();

        harness.performUntapStep(player1);
        champion.tap();
        harness.performUntapStep(player1);

        assertThat(champion.isTapped()).isFalse();
    }

    @Test
    @CardUsed({AhnCropChampion.class, Colossapede.class, FinalReward.class})
    @DisplayName("Other creatures still untap if the Champion is exiled in response to the trigger")
    void untapsOthersAfterChampionLeaves() {
        Permanent champion = addCreatureReady(player1, new AhnCropChampion());
        Permanent other = addCreatureReady(player1, new Colossapede());
        other.tap();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMayAbilityChosen(player1, true);
            harness.setHand(player2, List.of(new FinalReward()));
            harness.addMana(player2, ManaColor.BLACK, 1);
            harness.addMana(player2, ManaColor.COLORLESS, 4);
            harness.castInstant(player2, 0, champion.getId());
            resolveAllTriggers();
        });

        harness.assertNotOnBattlefield(player1, "Ahn-Crop Champion");
        assertThat(other.isTapped()).isFalse();
    }
}
