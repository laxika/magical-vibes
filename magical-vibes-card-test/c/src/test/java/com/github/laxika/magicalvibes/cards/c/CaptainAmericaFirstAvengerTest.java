package com.github.laxika.magicalvibes.cards.c;

import java.util.List;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.f.FlowstoneCrusher;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LoxodonWarhammer;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CaptainAmericaFirstAvenger.class, FlowstoneCrusher.class, LeoninScimitar.class, LoxodonWarhammer.class})
class CaptainAmericaFirstAvengerTest extends BaseCardTest {

    @Test
    @DisplayName("Throw unattaches an Equipment and deals its mana value divided among targets")
    void throwDealsEquipmentManaValueDividedAmongTargets() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer());
        hammer.setAttachedTo(captain.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FlowstoneCrusher());
        int lifeBefore = gd.getLife(player2.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(target.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(target.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Throw lets the controller choose which attached Equipment to unattach")
    void throwChoosesAttachedEquipment() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        scimitar.setAttachedTo(captain.getId());
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer());
        hammer.setAttachedTo(captain.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FlowstoneCrusher());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null, Map.of(target.getId(), 3));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(scimitar.getId(), hammer.getId());
        harness.handlePermanentChosen(player1, hammer.getId());
        harness.passBothPriorities();

        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(scimitar.getAttachedTo()).isEqualTo(captain.getId());
        assertThat(target.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Catch attaches up to one target Equipment you control at beginning of combat")
    void catchAttachesTargetEquipmentAtBeginningOfCombat() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player1);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(scimitar.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(scimitar.getId()));
        harness.passBothPriorities();

        assertThat(scimitar.getAttachedTo()).isEqualTo(captain.getId());
    }

    @Test
    void throwCanDivideDamageAmongThreeTargets() {
        Permanent captain = harness.addToBattlefieldAndReturn(player1, new CaptainAmericaFirstAvenger());
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer());
        hammer.setAttachedTo(captain.getId());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new FlowstoneCrusher());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new FlowstoneCrusher());
        int lifeBefore = gd.getLife(player2.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(first.getId(), 1, second.getId(), 1, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(first.getMarkedDamage()).isEqualTo(1);
        assertThat(second.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, lifeBefore - 1);
    }

    @Test
    void throwCanUnattachOpponentsEquipment() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent hammer = harness.addToBattlefieldAndReturn(player2, new LoxodonWarhammer());
        hammer.setAttachedTo(captain.getId());
        int lifeBefore = gd.getLife(player2.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null, Map.of(player2.getId(), 3));
        harness.passBothPriorities();

        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(hammer);
        harness.assertLife(player2, lifeBefore - 3);
    }

    @Test
    void throwRequiresAttachedEquipment() {
        addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        harness.addToBattlefield(player1, new LoxodonWarhammer());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithDamageAssignments(
                player1, 0, 0, null, Map.of(player2.getId(), 3)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void throwRejectsDamageExceedingEquipmentManaValue() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer());
        hammer.setAttachedTo(captain.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithDamageAssignments(
                player1, 0, 0, null, Map.of(player2.getId(), 4)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(hammer.getAttachedTo()).isEqualTo(captain.getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void catchCanChooseNoEquipmentAndExcludesOpponentsEquipment() {
        addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());

        advanceToCombat(player1);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(own.getId()).doesNotContain(opposing.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(own.getAttachedTo()).isNull();
        assertThat(opposing.getAttachedTo()).isNull();
    }

    @Test
    void catchDoesNotTriggerDuringOpponentsCombat() {
        addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player2);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(scimitar.getAttachedTo()).isNull();
    }

    @Test
    void catchMovesEquipmentFromAnotherCreature() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent previousBearer = addCreatureReady(player1, new FlowstoneCrusher());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        scimitar.setAttachedTo(previousBearer.getId());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(scimitar.getId()));
        harness.passBothPriorities();

        assertThat(scimitar.getAttachedTo()).isEqualTo(captain.getId());
        assertThat(gqs.getEffectivePower(gd, previousBearer)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, captain)).isEqualTo(5);
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    @Test
    @CardUsed({CaptainAmericaFirstAvenger.class, BludgeonBrawl.class, MindStone.class})
    @DisplayName("Throw can unattach an artifact that Bludgeon Brawl made an Equipment")
    void throwUnattachesEquipmentByEffect() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        harness.addToBattlefield(player1, new BludgeonBrawl());
        Permanent stone = harness.addToBattlefieldAndReturn(player1, new MindStone());
        stone.setAttachedTo(captain.getId());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null, Map.of(player2.getId(), 2));
        harness.passBothPriorities();

        assertThat(stone.getAttachedTo()).isNull();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Throw activated with targets alone asks for the Equipment, then divides its mana value")
    void throwAsksForTheDivisionOnceTheEquipmentIsChosen() {
        Permanent captain = addCreatureReady(player1, new CaptainAmericaFirstAvenger());
        Permanent scimitar = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        scimitar.setAttachedTo(captain.getId());
        Permanent hammer = harness.addToBattlefieldAndReturn(player1, new LoxodonWarhammer());
        hammer.setAttachedTo(captain.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FlowstoneCrusher());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(target.getId(), player2.getId()));
        harness.handlePermanentChosen(player1, hammer.getId());
        assertThat(hammer.getAttachedTo()).isEqualTo(captain.getId());
        PendingInteraction.ColorChoice share = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(share.keys()).containsExactly("1", "2");
        harness.handleListChoice(player1, "1");
        harness.handleListChoice(player1, "2");
        harness.passBothPriorities();

        assertThat(hammer.getAttachedTo()).isNull();
        assertThat(target.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 18);
    }
}
