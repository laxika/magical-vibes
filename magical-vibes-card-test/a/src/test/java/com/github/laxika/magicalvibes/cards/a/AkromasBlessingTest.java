package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GlorySeeker;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.s.SecludedSteppe;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardColor;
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

@CardUsed({AkromasBlessing.class, GlorySeeker.class, Pacifism.class, SecludedSteppe.class, Shock.class})
class AkromasBlessingTest extends BaseCardTest {

    @Test
    @DisplayName("All creatures you control gain protection from the chosen color until end of turn")
    void grantsProtectionToOwnCreaturesOnly() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        Permanent ownOtherCreature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new SecludedSteppe());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GlorySeeker());
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "RED");

        assertThat(PermanentGrants.protectionColorsOf(gd, ownCreature)).contains(CardColor.RED);
        assertThat(PermanentGrants.protectionColorsOf(gd, ownOtherCreature)).contains(CardColor.RED);
        assertThat(PermanentGrants.protectionColorsOf(gd, ownLand)).isEmpty();
        assertThat(PermanentGrants.protectionColorsOf(gd, opposingCreature)).doesNotContain(CardColor.RED);
    }

    @Test
    @DisplayName("Protection prevents a spell of the chosen color from targeting those creatures")
    void protectionStopsRedSpellTargeting() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");

        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection from red");
    }

    @Test
    @DisplayName("Protection wears off at end of turn")
    void protectionWearsOffAtEndOfTurn() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");

        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        assertThat(PermanentGrants.protectionColorsOf(gd, creature)).contains(CardColor.BLUE);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.protectionColorsOf(gd, creature)).doesNotContain(CardColor.BLUE);
    }

    @Test
    @DisplayName("Cycling {W} discards Akroma's Blessing and draws a card")
    void cyclingDrawsACard() {
        harness.setHand(player1, List.of(new AkromasBlessing()));
        harness.setLibrary(player1, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Akroma's Blessing");
        harness.assertInHand(player1, "Glory Seeker");
    }

    @Test
    @DisplayName("Cycling discards as a cost and does not grant protection")
    void cyclingDiscardsBeforeDrawingWithoutGrantingProtection() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        harness.setHand(player1, List.of(new AkromasBlessing()));
        harness.setLibrary(player1, List.of(new GlorySeeker()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateHandAbility(player1, 0, null);

        harness.assertInGraveyard(player1, "Akroma's Blessing");
        harness.assertNotInHand(player1, "Akroma's Blessing");
        harness.assertNotInHand(player1, "Glory Seeker");
        harness.passBothPriorities();

        harness.assertInHand(player1, "Glory Seeker");
        assertThat(PermanentGrants.protectionColorsOf(gd, creature)).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
    }

    @Test
    @DisplayName("Protection makes an already cast Shock's target illegal on resolution")
    void protectionStopsShockAlreadyOnStack() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, creature.getId());
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");

        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Glory Seeker");
        assertThat(creature.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Creatures entering after resolution do not gain protection")
    void laterCreaturesDoNotGainProtection() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WHITE");

        Permanent later = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());

        assertThat(PermanentGrants.protectionColorsOf(gd, original)).contains(CardColor.WHITE);
        assertThat(PermanentGrants.protectionColorsOf(gd, later)).isEmpty();
    }

    @Test
    @DisplayName("Choosing white puts a white Aura attached to your creature into its owner's graveyard")
    void protectionRemovesAttachedAuraOfChosenColor() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());
        harness.setHand(player2, List.of(new Pacifism()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castEnchantment(player2, 0, creature.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Pacifism");

        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WHITE");

        harness.assertOnBattlefield(player1, "Glory Seeker");
        harness.assertNotOnBattlefield(player2, "Pacifism");
        harness.assertInGraveyard(player2, "Pacifism");
    }

    @Test
    @DisplayName("With no creatures you control, the spell still resolves and grants nothing")
    void resolvesWithoutCreatures() {
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GlorySeeker());
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");

        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLACK");

        harness.assertInGraveyard(player1, "Akroma's Blessing");
        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.protectionColorsOf(gd, opposingCreature)).isEmpty();
    }

    @Test
    @DisplayName("Creatures entering before resolution gain protection")
    void recipientsAreDeterminedOnResolution() {
        harness.castFromHand(player1, new AkromasBlessing(), "{2}{W}");
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GlorySeeker());

        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        assertThat(PermanentGrants.protectionColorsOf(gd, creature)).contains(CardColor.GREEN);
    }
}
