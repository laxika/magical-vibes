package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.t.Thragtusk;
import com.github.laxika.magicalvibes.cards.d.DarksteelMutation;
import com.github.laxika.magicalvibes.cards.a.AnimateDead;
import com.github.laxika.magicalvibes.cards.c.ChitteringHost;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrafRats;
import com.github.laxika.magicalvibes.cards.i.IntruderAlarm;
import com.github.laxika.magicalvibes.cards.j.JeweledTorque;
import com.github.laxika.magicalvibes.cards.m.MantleOfTheAncients;
import com.github.laxika.magicalvibes.cards.m.MidnightScavengers;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThievesAuction.class, RagingGoblin.class, Plains.class, RodOfRuin.class, GloriousAnthem.class,
        JeweledTorque.class, GrafRats.class, MidnightScavengers.class, ChitteringHost.class, Pacifism.class,
        IntruderAlarm.class, DarksteelMutation.class, Thragtusk.class, Shock.class})
class ThievesAuctionTest extends BaseCardTest {

    private void cast(com.github.laxika.magicalvibes.model.Player caster) {
        harness.castFromHand(caster, new ThievesAuction(), "{4}{R}{R}{R}");
        harness.passBothPriorities();
    }

    private UUID poolCardId(String name) {
        return pool(activeAuction()).stream()
                .filter(c -> c.getName().equals(name))
                .map(Card::getId)
                .findFirst()
                .orElseThrow();
    }

    private List<String> offeredNames() {
        PendingInteraction.CardPick auction = activeAuction();
        return pool(auction).stream()
                .filter(card -> auction.validCardIds().contains(card.getId()))
                .map(Card::getName)
                .toList();
    }

    private static List<Card> pool(PendingInteraction.CardPick auction) {
        return ((CardChoiceContext.AuctionPick) auction.context()).pool();
    }

    private PendingInteraction.CardPick activeAuction() {
        return gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
    }

    @Test
    @DisplayName("A creature exiled together with the Aura that removed its abilities leaves without them (CR 603.10a)")
    void exiledTogetherWithAbilityRemovingAura() {
        Permanent mutation = harness.addToBattlefieldAndReturn(player1, new DarksteelMutation());
        Permanent thragtusk = harness.addToBattlefieldAndReturn(player2, new Thragtusk());
        mutation.setAttachedTo(thragtusk.getId());

        cast(player1);

        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Thragtusk")));
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Darksteel Mutation")));
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player2, harness.getPermanentId(player1, "Thragtusk"));
        }
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Thragtusk");
        harness.assertNotOnBattlefield(player1, "Beast");
        harness.assertNotOnBattlefield(player2, "Beast");
    }

    @Test
    @DisplayName("Exiles all nontoken permanents and prompts the controller first")
    void exilesAllAndPromptsController() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player2, new RodOfRuin());
        harness.clearMessages();

        cast(player1);

        PendingInteraction.CardPick auction = activeAuction();
        assertThat(auction).isNotNull();
        assertThat(auction.playerId()).isEqualTo(player1.getId());
        assertThat(pool(auction)).extracting(Card::getName)
                .containsExactlyInAnyOrder("Raging Goblin", "Plains", "Rod of Ruin");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        List<String> messages = harness.getConn1().getSentMessages();
        int promptIndex = firstMessageContaining(messages, "\"type\":\"INTERACTION_PROMPT\"");
        assertThat(promptIndex).isPositive();
        assertThat(messages.subList(0, promptIndex))
                .anyMatch(message -> message.contains("\"type\":\"GAME_STATE\""));
    }

    @Test
    @DisplayName("Resolves without a choice when there are no nontoken permanents")
    void resolvesWithoutNontokenPermanents() {
        cast(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @CardUsed({GrafRats.class, MidnightScavengers.class, ChitteringHost.class})
    @DisplayName("A melded permanent contributes both physical cards to the auction pool")
    void meldedPermanentContributesBothCards() {
        Permanent melded = new Permanent(new ChitteringHost());
        melded.getMeldComponentCards().add(new GrafRats());
        melded.getMeldComponentCards().add(new MidnightScavengers());
        gd.playerBattlefields.get(player1.getId()).add(melded);

        cast(player1);

        assertThat(pool(activeAuction())).extracting(Card::getName)
                .containsExactly("Graf Rats", "Midnight Scavengers");
    }

    @Test
    @DisplayName("Players pick in turn order and cards enter tapped under the chooser's control")
    void picksRotateAndEnterTapped() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player2, new RodOfRuin());

        cast(player1);

        // Controller picks first.
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Raging Goblin")));

        // Then the other player.
        assertThat(activeAuction().playerId()).isEqualTo(player2.getId());
        assertThat(pool(activeAuction())).hasSize(2);
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Rod of Ruin")));

        // Back to the controller for the last card.
        assertThat(activeAuction().playerId()).isEqualTo(player1.getId());
        assertThat(pool(activeAuction())).hasSize(1);
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Plains")));

        assertThat(gd.interaction.activeInteraction()).isNull();

        List<Permanent> p1 = gd.playerBattlefields.get(player1.getId());
        List<Permanent> p2 = gd.playerBattlefields.get(player2.getId());
        assertThat(p1).extracting(p -> p.getCard().getName())
                .containsExactlyInAnyOrder("Raging Goblin", "Plains");
        assertThat(p2).extracting(p -> p.getCard().getName()).containsExactly("Rod of Ruin");
        assertThat(p1).allMatch(Permanent::isTapped);
        assertThat(p2).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A player may claim a card an opponent controlled, changing its controller")
    void claimingOpponentCardChangesControl() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player2, new RodOfRuin());

        cast(player1);

        // Controller grabs the opponent's Rod of Ruin.
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Rod of Ruin")));
        // Opponent is left with the Raging Goblin.
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Raging Goblin")));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(p -> p.getCard().getName())
                .containsExactly("Rod of Ruin");
        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(p -> p.getCard().getName())
                .containsExactly("Raging Goblin");
    }

    @Test
    @DisplayName("Token permanents are not exiled and stay on the battlefield")
    void tokensAreNotExiled() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player1, tokenCreature());
        gd.playerBattlefields.get(player2.getId()).clear();

        cast(player1);

        assertThat(pool(activeAuction())).extracting(Card::getName).containsExactly("Raging Goblin");
        // Token stayed put during the auction.
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(p -> p.getCard().getName())
                .containsExactly("Goblin Token");

        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Raging Goblin")));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(p -> p.getCard().getName())
                .containsExactlyInAnyOrder("Raging Goblin", "Goblin Token");
    }

    @Test
    @DisplayName("An invalid pick is refused, and the same player still answers the same choice")
    void invalidPickIsRefused() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player1, new GloriousAnthem());

        cast(player1);

        PendingInteraction.CardPick asked = activeAuction();
        UUID decisionId = gd.interaction.activeDecisionId();

        for (List<UUID> refused : List.of(List.<UUID>of(), List.of(UUID.randomUUID()),
                List.of(poolCardId("Raging Goblin"), poolCardId("Glorious Anthem")))) {
            assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, refused))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(activeAuction()).isEqualTo(asked);
            assertThat(gd.interaction.activeDecisionId()).isEqualTo(decisionId);
        }

        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Raging Goblin")));

        assertThat(findPermanent(player1, "Raging Goblin").isTapped()).isTrue();
        assertThat(activeAuction().playerId()).isEqualTo(player2.getId());
    }

    private Card tokenCreature() {
        Card token = new Card();
        token.setName("Goblin Token");
        token.setType(CardType.CREATURE);
        token.setManaCost("");
        token.setColor(CardColor.RED);
        token.setPower(1);
        token.setToughness(1);
        token.setToken(true);
        return token;
    }

    private static int firstMessageContaining(List<String> messages, String value) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).contains(value)) {
                return i;
            }
        }
        return -1;
    }

    @Test
    @DisplayName("Every auctioned permanent resolves its mandatory as-enters choice")
    void everyAuctionedPermanentResolvesAsEntersChoice() {
        harness.addToBattlefield(player1, new JeweledTorque());
        harness.addToBattlefield(player2, new JeweledTorque());

        cast(player1);
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Jeweled Torque")));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class))
                .isNotNull();
        harness.handleListChoice(player1, "GREEN");
        assertThat(findPermanent(player1, "Jeweled Torque").getChosenColor())
                .isEqualTo(CardColor.GREEN);

        assertThat(activeAuction().playerId()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Jeweled Torque")));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class))
                .isNotNull();
        harness.handleListChoice(player2, "RED");
        assertThat(findPermanent(player2, "Jeweled Torque").getChosenColor())
                .isEqualTo(CardColor.RED);
    }

    @Test
    @DisplayName("An auctioned Aura attaches to a legal creature without targeting")
    void auctionedAuraAttachesToReturnedCreature() {
        Permanent originalCreature = harness.addToBattlefieldAndReturn(player1, new RagingGoblin());
        Permanent originalAura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        originalAura.setAttachedTo(originalCreature.getId());

        cast(player1);
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Raging Goblin")));
        UUID returnedCreatureId = harness.getPermanentId(player1, "Raging Goblin");
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Pacifism")));

        PendingInteraction.PermanentChoice attachment =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (attachment != null) {
            assertThat(attachment.playerId()).isEqualTo(player2.getId());
            assertThat(attachment.validPermanentIds()).containsExactly(returnedCreatureId);
            harness.handlePermanentChosen(player2, returnedCreatureId);
        }

        Permanent returnedAura = findPermanent(player2, "Pacifism");
        assertThat(returnedAura.getAttachedTo()).isEqualTo(returnedCreatureId);
        assertThat(returnedAura.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An Aura with nothing to enchant can't be picked until something it can enchant is back (ruling 2004-10-04)")
    void auraCannotBePickedBeforeAnyCreatureReturns() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RagingGoblin());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        aura.setAttachedTo(creature.getId());

        cast(player1);
        UUID auraCardId = aura.getCard().getId();

        assertThat(offeredNames()).containsExactly("Raging Goblin");
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(auraCardId)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(auraCardId)).isNotNull();

        harness.handleMultipleCardsChosen(player1, List.of(creature.getCard().getId()));

        assertThat(activeAuction().playerId()).isEqualTo(player2.getId());
        assertThat(offeredNames()).containsExactly("Pacifism");
    }

    @Test
    @CardUsed({MantleOfTheAncients.class})
    @DisplayName("A player who can put none of the cards left onto the battlefield is skipped (ruling 2004-10-04)")
    void playerWithNothingToPickIsSkipped() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new RagingGoblin());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new MantleOfTheAncients());
        aura.setAttachedTo(creature.getId());

        cast(player1);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getCard().getId()));

        assertThat(activeAuction()).isNotNull();
        assertThat(activeAuction().playerId()).isEqualTo(player1.getId());
        assertThat(offeredNames()).containsExactly("Mantle of the Ancients");
        harness.handleMultipleCardsChosen(player1, List.of(aura.getCard().getId()));

        assertThat(findPermanent(player1, "Mantle of the Ancients").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Raging Goblin").getId());
    }

    @Test
    @DisplayName("When only Auras with nothing to enchant are left, they stay exiled and the auction ends (ruling 2005-08-01)")
    void aurasWithNothingToEnchantStayExiled() {
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        aura.setAttachedTo(faceDown(player2, new Shock()).getId());

        cast(player1);
        assertThat(offeredNames()).containsExactly("Plains");
        harness.handleMultipleCardsChosen(player1, List.of(plains.getCard().getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(aura.getCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Nobody picks when none of the exiled cards can enter the battlefield")
    void noPickWhenNothingCanEnter() {
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        aura.setAttachedTo(faceDown(player1, new Shock()).getId());

        cast(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(aura.getCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("An instant card that was a face-down permanent can't be picked and stays exiled (CR 400.4a)")
    void instantCardCannotBePicked() {
        Permanent faceDown = faceDown(player1, new Shock());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());

        cast(player1);

        assertThat(offeredNames()).containsExactly("Plains");
        harness.handleMultipleCardsChosen(player1, List.of(plains.getCard().getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.findExiledCard(faceDown.getCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("A later returned Intruder Alarm does not see an earlier creature enter")
    void laterPermanentDoesNotTriggerForEarlierEntry() {
        harness.addToBattlefield(player1, new RagingGoblin());
        harness.addToBattlefield(player2, new IntruderAlarm());

        cast(player1);
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Raging Goblin")));
        assertThat(findPermanent(player1, "Raging Goblin").isTapped()).isTrue();
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Intruder Alarm")));
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Raging Goblin").isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Entry triggers wait for the auction to finish before resolving")
    void earlierPermanentTriggersForLaterCreatureAfterAuction() {
        harness.addToBattlefield(player1, new IntruderAlarm());
        harness.addToBattlefield(player2, new RagingGoblin());
        harness.addToBattlefield(player1, new Plains());

        cast(player1);
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Intruder Alarm")));
        harness.handleMultipleCardsChosen(player2, List.of(poolCardId("Raging Goblin")));
        assertThat(findPermanent(player2, "Raging Goblin").isTapped()).isTrue();
        assertThat(pool(activeAuction())).extracting(Card::getName).containsExactly("Plains");
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Plains")));
        resolveAllTriggers();

        assertThat(findPermanent(player2, "Raging Goblin").isTapped()).isFalse();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({AnimateDead.class})
    @DisplayName("An auctioned Animate Dead enters enchanting a creature card in a graveyard (CR 303.4f)")
    void auctionedAnimateDeadEnchantsAGraveyardCard() {
        RagingGoblin goblin = new RagingGoblin();
        harness.addToBattlefield(player1, new GloriousAnthem());
        Permanent holder = harness.addToBattlefieldAndReturn(player2, new Plains());
        Permanent original = harness.addToBattlefieldAndReturn(player2, new AnimateDead());
        original.setAttachedTo(holder.getId());
        harness.setGraveyard(player2, List.of(goblin, new GrafRats()));

        cast(player1);
        harness.handleMultipleCardsChosen(player1, List.of(poolCardId("Animate Dead")));
        harness.handleGraveyardCardChosen(player1, 0);

        Permanent animateDead = findPermanent(player1, "Animate Dead");
        assertThat(animateDead.getAttachedTo()).isEqualTo(goblin.getId());
        assertThat(animateDead.isTapped()).isTrue();
        assertThat(activeAuction()).isNotNull();
    }
}
