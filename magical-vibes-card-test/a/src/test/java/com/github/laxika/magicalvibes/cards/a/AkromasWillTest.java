package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EdgarMarkov;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AkromasWill.class, EdgarMarkov.class, GrizzlyBears.class, Pacifism.class})
class AkromasWillTest extends BaseCardTest {

    @Test
    @DisplayName("The first mode gives your creatures flying, vigilance and double strike")
    void firstModeGrantsCombatKeywordsToOwnCreatures() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        castMode(new int[]{0});

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The second mode gives your creatures lifelink, indestructible and protection from each color")
    void secondModeGrantsLifelinkIndestructibleAndAllColorProtection() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        castMode(new int[]{1});

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.INDESTRUCTIBLE)).isTrue();
        for (CardColor color : CardColor.values()) {
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, color)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, opposingCreature, color)).isFalse();
        }
    }

    @Test
    @DisplayName("Without a commander, choosing one mode doesn't grant the other mode's abilities")
    void oneModeDoesNotGrantTheOtherModesAbilities() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{1});

        for (Keyword keyword : List.of(Keyword.FLYING, Keyword.VIGILANCE, Keyword.DOUBLE_STRIKE)) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).isFalse();
        }
    }

    @Test
    @DisplayName("Protection from each color isn't protection from colorless")
    void secondModeDoesNotProtectFromColorless() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{1});

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, null)).isFalse();
    }

    @Test
    @DisplayName("The second mode's protection puts a colored Aura on your creature into its owner's graveyard")
    void secondModeRemovesColoredAura() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        pacifism.setAttachedTo(creature.getId());

        castMode(new int[]{1});

        harness.assertNotOnBattlefield(player2, "Pacifism");
        harness.assertInGraveyard(player2, "Pacifism");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Controlling your commander lets you choose both modes")
    void commanderAllowsBothModes() {
        EdgarMarkov commander = new EdgarMarkov();
        gd.makeCommander(player1.getId(), commander);
        addCreatureReady(player1, commander);
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{0, 1});

        assertHasBothModes(ownCreature);
    }

    @Test
    @DisplayName("You may choose just one mode while you control a commander")
    void commanderStillAllowsOnlyOneMode() {
        EdgarMarkov commander = new EdgarMarkov();
        gd.makeCommander(player1.getId(), commander);
        addCreatureReady(player1, commander);
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{0});

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, ownCreature, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Both chosen modes still happen if you no longer control the commander as the spell resolves")
    void losingTheCommanderAfterCastingKeepsBothModes() {
        EdgarMarkov commander = new EdgarMarkov();
        gd.makeCommander(player1.getId(), commander);
        Permanent commanderPermanent = addCreatureReady(player1, commander);
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AkromasWill()));
        addMana();
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{0, 1}, List.of());

        gd.playerBattlefields.get(player1.getId()).remove(commanderPermanent);
        gd.playerBattlefields.get(player2.getId()).add(commanderPermanent);
        harness.passBothPriorities();

        assertHasBothModes(ownCreature);
    }

    @Test
    @DisplayName("A commander in the command zone doesn't let you choose both modes")
    void bothModesRequireControllingTheRegisteredCommander() {
        addToCommandZone(player1, new EdgarMarkov());
        harness.setHand(player1, List.of(new AkromasWill()));
        addMana();

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A commander controlled by an opponent doesn't let you choose both modes")
    void opponentControlledCommanderDoesNotAllowBothModes() {
        EdgarMarkov commander = new EdgarMarkov();
        gd.makeCommander(player1.getId(), commander);
        addCreatureReady(player2, commander);
        harness.setHand(player1, List.of(new AkromasWill()));
        addMana();

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Controlling an opponent's commander lets you choose both modes")
    void controllingAnOpponentsCommanderAllowsBothModes() {
        EdgarMarkov commander = new EdgarMarkov();
        gd.makeCommander(player2.getId(), commander);
        Permanent controlledCommander = addCreatureReady(player1, commander);

        castMode(new int[]{0, 1});

        assertThat(gqs.hasKeyword(gd, controlledCommander, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, controlledCommander, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, controlledCommander, CardColor.BLUE)).isTrue();
    }

    @Test
    @DisplayName("A creature that only shares your commander's name doesn't let you choose both modes")
    void aNoncommanderWithTheSameNameDoesNotAllowBothModes() {
        addToCommandZone(player1, new EdgarMarkov());
        addCreatureReady(player1, new EdgarMarkov());
        harness.setHand(player1, List.of(new AkromasWill()));
        addMana();

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The second mode doesn't affect creatures that enter after it resolves")
    void secondModeDoesNotAffectCreaturesEnteringAfterResolution() {
        Permanent original = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{1});
        Permanent laterCreature = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, original, Keyword.LIFELINK)).isTrue();
        assertThat(gqs.hasKeyword(gd, laterCreature, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.hasKeyword(gd, laterCreature, Keyword.INDESTRUCTIBLE)).isFalse();
        for (CardColor color : CardColor.values()) {
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, original, color)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, laterCreature, color)).isFalse();
        }
    }

    @Test
    @DisplayName("The first mode doesn't affect creatures that enter after it resolves")
    void firstModeDoesNotAffectCreaturesEnteringAfterResolution() {
        castMode(new int[]{0});
        Permanent laterCreature = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());

        for (Keyword keyword : List.of(Keyword.FLYING, Keyword.VIGILANCE, Keyword.DOUBLE_STRIKE)) {
            assertThat(gqs.hasKeyword(gd, laterCreature, keyword)).isFalse();
        }
    }

    @Test
    @DisplayName("The second mode's abilities end at end of turn")
    void secondModeExpiresAtEndOfTurn() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{1});

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isFalse();
        for (CardColor color : CardColor.values()) {
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, color)).isFalse();
        }
    }

    @Test
    @DisplayName("The first mode's abilities end at end of turn")
    void firstModeExpiresAtEndOfTurn() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        castMode(new int[]{0});

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        for (Keyword keyword : List.of(Keyword.FLYING, Keyword.VIGILANCE, Keyword.DOUBLE_STRIKE)) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).isFalse();
        }
    }

    private void assertHasBothModes(Permanent creature) {
        for (Keyword keyword : List.of(Keyword.FLYING, Keyword.VIGILANCE, Keyword.DOUBLE_STRIKE,
                Keyword.LIFELINK, Keyword.INDESTRUCTIBLE)) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).isTrue();
        }
        for (CardColor color : CardColor.values()) {
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, color)).isTrue();
        }
    }

    private void castMode(int[] modes) {
        harness.setHand(player1, List.of(new AkromasWill()));
        addMana();
        harness.castModalInstantWithModes(player1, 0, 1, 2, modes, List.of());
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
    }

    private void addToCommandZone(Player player, Card card) {
        gd.makeCommander(player.getId(), card);
        gd.playerCommandZones.get(player.getId()).add(card);
    }
}
