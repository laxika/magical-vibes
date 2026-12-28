package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.a.AnnieJoinsUp;
import com.github.laxika.magicalvibes.cards.b.BlackKnight;
import com.github.laxika.magicalvibes.cards.e.ElaborateFirecannon;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MonkGyatso.class, BlackKnight.class, GrizzlyBears.class, Shock.class, ElaborateFirecannon.class, MishrasFactory.class,
        AnnieJoinsUp.class})
class MonkGyatsoTest extends BaseCardTest {

    @Test
    @DisplayName("Airbends that creature without targeting it, so protection from white doesn't stop it")
    void airbendsThatCreatureWithoutTargetingIt() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent knight = harness.addToBattlefieldAndReturn(player1, new BlackKnight());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, knight.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(knight.getOriginalCard().getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, knight.getOriginalCard().getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("May airbend another creature you control targeted by your spell")
    void mayAirbendAnotherCreatureTargetedByOwnSpell() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, target.getOriginalCard().getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Annie Joins Up makes the legendary Monk's becomes-the-target ability trigger an additional time")
    void annieJoinsUpDoublesTheBecomesTheTargetAbility() {
        harness.addToBattlefield(player1, new AnnieJoinsUp());
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());

        // Shock and two Monk Gyatso abilities (CR 603.3).
        assertThat(gd.stack).hasSize(3);
        assertThat(gd.stack.subList(1, 3))
                .allSatisfy(entry -> assertThat(entry.getCard().getName()).isEqualTo("Monk Gyatso"));
    }

    @Test
    @DisplayName("May airbend another creature targeted by an activated ability")
    void mayAirbendAnotherCreatureTargetedByAbility() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new ElaborateFirecannon());
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.activateAbility(player2, 0, null, target.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Does not trigger when Monk Gyatso itself becomes the target")
    void doesNotTriggerForItself() {
        Permanent monk = harness.addToBattlefieldAndReturn(player1, new MonkGyatso());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, monk.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining the may ability leaves the targeted creature on the battlefield")
    void decliningLeavesTargetOnBattlefield() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(target.getId()));
    }

    @Test
    @DisplayName("Triggers for an animated land that is currently a creature")
    void airbendsAnimatedLand() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent factory = harness.addToBattlefieldAndReturn(player1, new MishrasFactory());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, factory)).isTrue();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, factory.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.findExiledCard(factory.getOriginalCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Does not trigger for a creature controlled by an opponent")
    void doesNotTriggerForOpponentsCreature() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The owner can recast an airbent creature for two generic mana")
    void ownerRecastsAirbentCreatureForGenericMana() {
        harness.addToBattlefield(player1, new MonkGyatso());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFromExile(player1, target.getOriginalCard().getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }
}
