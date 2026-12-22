package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.e.EleshNornGrandCenobite;
import com.github.laxika.magicalvibes.cards.e.EnchantedEvening;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.s.ShimmeringGrotto;
import com.github.laxika.magicalvibes.cards.v.VerdantHaven;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AjanisChosen.class, EleshNornGrandCenobite.class, EnchantedEvening.class, GloriousAnthem.class,
        GrizzlyBears.class, HolyStrength.class, Naturalize.class, Pacifism.class, ParallelLives.class,
        QueenAllenalOfRuadach.class, ShimmeringGrotto.class, VerdantHaven.class})
class AjanisChosenTest extends BaseCardTest {

    private void putAjanisChosen() {
        harness.addToBattlefield(player1, new AjanisChosen());
    }

    private Permanent catToken() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getSubtypes().contains(CardSubtype.CAT))
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElse(null);
    }

    @Test
    @DisplayName("A non-Aura enchantment entering makes a 2/2 Cat token with no attach prompt")
    void nonAuraEnchantmentCreatesToken() {
        putAjanisChosen();
        harness.setHand(player1, List.of(new GloriousAnthem()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities(); // resolve the enchantment (queues the trigger)
        harness.passBothPriorities(); // resolve the trigger

        Permanent token = catToken();
        assertThat(token).isNotNull();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(3); // 2/2 + Glorious Anthem
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An Aura entering offers the move, and accepting attaches it to the new Cat token")
    void auraCanBeMovedToTheToken() {
        putAjanisChosen();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities(); // resolve Pacifism onto Grizzly Bears
        Permanent pacifism = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isAura())
                .findFirst()
                .orElseThrow();
        assertThat(pacifism.getAttachedTo()).isEqualTo(bears.getId());

        harness.passBothPriorities(); // resolve the trigger
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent token = catToken();
        assertThat(token).isNotNull();
        assertThat(pacifism.getAttachedTo()).isEqualTo(token.getId());
    }

    @Test
    @DisplayName("Declining the move leaves the Aura on its original host")
    void decliningLeavesAuraAttached() {
        putAjanisChosen();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        Permanent pacifism = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isAura())
                .findFirst()
                .orElseThrow();
        assertThat(catToken()).isNotNull();
        assertThat(pacifism.getAttachedTo()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("An opponent's enchantment entering does not trigger")
    void opponentEnchantmentDoesNotTrigger() {
        putAjanisChosen();
        harness.setHand(player2, List.of(new GloriousAnthem()));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.forceActivePlayer(player2);

        harness.castEnchantment(player2, 0);
        harness.passBothPriorities();

        assertThat(catToken()).isNull();
    }

    @Test
    @DisplayName("An Aura that can't enchant the Cat token stays where it is and no move is offered")
    void landAuraCreatesTokenWithoutOfferingIllegalAttachment() {
        putAjanisChosen();
        Permanent land = harness.addToBattlefieldAndReturn(player1, new ShimmeringGrotto());
        harness.setHand(player1, List.of(new VerdantHaven()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castEnchantment(player1, 0, land.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(catToken()).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isAura()).findFirst().orElseThrow().getAttachedTo())
                .isEqualTo(land.getId());
    }

    @Test
    @DisplayName("An Aura destroyed in response still makes a Cat token, but no move is offered")
    void destroyedAuraStillCreatesTokenWithoutAttachmentPrompt() {
        putAjanisChosen();
        Permanent host = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Pacifism(), new Naturalize()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castEnchantment(player1, 0, host.getId());
        harness.passBothPriorities();
        Permanent aura = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isAura()).findFirst().orElseThrow();

        harness.castInstant(player1, 0, aura.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(catToken()).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(aura);
    }

    @Test
    @DisplayName("An Aura that left and returned is a new object the old trigger can't move")
    void auraReturningAsNewPermanentCannotBeMovedByItsOldTrigger() {
        putAjanisChosen();
        Permanent host = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castEnchantment(player1, 0, host.getId());
        harness.passBothPriorities();
        Permanent original = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isAura()).findFirst().orElseThrow();

        // Model a zone change while the original enter trigger is still on the stack.
        gd.playerBattlefields.get(player1.getId()).remove(original);
        harness.setExile(player1, List.of(original.getCard()));
        gd.removeFromExile(original.getCard().getId());
        Permanent returned = harness.addToBattlefieldAndReturn(player1, original.getCard());
        returned.setAttachedTo(host.getId());
        harness.passBothPriorities();

        assertThat(catToken()).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(returned.getAttachedTo()).isEqualTo(host.getId());
    }

    @Test
    @CardUsed({AjanisChosen.class, GrizzlyBears.class, Pacifism.class, QueenAllenalOfRuadach.class,
            ParallelLives.class})
    @DisplayName("A Cat created after its controller orders the token replacements is still offered the Aura")
    void auraIsOfferedAfterReplacementOrder() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        putAjanisChosen();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Pacifism()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseReplacement(player1, "Parallel Lives");
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        Permanent pacifism = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isAura())
                .findFirst()
                .orElseThrow();
        assertThat(pacifism.getAttachedTo()).isEqualTo(catToken().getId());
    }

    @Test
    @DisplayName("Triggers for its own entry when it enters as an enchantment")
    void triggersForItsOwnEntryAsAnEnchantment() {
        harness.addToBattlefield(player1, new EnchantedEvening());
        harness.setHand(player1, List.of(new AjanisChosen()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        // Every Cat is an enchantment too and triggers again, so only the first trigger is checked.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(AjanisChosen.class);
    }

    @Test
    @DisplayName("A Cat with 0 toughness survives when the Aura attached during the resolution raises it")
    void attachedAuraSavesZeroToughnessToken() {
        Permanent holyStrength = resolveHolyStrengthTriggerUnderEleshNorn();
        harness.handleMayAbilityChosen(player1, true);

        Permanent token = catToken();
        assertThat(token).isNotNull();
        assertThat(holyStrength.getAttachedTo()).isEqualTo(token.getId());
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    @DisplayName("A Cat with 0 toughness dies once its controller declines to move the Aura")
    void zeroToughnessTokenDiesWhenMoveIsDeclined() {
        Permanent holyStrength = resolveHolyStrengthTriggerUnderEleshNorn();
        UUID originalHost = holyStrength.getAttachedTo();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(catToken()).isNull();
        assertThat(holyStrength.getAttachedTo()).isEqualTo(originalHost);
    }

    /** Stops at the offer to move Holy Strength from Ajani's Chosen onto a Cat that Elesh Norn makes 0/0. */
    private Permanent resolveHolyStrengthTriggerUnderEleshNorn() {
        harness.addToBattlefield(player2, new EleshNornGrandCenobite());
        Permanent chosen = harness.addToBattlefieldAndReturn(player1, new AjanisChosen());
        harness.setHand(player1, List.of(new HolyStrength()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castEnchantment(player1, 0, chosen.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        return findPermanent(player1, "Holy Strength");
    }

    private void chooseReplacement(Player player, String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }
}
