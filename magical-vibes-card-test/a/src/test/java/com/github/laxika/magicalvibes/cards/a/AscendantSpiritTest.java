package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.s.Snakeform;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredIsland;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AscendantSpirit.class, MaskwoodNexus.class, Snakeform.class, SnowCoveredIsland.class})
class AscendantSpiritTest extends BaseCardTest {

    private Permanent addSpirit() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return harness.addToBattlefieldAndReturn(player1, new AscendantSpirit());
    }

    private void addSnowMana(int amount) {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        pool.add(ManaColor.BLUE, amount, ManaProvenance.of(ManaSourceTrait.SNOW));
    }

    private void resetPriority() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Snow mana is required to activate the first ability")
    void requiresSnowMana() {
        addSpirit();
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana");
    }

    @Test
    @DisplayName("Abilities advance the Spirit through its forms")
    void advancesThroughForms() {
        Permanent spirit = addSpirit();

        addSnowMana(2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(3);
        assertThat(PermanentGrants.subtypesOf(gd, spirit)).contains(CardSubtype.WARRIOR);

        resetPriority();
        addSnowMana(3);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, spirit, com.github.laxika.magicalvibes.model.Keyword.FLYING)).isTrue();
        assertThat(spirit.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(PermanentGrants.subtypesOf(gd, spirit)).contains(CardSubtype.ANGEL);

        resetPriority();
        addSnowMana(8);
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        resetPriority();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(8);
    }

    @Test
    @DisplayName("Form abilities do nothing when their prerequisite subtype is missing")
    void prerequisiteSubtypesAreCheckedOnResolution() {
        Permanent spirit = addSpirit();

        addSnowMana(3);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(spirit.getCounterCount(CounterType.FLYING)).isZero();
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(1);

        resetPriority();
        addSnowMana(4);
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Repeated final activations create repeated draw triggers")
    void repeatedFinalActivationsStackDrawTriggers() {
        Permanent spirit = addSpirit();
        spirit.setSummoningSick(false);

        addSnowMana(2 + 3 + 8);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        resetPriority();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        resetPriority();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        resetPriority();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.setLibrary(player1, List.of(new AscendantSpirit(), new AscendantSpirit()));
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        spirit.setAttacking(true);
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handSizeBefore + 2);
    }

    @Test
    @DisplayName("Returning to the Warrior form prevents further final upgrades")
    void firstAbilityRemovesAngelType() {
        Permanent spirit = addSpirit();
        addSnowMana(11);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        resetPriority();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        resetPriority();
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(3);
        assertThat(spirit.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.hasEffectiveSubtype(gd, spirit, CardSubtype.WARRIOR)).isTrue();
        resetPriority();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasEffectiveSubtype(gd, spirit, CardSubtype.ANGEL)).isFalse();
    }

    @Test
    @DisplayName("Maskwood Nexus supplies the Warrior prerequisite for the second ability")
    void secondAbilityRecognizesContinuousCreatureTypes() {
        Permanent spirit = addSpirit();
        harness.addToBattlefield(player1, new MaskwoodNexus());
        assertThat(gqs.hasEffectiveSubtype(gd, spirit, CardSubtype.WARRIOR)).isTrue();
        addSnowMana(3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(spirit.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(4);
    }

    @Test
    @DisplayName("Maskwood Nexus supplies the Angel prerequisite for the final ability")
    void finalAbilityRecognizesContinuousCreatureTypes() {
        Permanent spirit = addSpirit();
        harness.addToBattlefield(player1, new MaskwoodNexus());
        assertThat(gqs.hasEffectiveSubtype(gd, spirit, CardSubtype.ANGEL)).isTrue();
        addSnowMana(4);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(3);
    }

    @Test
    @DisplayName("Mana from snow lands pays for the first ability, which makes it exactly a Spirit Warrior")
    void snowLandsPayForFirstAbility() {
        Permanent spirit = addSpirit();
        harness.addToBattlefield(player1, new SnowCoveredIsland());
        harness.addToBattlefield(player1, new SnowCoveredIsland());
        harness.tapPermanent(player1, 1);
        harness.tapPermanent(player1, 2);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.effectiveCreatureSubtypes(gd, spirit))
                .containsExactlyInAnyOrder(CardSubtype.SPIRIT, CardSubtype.WARRIOR);
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(3);
    }

    @Test
    @DisplayName("The first ability overwrites the creature types given by an earlier Maskwood Nexus")
    void firstAbilityOverwritesEarlierMaskwoodNexus() {
        Permanent spirit = addSpirit();
        harness.addToBattlefield(player1, new MaskwoodNexus());
        addSnowMana(6);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.effectiveCreatureSubtypes(gd, spirit))
                .containsExactlyInAnyOrder(CardSubtype.SPIRIT, CardSubtype.WARRIOR);

        resetPriority();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        assertThat(spirit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Abilities resolving after Snakeform still give every form, and the changes outlast the turn")
    void abilitiesResolveAfterSnakeformAndLastIndefinitely() {
        Permanent spirit = addSpirit();
        harness.setHand(player1, List.of(new Snakeform()));
        harness.setLibrary(player1, List.of(new AscendantSpirit()));
        addSnowMana(2 + 3 + 4 + 3);
        harness.activateAbility(player1, 0, 2, null, null);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.castInstant(player1, 0, spirit.getId());

        resolveAllTriggers();
        assertAngelFormWithTwoCounters(spirit);

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        assertAngelFormWithTwoCounters(spirit);
    }

    private void assertAngelFormWithTwoCounters(Permanent spirit) {
        assertThat(gqs.effectiveCreatureSubtypes(gd, spirit))
                .containsExactlyInAnyOrder(CardSubtype.SPIRIT, CardSubtype.WARRIOR, CardSubtype.ANGEL);
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, spirit, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("A Warrior form gained in response satisfies the second ability at resolution")
    void prerequisiteGainedInResponse() {
        Permanent spirit = addSpirit();
        addSnowMana(5);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.activateAbility(player1, 0, 0, null, null);
        resolveAllTriggers();

        assertThat(spirit.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(4);
    }
}
