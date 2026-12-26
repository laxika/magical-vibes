package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GammaGrotesque;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HulksThunderclap.class, GammaGrotesque.class, GloriousAnthem.class, GrizzlyBears.class, HowlingMine.class})
class HulksThunderclapTest extends BaseCardTest {

    @Test
    @DisplayName("Deals damage from a creature you control without beholding")
    void dealsPowerDamageWithoutBeholding() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, List.of(
                source.getId(), harness.getPermanentId(player2, "Grizzly Bears")));

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Destroys a noncreature artifact when a Gamma is beheld")
    void destroysArtifactWhenGammaIsBeheld() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent gamma = harness.addToBattlefieldAndReturn(player1, new GammaGrotesque());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new HowlingMine());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorceryWithBehold(player1, 0, null,
                List.of(source.getId(), harness.getPermanentId(player2, "Grizzly Bears"), artifact.getId()),
                List.of(gamma.getId()), List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Howling Mine");
    }

    @Test
    @DisplayName("The optional target must be a noncreature artifact or enchantment")
    void rejectsCreatureAsBonusTarget() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent gamma = harness.addToBattlefieldAndReturn(player1, new GammaGrotesque());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithBehold(player1, 0, null,
                List.of(source.getId(), victim.getId(), gamma.getId()), List.of(gamma.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("noncreature artifact or noncreature enchantment");
    }

    @Test
    @DisplayName("Beholding requires a noncreature artifact or enchantment target")
    void requiresBonusTargetWhenBeholding() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent gamma = harness.addToBattlefieldAndReturn(player1, new GammaGrotesque());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithBehold(player1, 0, null,
                List.of(source.getId(), victim.getId()), List.of(gamma.getId()), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The destruction target cannot be chosen without beholding")
    void rejectsBonusTargetWithoutBeholding() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new HowlingMine());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(source.getId(), victim.getId(), artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Revealing a Gamma from hand enables destroying a noncreature enchantment")
    void revealsGammaFromHandAndDestroysEnchantment() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new GloriousAnthem());
        harness.setHand(player1, List.of(new HulksThunderclap(), new GammaGrotesque()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorceryWithBehold(player1, 0, null,
                List.of(source.getId(), victim.getId(), enchantment.getId()), List.of(), List.of(1));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Glorious Anthem");
        harness.assertInHand(player1, "Gamma Grotesque");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The damage recipient must be another creature")
    void rejectsSourceAsDamageRecipient() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(source.getId(), source.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("All targets must be different");
    }

    @Test
    @DisplayName("The damage source must be a creature you control")
    void rejectsOpponentsCreatureAsDamageSource() {
        Permanent source = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(source.getId(), victim.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("First target must be a creature you control");
    }

    @Test
    @DisplayName("A cast with nothing to behold is never asked for the destruction target")
    void stepwiseCastWithoutGammaSkipsBonusTarget() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HowlingMine());
        beginStepwiseCast();

        chooseTarget(source);
        chooseTarget(victim);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Howling Mine");
    }

    @Test
    @DisplayName("A Gamma is beheld before targets are chosen, and the destruction target is then required")
    void stepwiseCastAsksBeholdBeforeTargets() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent gamma = harness.addToBattlefieldAndReturn(player1, new GammaGrotesque());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new HowlingMine());
        beginStepwiseCast();

        assertThat(beholdChoice().validIds()).containsExactly(gamma.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(gamma.getId()));
        chooseTarget(source);
        chooseTarget(victim);
        chooseTarget(artifact);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Howling Mine");
        harness.assertOnBattlefield(player1, "Gamma Grotesque");
    }

    @Test
    @DisplayName("Declining to behold leaves out the destruction target and isn't asked again")
    void stepwiseCastDecliningBeholdSkipsBonusTarget() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GammaGrotesque());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HowlingMine());
        beginStepwiseCast();

        beholdChoice();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        chooseTarget(source);
        chooseTarget(victim);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Howling Mine");
    }

    @Test
    @DisplayName("Beholding isn't offered when there is nothing to destroy")
    void stepwiseCastWithoutBonusTargetSkipsBehold() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GammaGrotesque());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        beginStepwiseCast();

        chooseTarget(source);
        chooseTarget(victim);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    private void beginStepwiseCast() {
        harness.setHand(player1, List.of(new HulksThunderclap()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.beginCast(player1, PlayCardRequest.forCard(0).build());
    }

    private PendingInteraction.MultiPermanentChoice beholdChoice() {
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.context()).isInstanceOf(MultiPermanentChoiceContext.CastStepCosts.class);
        return choice;
    }

    private void chooseTarget(Permanent target) {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
        harness.handlePermanentChosen(player1, target.getId());
    }
}
