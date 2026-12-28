package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DwarvenTrader;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.r.Roterothopter;
import com.github.laxika.magicalvibes.cards.n.NyxbornRollicker;
import com.github.laxika.magicalvibes.cards.w.WinterSky;
import com.github.laxika.magicalvibes.cards.z.ZoeticCavern;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AetherStorm.class, DwarvenTrader.class, NyxbornRollicker.class, Roterothopter.class, WinterSky.class,
        ZoeticCavern.class})
class AetherStormTest extends BaseCardTest {
    @Test
    @DisplayName("Controller cannot cast creature spells while Aether Storm is on the battlefield")
    void controllerCannotCastCreatureSpells() {
        harness.addToBattlefield(player1, new AetherStorm());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromHand(player1, new DwarvenTrader(), "{R}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Opponent also cannot cast creature spells (symmetric restriction)")
    void opponentAlsoCannotCastCreatureSpells() {
        harness.addToBattlefield(player1, new AetherStorm());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromHand(player2, new DwarvenTrader(), "{R}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Noncreature spells can still be cast")
    void noncreatureSpellsStillCastable() {
        harness.addToBattlefield(player1, new AetherStorm());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new WinterSky(), "{R}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
    }

    @Test
    @DisplayName("Artifact creature spells are also prohibited")
    void artifactCreatureSpellsCannotBeCast() {
        harness.addToBattlefield(player1, new AetherStorm());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromHand(player1, new Roterothopter(), "{1}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Losing Aether Storm's abilities removes its creature-spell restriction")
    void losingAllAbilitiesRemovesRestriction() {
        Permanent storm = harness.addToBattlefieldAndReturn(player1, new AetherStorm());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, storm);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new DwarvenTrader(), "{R}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }
    @Test
    @DisplayName("Controller pays 4 life to destroy Aether Storm")
    void controllerPaysLifeToDestroy() {
        harness.addToBattlefield(player1, new AetherStorm());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 16);
        harness.assertNotOnBattlefield(player1, "Aether Storm");
        harness.assertInGraveyard(player1, "Aether Storm");
    }

    @Test
    @DisplayName("The ability cannot be activated without 4 life")
    void cannotActivateWithoutEnoughLife() {
        harness.addToBattlefield(player1, new AetherStorm());
        harness.setLife(player1, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough life");

        harness.assertLife(player1, 3);
        harness.assertOnBattlefield(player1, "Aether Storm");
    }

    @Test
    @DisplayName("The destruction cannot be regenerated")
    void destructionCannotBeRegenerated() {
        Permanent storm = harness.addToBattlefieldAndReturn(player1, new AetherStorm());
        WaitingEffects.addRegenerationShields(gd, storm.getId(), 1);
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aether Storm");
        harness.assertInGraveyard(player1, "Aether Storm");
    }

    @Test
    @DisplayName("Destroying Aether Storm restores the ability to cast creature spells")
    void destroyingRestoresCreatureCasting() {
        harness.addToBattlefield(player1, new AetherStorm());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new DwarvenTrader(), "{R}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }
    @Test
    @DisplayName("An opponent may activate the ability, paying 4 life from their own total")
    void opponentMayActivate() {
        harness.addToBattlefield(player1, new AetherStorm());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        harness.assertLife(player1, 20);
        harness.assertNotOnBattlefield(player1, "Aether Storm");
    }

    @Test
    @DisplayName("Paying life does not remove the restriction before the ability resolves")
    void restrictionRemainsUntilDestructionResolves() {
        harness.addToBattlefield(player1, new AetherStorm());
        harness.setLife(player1, 20);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateAbility(player1, 0, null, null);

        harness.assertLife(player1, 16);
        harness.assertOnBattlefield(player1, "Aether Storm");
        assertThat(gd.stack).hasSize(1);
        assertThatThrownBy(() -> harness.castFromHand(player1, new DwarvenTrader(), "{R}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Aether Storm");
        harness.castFromHand(player1, new DwarvenTrader(), "{R}");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Destroying one Aether Storm leaves another copy's restriction active")
    void anotherStormContinuesToPreventCreatureCasting() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AetherStorm());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AetherStorm());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(first).contains(second);
        harness.assertLife(player1, 16);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        assertThatThrownBy(() -> harness.castFromHand(player1, new DwarvenTrader(), "{R}"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("A creature card with bestow can be cast bestowed but not as a creature spell")
    void creatureCardCanBeCastBestowed() {
        harness.addToBattlefield(player1, new AetherStorm());
        Permanent host = harness.addToBattlefieldAndReturn(player1, new DwarvenTrader());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new NyxbornRollicker()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castWithAlternateCost(player1, 0, host.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Nyxborn Rollicker").getAttachedTo()).isEqualTo(host.getId());
        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(2);
    }

    @Test
    @DisplayName("A land card with morph cannot be cast face down as a creature spell")
    void noncreatureCardCannotBeCastFaceDown() {
        harness.addToBattlefield(player1, new AetherStorm());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new ZoeticCavern()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreatureWithMorph(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Zoetic Cavern");
    }

    @Test
    @DisplayName("Aether Storm does not prevent creatures' activated abilities")
    void creatureActivatedAbilitiesRemainUsable() {
        harness.addToBattlefield(player1, new AetherStorm());
        Permanent thopter = harness.addToBattlefieldAndReturn(player1, new Roterothopter());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, thopter)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Aether Storm");
    }
}
