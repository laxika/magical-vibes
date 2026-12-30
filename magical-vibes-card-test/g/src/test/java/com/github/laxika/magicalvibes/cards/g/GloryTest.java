package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.n.NantukoMonastery;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({GiantWarthog.class, Glory.class, NantukoMonastery.class, SuntailHawk.class})
class GloryTest extends BaseCardTest {

    @Test
    @DisplayName("The ability can only be activated while Glory is in a graveyard")
    void abilityIsOnlyAvailableFromGraveyard() {
        addCreatureReady(player1, new Glory());
        prepareAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The graveyard ability requires its full mana cost")
    void abilityRequiresFullManaCost() {
        harness.setGraveyard(player1, List.of(new Glory()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Grants your creatures protection from the chosen color")
    void grantsOwnCreaturesProtectionFromChosenColor() {
        Permanent ownCreature = addCreatureReady(player1, new GiantWarthog());
        Permanent opposingCreature = addCreatureReady(player2, new GiantWarthog());
        harness.setGraveyard(player1, List.of(new Glory()));
        prepareAbilityMana();

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, opposingCreature, CardColor.RED)).isFalse();
        harness.assertInGraveyard(player1, "Glory");
    }

    @Test
    @DisplayName("Protection granted by Glory expires at end of turn")
    void protectionExpiresAtEndOfTurn() {
        Permanent ownCreature = addCreatureReady(player1, new GiantWarthog());
        harness.setGraveyard(player1, List.of(new Glory()));
        prepareAbilityMana();

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.BLUE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.BLUE)).isFalse();
    }

    private void prepareAbilityMana() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("Glory has flying")
    void hasFlying() {
        Permanent glory = addCreatureReady(player1, new Glory());

        assertThat(gqs.hasKeyword(gd, glory, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Does not grant protection to noncreatures you control")
    void doesNotGrantProtectionToNoncreatures() {
        Permanent ownCreature = addCreatureReady(player1, new SuntailHawk());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new NantukoMonastery());
        harness.setGraveyard(player1, List.of(new Glory()));
        prepareAbilityMana();

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownLand, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("Can be activated during an opponent's turn")
    void canBeActivatedDuringOpponentsTurn() {
        Permanent ownCreature = addCreatureReady(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new Glory()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.GREEN)).isTrue();
    }

    @Test
    @DisplayName("Creatures entering before resolution gain protection, but later arrivals do not")
    void affectsCreaturesPresentAtResolution() {
        harness.setGraveyard(player1, List.of(new Glory()));
        prepareAbilityMana();

        harness.activateGraveyardAbility(player1, 0);
        Permanent beforeResolution = addCreatureReady(player1, new SuntailHawk());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLACK");
        Permanent afterResolution = addCreatureReady(player1, new SuntailHawk());

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, beforeResolution, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, afterResolution, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Repeated activations grant protection from multiple colors")
    void repeatedActivationsRetainBothChosenColors() {
        Permanent ownCreature = addCreatureReady(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new Glory()));
        prepareAbilityMana();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WHITE");
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.RED)).isTrue();
        harness.assertInGraveyard(player1, "Glory");
    }

    @Test
    @DisplayName("An activated ability still resolves after Glory leaves the graveyard")
    void resolvesAfterSourceLeavesGraveyard() {
        Permanent ownCreature = addCreatureReady(player1, new SuntailHawk());
        harness.setGraveyard(player1, List.of(new Glory()));
        prepareAbilityMana();

        harness.activateGraveyardAbility(player1, 0);
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.BLUE)).isTrue();
    }
}
