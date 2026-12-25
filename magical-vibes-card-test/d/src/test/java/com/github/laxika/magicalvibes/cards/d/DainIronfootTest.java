package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.s.SilverKnight;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({SilverKnight.class, DainIronfoot.class, GrizzlyBears.class, LeoninScimitar.class, ParallelLives.class})
class DainIronfootTest extends BaseCardTest {

    @Test
    @DisplayName("ETB creates an Axe and attaches it to a creature you control")
    void entersCreatesAndAttachesAxe() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DainIronfoot()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        Permanent dain = findPermanent(player1, "Dáin Ironfoot");
        assertThat(choice.validIds()).containsExactlyInAnyOrder(
                bears.getId(), dain.getId());

        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        Permanent axe = findPermanent(player1, "Axe");
        assertThat(axe.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("With two Axes created, each has its own reflexive ability and its own target")
    void eachCreatedAxeIsAttachedByItsOwnAbility() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.setHand(player1, List.of(new DainIronfoot()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent dain = findPermanent(player1, "Dáin Ironfoot");
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handlePermanentChosen(player1, dain.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Axe")).hasSize(2)
                .extracting(Permanent::getAttachedTo)
                .containsExactlyInAnyOrder(bears.getId(), dain.getId());
    }

    @Test
    @DisplayName("The Axe stays unattached if the target creature changes control before the ability resolves")
    void axeDoesNotAttachToCreatureAnOpponentNowControls() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DainIronfoot()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        gd.playerBattlefields.get(player1.getId()).remove(bears);
        gd.playerBattlefields.get(player2.getId()).add(bears);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Axe").getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("ETB target selection excludes creatures an opponent controls")
    void onlyOwnCreaturesAreLegalAttachmentTargets() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DainIronfoot()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        Permanent dain = findPermanent(player1, "Dáin Ironfoot");
        assertThat(choice.validIds())
                .containsExactly(dain.getId())
                .doesNotContain(harness.getPermanentId(player2, "Grizzly Bears"));
    }

    @Test
    @DisplayName("Attacking equipped creatures gain double strike until end of turn")
    void attackingEquippedCreaturesGainDoubleStrike() {
        Permanent dain = addCreatureReady(player1, new DainIronfoot());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent dainEquipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent bearsEquipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        dainEquipment.setAttachedTo(dain.getId());
        bearsEquipment.setAttachedTo(bears.getId());

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, dain, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, dain, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Unequipped attackers and equipped nonattackers do not gain double strike")
    void onlyEquippedAttackersGainDoubleStrike() {
        Permanent dain = addCreatureReady(player1, new DainIronfoot());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonattacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        equipment.setAttachedTo(nonattacker.getId());

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, dain, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, nonattacker, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Equipment is checked at resolution and removing it afterward does not remove double strike")
    void equipmentIsCheckedAtResolution() {
        Permanent dain = addCreatureReady(player1, new DainIronfoot());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        equipment.setAttachedTo(dain.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(List.of(0, 1)));
        equipment.setAttachedTo(bears.getId());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, this::resolveAllTriggers);

        assertThat(gqs.hasKeyword(gd, dain, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isTrue();
        equipment.setAttachedTo(null);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("The created Axe can be reequipped for two mana and grants only one power")
    void createdAxeCanBeReequipped() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent dain = harness.enterBattlefieldAndReturn(player1, new DainIronfoot());
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, dain.getId());
        resolveAllTriggers();

        Permanent axe = findPermanent(player1, "Axe");
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int axeIndex = gd.playerBattlefields.get(player1.getId()).indexOf(axe);
        harness.activateAbility(player1, axeIndex, null, bears.getId());
        resolveAllTriggers();

        assertThat(axe.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, dain)).isEqualTo(1);
    }

    @Test
    @DisplayName("The attachment ability is the red Dáin's, not the colorless Axe's: it can't target a creature with protection from red")
    void attachmentCannotTargetCreatureWithProtectionFromRed() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent knight = addCreatureReady(player1, new SilverKnight());
        harness.enterBattlefieldAndReturn(player1, new DainIronfoot());
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(bears.getId()).doesNotContain(knight.getId());
    }
}
