package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.d.DauntlessOnslaught;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HerosDownfall;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnthousaSetessanHero.class, Forest.class, Shock.class, BronzeSable.class, DauntlessOnslaught.class,
        Boomerang.class, HerosDownfall.class})
class AnthousaSetessanHeroTest extends BaseCardTest {

    @Test
    @DisplayName("Heroic animates up to three target lands you control as 2/2 Warriors")
    void heroicAnimatesThreeLands() {
        harness.addToBattlefield(player1, new AnthousaSetessanHero());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID anthousaId = harness.getPermanentId(player1, "Anthousa, Setessan Hero");
        harness.castInstant(player1, 0, anthousaId);
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId(), third.getId()));
        harness.passBothPriorities();

        for (Permanent land : List.of(first, second, third)) {
            assertThat(gd.animatedByFloatingEffect(land.getId())).isTrue();
            assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(2);
            assertThat(gqs.isCreature(gd, land)).isTrue();
            assertThat(land.getCard().hasType(CardType.LAND)).isTrue();
            assertThat(gqs.getEffectiveSubtypes(gd, land)).contains(CardSubtype.WARRIOR);
        }
        assertThat(gd.animatedByFloatingEffect(opponentLand.getId())).isFalse();
    }

    @Test
    @DisplayName("Heroic can choose fewer than three lands")
    void heroicCanChooseFewerLands() {
        harness.addToBattlefield(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent otherForest = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID anthousaId = harness.getPermanentId(player1, "Anthousa, Setessan Hero");
        harness.castInstant(player1, 0, anthousaId);
        harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId()));
        harness.passBothPriorities();

        assertThat(gd.animatedByFloatingEffect(forest.getId())).isTrue();
        assertThat(gd.animatedByFloatingEffect(otherForest.getId())).isFalse();
    }

    @Test
    @DisplayName("Heroic does not trigger from a spell targeting a player")
    void playerTargetDoesNotTriggerHeroic() {
        harness.addToBattlefield(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.animatedByFloatingEffect(forest.getId())).isFalse();
    }

    @Test
    @DisplayName("Heroic can choose zero lands even when a land is available")
    void heroicCanChooseZeroLands() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, anthousa.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, forest)).isFalse();
        harness.assertInGraveyard(player1, "Shock");
        harness.assertOnBattlefield(player1, "Anthousa, Setessan Hero");
    }

    @Test
    @DisplayName("An opponent's spell targeting Anthousa does not trigger heroic")
    void opponentSpellDoesNotTriggerHeroic() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, anthousa.getId());

        assertThat(gqs.isCreature(gd, forest)).isFalse();
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Heroic animation ends at end of turn and preserves the land's mana ability")
    void animationExpiresAtEndOfTurn() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.setSummoningSick(false);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, anthousa.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId()));
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, forest)).isTrue();
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(forest));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);

        declareAttackers(List.of());
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.isCreature(gd, forest)).isFalse();
        assertThat(gd.animatedByFloatingEffect(forest.getId())).isFalse();
        assertThat(gqs.getEffectiveSubtypes(gd, forest)).doesNotContain(CardSubtype.WARRIOR);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Heroic offers only lands you control as targets, and at most three of them")
    void heroicTargetsOnlyYourLands() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        List<UUID> ownLandIds = List.of(
                harness.addToBattlefieldAndReturn(player1, new Forest()).getId(),
                harness.addToBattlefieldAndReturn(player1, new Forest()).getId(),
                harness.addToBattlefieldAndReturn(player1, new Forest()).getId(),
                harness.addToBattlefieldAndReturn(player1, new Forest()).getId());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, anthousa.getId());

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrderElementsOf(ownLandIds);
        assertThat(choice.maxCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("A spell with several targets triggers heroic once, and heroic resolves before the spell")
    void multiTargetSpellTriggersOnceAndHeroicResolvesFirst() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new DauntlessOnslaught()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castInstant(player1, 0, List.of(sable.getId(), anthousa.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId()));

        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, anthousa)).isEqualTo(4);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, anthousa)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, forest)).isEqualTo(2);
    }

    @Test
    @DisplayName("A land that came under your control this turn can't be tapped for mana once animated")
    void newlyControlledLandCannotBeTappedForMana() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.setSummoningSick(true);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, anthousa.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId()));
        harness.passBothPriorities();

        int forestIndex = gd.playerBattlefields.get(player1.getId()).indexOf(forest);
        assertThatThrownBy(() -> harness.tapPermanent(player1, forestIndex))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Heroic still animates the remaining land when another target leaves in response")
    void remainingTargetIsAnimatedWhenAnotherLeaves() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent bounced = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent remaining = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Boomerang()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, anthousa.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(bounced.getId(), remaining.getId()));
        harness.castAndResolveInstant(player2, 0, bounced.getId());
        harness.assertInHand(player1, "Forest");
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, remaining)).isTrue();
        assertThat(gqs.getEffectivePower(gd, remaining)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, remaining)).isEqualTo(2);
    }

    @Test
    @DisplayName("Heroic still animates the targeted land if Anthousa dies in response")
    void heroicResolvesAfterAnthousaDies() {
        Permanent anthousa = harness.addToBattlefieldAndReturn(player1, new AnthousaSetessanHero());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new HerosDownfall()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        harness.castInstant(player1, 0, anthousa.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(forest.getId()));
        harness.castAndResolveInstant(player2, 0, anthousa.getId());
        harness.assertInGraveyard(player1, "Anthousa, Setessan Hero");
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gqs.getEffectivePower(gd, forest)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, forest)).isEqualTo(2);
    }
}
