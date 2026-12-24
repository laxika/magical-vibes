package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.r.RedSunsZenith;
import com.github.laxika.magicalvibes.cards.c.ChainLightning;
import com.github.laxika.magicalvibes.cards.c.Cleanse;
import com.github.laxika.magicalvibes.cards.d.DAvenantArcher;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.FlameRift;
import com.github.laxika.magicalvibes.cards.f.FurnaceOfRath;
import com.github.laxika.magicalvibes.cards.i.IvoryMask;
import com.github.laxika.magicalvibes.cards.m.MizzixsMastery;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Backdraft.class, ChainLightning.class, Cleanse.class, DAvenantArcher.class, Firebolt.class,
        FlameRift.class, FurnaceOfRath.class, IvoryMask.class, MizzixsMastery.class, RedSunsZenith.class})
class BackdraftTest extends BaseCardTest {

    /** The payers have a mana source, so a "may pay" with an empty pool is still asked (CR 605.3a). */
    @BeforeEach
    void givePayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @DisplayName("Deals half the damage dealt by the chosen player's sorcery, rounded down")
    void dealsHalfTheDamageDealtByOneSorceryRoundedDown() {
        harness.setHand(player1, List.of(new ChainLightning()));
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(17);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);
        harness.handlePermanentChosen(player2, player1.getId());

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Only a player who cast a sorcery this turn can be chosen, as Backdraft resolves")
    void choosesAnEligiblePlayerWhenItResolves() {
        harness.setHand(player1, List.of(new ChainLightning()));
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPlayerIds()).containsExactly(player1.getId());

        harness.handlePermanentChosen(player2, player1.getId());

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("A player whose sorcery dealt no damage can be chosen and is dealt no damage")
    void aSorceryNeedNotHaveDealtDamageToQualify() {
        harness.setHand(player1, List.of(new Cleanse()));
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);
        harness.handlePermanentChosen(player2, player1.getId());

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Does nothing when no player cast a sorcery this turn")
    void resolvesWithoutDamageWhenNoPlayerCastASorcery() {
        harness.setHand(player1, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Backdraft");
    }

    @Test
    @DisplayName("Backdraft's controller can choose themself")
    void canChooseItsOwnController() {
        harness.setHand(player1, List.of(new ChainLightning(), new Backdraft()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        harness.castAndResolveInstant(player1, 0);
        harness.handlePermanentChosen(player1, player1.getId());

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Counts all the damage dealt to a creature, including excess damage")
    void countsDamageDealtToACreatureIncludingExcessDamage() {
        var creature = harness.addToBattlefieldAndReturn(player2, new DAvenantArcher());
        harness.setHand(player1, List.of(new ChainLightning()));
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, creature.getId());
        harness.handleMayAbilityChosen(player2, false);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);
        harness.handlePermanentChosen(player2, player1.getId());

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Adds up the damage one sorcery dealt to several players")
    void addsUpDamageDealtToSeveralPlayers() {
        castFlameRift();

        castBackdraftChoosingPlayer1();

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Can choose a player with shroud because Backdraft doesn't target")
    void canChoosePlayerWithShroud() {
        harness.addToBattlefield(player1, new IvoryMask());
        castFlameRift();

        castBackdraftChoosingPlayer1();

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Doesn't count damage dealt by a copy of the sorcery or make the copy's controller eligible")
    void ignoresDamageDealtByAnUncastCopy() {
        harness.setHand(player1, List.of(new ChainLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handleMayAbilityChosen(player2, true);
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.assertLife(player1, 17);

        castBackdraft();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPlayerIds())
                .containsExactly(player1.getId());
        harness.handlePermanentChosen(player2, player1.getId());

        harness.assertLife(player1, 16);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Counts only one of the two spells when the same sorcery card was cast again with flashback")
    void countsOnlyOneCastOfASorceryCastAgainWithFlashback() {
        harness.setHand(player1, List.of(new Firebolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castAndResolveFlashback(player1, 0, player2.getId());
        harness.assertLife(player2, 16);

        castBackdraftChoosingPlayer1();
        PendingInteraction.PermanentChoice sorceryChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (sorceryChoice != null) {
            harness.handlePermanentChosen(player2, sorceryChoice.validPermanentIds().getFirst());
        }

        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Counts the damage dealt by a copy of a sorcery card that the chosen player cast")
    void countsDamageDealtByACastCopy() {
        FlameRift flameRift = new FlameRift();
        harness.setGraveyard(player1, List.of(flameRift));
        harness.setHand(player1, List.of(new MizzixsMastery()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, List.of(flameRift.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 16);
        UUID castCopyId = gd.getSpellsCastThisTurn(player1.getId()).getLast().getId();

        castBackdraftChoosingPlayer1();
        harness.handlePermanentChosen(player2, castCopyId);

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 16);
    }

    private void castFlameRift() {
        harness.setHand(player1, List.of(new FlameRift()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.assertLife(player1, 16);
        harness.assertLife(player2, 16);
    }

    private void castBackdraft() {
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);
    }

    private void castBackdraftChoosingPlayer1() {
        castBackdraft();
        harness.handlePermanentChosen(player2, player1.getId());
    }

    @Test
    @DisplayName("Backdraft's controller chooses which of the player's sorceries sets the damage")
    void controllerChoosesWhichSorceryDeterminesDamage() {
        Cleanse cleanse = new Cleanse();
        harness.setHand(player1, List.of(new ChainLightning(), cleanse));
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleMayAbilityChosen(player2, false);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);
        harness.handlePermanentChosen(player2, player1.getId());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player2, cleanse.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player2, "Backdraft");
    }

    @Test
    @DisplayName("Each sorcery to choose from is sent with its card, also one that was shuffled into its owner's library")
    void sorceriesToChooseFromAreSentWithTheirCards() {
        RedSunsZenith zenith = new RedSunsZenith();
        harness.setHand(player1, List.of(new Cleanse(), zenith));
        harness.setHand(player2, List.of(new Backdraft()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.addMana(player1, ManaColor.RED, 5);
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.castAndResolveSorcery(player1, 0, 4, player2.getId());
        assertThat(gd.playerDecks.get(player1.getId())).contains(zenith);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);
        harness.clearMessages();

        harness.handlePermanentChosen(player2, player1.getId());

        assertThat(harness.getConn2().getSentMessages()).anyMatch(message -> message.contains("Choose the sorcery")
                && message.contains("Cleanse") && message.contains("Red Sun's Zenith"));
        harness.handlePermanentChosen(player2, zenith.getId());
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Both casts of the same sorcery card are offered with their cards, and each has its own damage")
    void bothCastsOfOneCardAreOffered() {
        var archer = harness.addToBattlefieldAndReturn(player2, new DAvenantArcher());
        Firebolt firebolt = new Firebolt();
        harness.addToBattlefield(player2, new FurnaceOfRath());
        harness.setHand(player1, List.of(firebolt));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, archer.getId());
        gd.playerBattlefields.get(player2.getId())
                .removeIf(permanent -> permanent.getCard() instanceof FurnaceOfRath);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castAndResolveFlashback(player1, 0, player2.getId());
        harness.assertLife(player2, 18);

        castBackdraft();
        harness.clearMessages();
        harness.handlePermanentChosen(player2, player1.getId());

        List<UUID> casts = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds();
        assertThat(casts).hasSize(2).first().isEqualTo(firebolt.getId());
        assertThat(harness.getConn2().getSentMessages()).anyMatch(message -> message.contains("Choose the sorcery")
                && message.contains("\"id\":\"" + casts.getLast() + "\""));
        // Only the first cast's damage, 2 doubled to 4, is halved.
        harness.handlePermanentChosen(player2, casts.getFirst());
        harness.assertLife(player1, 18);
    }
}
