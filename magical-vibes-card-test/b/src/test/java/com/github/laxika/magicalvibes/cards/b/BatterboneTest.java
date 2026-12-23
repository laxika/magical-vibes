package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.j.JadeAvenger;
import com.github.laxika.magicalvibes.cards.c.ChatterfangSquirrelGeneral;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Batterbone.class, BreakTies.class, JadeAvenger.class, ChatterfangSquirrelGeneral.class,
        ParallelLives.class})
class BatterboneTest extends BaseCardTest {

    @Test
    @DisplayName("Living weapon creates a Phyrexian Germ and attaches Batterbone to it")
    void livingWeaponCreatesAndAttachesGerm() {
        harness.setHand(player1, List.of(new Batterbone()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        Permanent batterbone = findPermanent(player1, "Batterbone");
        Permanent germ = findPermanent(player1, "Phyrexian Germ");

        assertThat(batterbone.getAttachedTo()).isEqualTo(germ.getId());
    }

    @Test
    @DisplayName("Equipped creature gets +1/+1, vigilance and lifelink")
    void equippedCreatureGetsBoostAndKeywords() {
        Permanent creature = addCreatureReady(player1, new JadeAvenger());
        Permanent batterbone = harness.addToBattlefieldAndReturn(player1, new Batterbone());
        batterbone.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("Equip moves Batterbone and its bonuses to another creature")
    void equipAbilityMovesBatterboneToAnotherCreature() {
        Permanent firstCreature = addCreatureReady(player1, new JadeAvenger());
        Permanent secondCreature = addCreatureReady(player1, new JadeAvenger());
        Permanent batterbone = harness.addToBattlefieldAndReturn(player1, new Batterbone());
        batterbone.setAttachedTo(firstCreature.getId());
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.activateAbility(player1, 2, null, secondCreature.getId());
        harness.passBothPriorities();

        assertThat(batterbone.getAttachedTo()).isEqualTo(secondCreature.getId());
        assertThat(gqs.getEffectivePower(gd, firstCreature)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, secondCreature)).isEqualTo(3);
    }

    @Test
    @DisplayName("The Germ attacks without tapping and its combat damage gains life")
    void germAttacksWithoutTappingAndGainsLifeFromCombatDamage() {
        harness.setHand(player1, List.of(new Batterbone()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();
        Permanent germ = findPermanent(player1, "Phyrexian Germ");
        germ.setSummoningSick(false);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(germ)));
        resolveCombat();

        assertThat(germ.isTapped()).isFalse();
        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("The Germ dies when Batterbone is moved to another creature")
    void movingEquipmentAwayFromGermCausesItToDie() {
        Permanent creature = addCreatureReady(player1, new JadeAvenger());
        harness.setHand(player1, List.of(new Batterbone()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();
        Permanent batterbone = findPermanent(player1, "Batterbone");
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.activateAbility(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(batterbone), null, creature.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Phyrexian Germ");
        assertThat(batterbone.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Living weapon attaches to the Germ without offering the Squirrel Chatterfang adds")
    void livingWeaponAttachesToTheGermNotTheAddedSquirrel() {
        harness.addToBattlefield(player1, new ChatterfangSquirrelGeneral());
        harness.setHand(player1, List.of(new Batterbone()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        Permanent germ = findPermanent(player1, "Phyrexian Germ");

        assertThat(findPermanent(player1, "Batterbone").getAttachedTo()).isEqualTo(germ.getId());
        assertThat(gqs.getEffectiveToughness(gd, germ)).isEqualTo(1);
        assertThat(countPermanents(player1, "Squirrel")).isEqualTo(1);
    }

    @Test
    @DisplayName("With a token doubler, only the Germ chosen for Batterbone survives")
    void onlyTheChosenDoubledGermSurvives() {
        harness.addToBattlefield(player1, new ParallelLives());
        harness.setHand(player1, List.of(new Batterbone()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        List<Permanent> germs = List.copyOf(findPermanents(player1, "Phyrexian Germ"));
        assertThat(germs).hasSize(2);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds())
                .containsExactlyInAnyOrder(germs.get(0).getId(), germs.get(1).getId());

        harness.handlePermanentChosen(player1, germs.get(1).getId());
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Batterbone").getAttachedTo()).isEqualTo(germs.get(1).getId());
        assertThat(findPermanents(player1, "Phyrexian Germ"))
                .extracting(Permanent::getId)
                .containsExactly(germs.get(1).getId());
    }

    @Test
    @DisplayName("The Germ dies at once when Batterbone is destroyed before living weapon resolves")
    void germDiesWhenBatterboneIsDestroyedInResponse() {
        harness.setHand(player1, List.of(new Batterbone()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new BreakTies()));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.castModalInstant(player2, 0, 0, List.of(findPermanent(player1, "Batterbone").getId()));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Batterbone");
        harness.assertNotOnBattlefield(player1, "Phyrexian Germ");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Equip can't target an opponent's creature")
    void equipCannotTargetOpponentsCreature() {
        Permanent batterbone = harness.addToBattlefieldAndReturn(player1, new Batterbone());
        Permanent creature = addCreatureReady(player2, new JadeAvenger());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(batterbone.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equip can't be activated during combat")
    void equipCannotBeActivatedDuringCombat() {
        harness.addToBattlefield(player1, new Batterbone());
        Permanent creature = addCreatureReady(player1, new JadeAvenger());
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }

    @Test
    @DisplayName("Equip can't be activated with only four mana")
    void equipCannotBeActivatedWithFourMana() {
        harness.addToBattlefield(player1, new Batterbone());
        Permanent creature = addCreatureReady(player1, new JadeAvenger());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
    }
}
