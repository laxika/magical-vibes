package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayPutCardFromHandToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * What the choice of a card in a hand ({@link PendingInteraction.HandCardPick}) or of offered cards
 * ({@link PendingInteraction.CardPick}) does. Each record is answered by the engine's card choice continuation for its
 * class.
 */
public sealed interface CardChoiceContext {

    /** The most the mana values of the chosen cards may add up to; {@code null} for no limit. */
    default Integer maxTotalManaValue() {
        return null;
    }

    /**
     * The chosen card in hand perpetually changes in every way of {@code changes}. When the choice is declined,
     * {@code ifDeclined} resolves instead, or nothing when it is {@code null}.
     */
    record ChangePerpetually(List<PerpetualCardChange> changes, CardEffect ifDeclined) implements CardChoiceContext {

        public ChangePerpetually {
            changes = List.copyOf(changes);
        }

        public ChangePerpetually(PerpetualCardChange... changes) {
            this(List.of(changes), null);
        }
    }

    /** The chosen card in hand goes outside the game and {@code outsideCard} comes from there into the hand. */
    record ExchangeWithOutsideGameCard(Card outsideCard) implements CardChoiceContext {
    }

    /**
     * {@code guessingPlayerId} guesses whether the chosen card's mana value is greater than {@code threshold}, for
     * {@code sourceCard}'s ability; {@code ifNoSpellCast} resolves when the guess leads to no spell being cast.
     */
    record GuessManaValue(UUID guessingPlayerId, Card sourceCard, int threshold, CardEffect ifNoSpellCast)
            implements CardChoiceContext {
    }

    /**
     * Each player secretly chooses a card in their hand and then all are revealed: those chosen so far, by the player
     * who chose them, and the players still to choose, in order.
     */
    record ChooseSecretlyThenReveal(List<UUID> remainingPlayerIds, Map<UUID, UUID> chosenCardIds, String sourceName)
            implements CardChoiceContext {

        public ChooseSecretlyThenReveal {
            remainingPlayerIds = List.copyOf(remainingPlayerIds);
            chosenCardIds = Collections.unmodifiableMap(new LinkedHashMap<>(chosenCardIds));
        }
    }

    /** {@code playerId}, whom the deciding player controls, plays the card chosen from their hand if able. */
    record ControlledPlayerPlays(UUID playerId) implements CardChoiceContext {
    }

    /** The chosen card in hand pays the cost of a planar ability whose mana is paid. */
    record PlanarAbilityCost(UUID sourceId, int abilityIndex, int xValue, UUID targetId, Zone targetZone)
            implements CardChoiceContext {
    }

    /** The chosen card outside the game leaves it, and the resolving ability makes the token that card describes. */
    record MakeTokenOfOutsideGameToy() implements CardChoiceContext {
    }

    /**
     * The step that asked goes on with the chosen card, one exiled with {@code sourcePermanentId}, as the one it copies.
     */
    record CopyExiledCard(UUID sourcePermanentId) implements CardChoiceContext {
    }

    /** The permanent entering now enters as a copy of the chosen card. */
    record EnterAsCopy() implements CardChoiceContext {
    }

    /**
     * {@code sourcePermanentId} remembers the chosen card, one exiled with it. {@code scope} is the copy effect of the
     * resolving ability's card and the gain the ability came through, which the choice is recorded under.
     */
    record RememberExiledCard(UUID sourcePermanentId, LinkedScope scope) implements CardChoiceContext {
    }

    /**
     * {@code permanentId}, which has just transformed, becomes a copy of the chosen card, a 4/4 legendary Zombie with
     * {@code counters} more +1/+1 counters.
     */
    record BecomeCopyWithCounters(UUID permanentId, int counters) implements CardChoiceContext {
    }

    /** {@code amount} time counters are removed from the chosen card, a suspended one the deciding player owns. */
    record RemoveTimeCounters(int amount) implements CardChoiceContext {
    }

    /**
     * The chosen card of {@code libraryOwnerId}'s library is exiled face down, and the deciding player may cast it for
     * as long as it remains exiled, spending mana of any type.
     */
    record Heist(UUID libraryOwnerId) implements CardChoiceContext {
    }

    /**
     * Of {@code topCards}, the top two of the planar deck, the chosen one goes on its bottom and the other on its top;
     * then the planeswalk goes on.
     */
    record OrderTopPlanarCards(List<Card> topCards) implements CardChoiceContext {

        public OrderTopPlanarCards {
            topCards = List.copyOf(topCards);
        }
    }

    /** The chosen card in hand is revealed, so the land of {@code ability} enters untapped. */
    record RevealAsLandEnters(PendingMayAbility ability) implements CardChoiceContext {
    }

    /** The deciding player draws cards and loses life equal to the mana value of the chosen commander. */
    record DrawAndLoseLifeByManaValue() implements CardChoiceContext {
    }

    /**
     * The chosen spellbook cards go into the deciding player's hand as {@code mode} says. {@code conjure} marks them as
     * conjured rather than drafted, so "whenever you conjure" abilities trigger.
     */
    record PutSpellbookCardsIntoHand(DraftFromSpellbookEffect.DraftMode mode, boolean conjure)
            implements CardChoiceContext {

        public PutSpellbookCardsIntoHand {
            if (conjure && mode == DraftFromSpellbookEffect.DraftMode.PERPETUALLY_BECOMES_ENCHANTMENT) {
                throw new IllegalArgumentException("Conjured spellbook cards are not changed perpetually");
            }
        }
    }

    /**
     * The chosen card of {@code sourceName}'s spellbook goes where {@code draft} says; {@code draftsLeft} more drafts
     * follow this one before the resolution goes on.
     */
    record DraftSpellbookCard(DraftCardFromSpellbookEffect draft, GameText sourceName, int draftsLeft)
            implements CardChoiceContext {
    }

    /**
     * The chosen spellbook card is exiled with {@code sourcePermanentId}. {@code asEnters} says which entry the answer
     * continues when the draft is the source's "as this enters" choice (CR 614.12), or that it is a resolving ability's.
     */
    record ExileSpellbookCard(UUID sourcePermanentId, boolean faceDown, AsEnters asEnters)
            implements CardChoiceContext {

        /** Which entry an as-enters draft belongs to, or {@link #NONE} for a resolving ability's draft. */
        public enum AsEnters { NONE, LAND, PERMANENT }

        public ExileSpellbookCard {
            Objects.requireNonNull(asEnters, "asEnters");
        }
    }

    /**
     * The chosen exiled cards are cast without paying their mana costs, in the order chosen, a land the effect lets its
     * caster play being played instead. {@code maxTotalManaValue} is the most the spells cast may add up to and
     * {@code maxSpellManaValue} the most each of them may have; {@code null} for no limit.
     */
    record CastWithoutPaying(Integer maxTotalManaValue, Integer maxSpellManaValue) implements CardChoiceContext {

        /** What is asked when the effect has nothing more to say about the spells. */
        public static final GameText PROMPT = GameText.plain(
                "You may cast spells from among the exiled cards without paying their mana costs.");

        /** No limit on the spells' mana values. */
        public CastWithoutPaying() {
            this(null, null);
        }
    }

    /**
     * Of the copies {@code copyIds} in exile, the chosen ones are cast without paying their mana costs, in the order
     * chosen, and the others cease to exist. {@code maxTotalManaValue} is as in {@link CastWithoutPaying}.
     */
    record CastCopiesWithoutPaying(List<UUID> copyIds, Integer maxTotalManaValue) implements CardChoiceContext {

        public CastCopiesWithoutPaying {
            copyIds = List.copyOf(copyIds);
        }
    }

    /** The chosen exiled card is cast without paying its mana cost, staying where it is if it can't be. */
    record CastOneWithoutPaying() implements CardChoiceContext {
    }

    /** The chosen exiled card is cast for its mana cost. */
    record CastForManaCost() implements CardChoiceContext {
    }

    /** The deciding player may play the chosen exiled card for {@code duration}. */
    record MayPlayExiledCard(Duration duration, boolean withoutPayingManaCost, AnyManaSpending manaSpending)
            implements CardChoiceContext {
    }

    /** The chosen exiled card is put onto the battlefield under the deciding player's control. */
    record PutOntoBattlefield() implements CardChoiceContext {
    }

    /**
     * The chosen card is set aside, and {@code casterId} may cast up to {@code maxCastCount} spells from among the
     * other exiled cards of {@code cardIds} without paying their mana costs.
     */
    record SetAsideThenCastOthers(UUID casterId, List<UUID> cardIds, int maxCastCount) implements CardChoiceContext {

        public SetAsideThenCastOthers {
            cardIds = List.copyOf(cardIds);
        }
    }

    /**
     * The step that asked goes on with the chosen cards, as the handler of {@code effect} does. {@code effect} is what
     * the resolving spell or ability instructs, with whatever the step has already determined filled in.
     */
    record ForEffect(CardEffect effect) implements CardChoiceContext {
    }

    /**
     * The chosen cards pay {@code cost} for the activation {@link GameData#pendingActivation} holds: cards in the
     * deciding player's hand, in a graveyard or in exile, spells on the stack, or permanents, each named by its card.
     * A choice that doesn't pay the cost is refused, and nothing is paid until the activation is made again with one
     * that does (CR 601.2h via 602.2b).
     */
    record ActivationCost(CostEffect cost) implements CardChoiceContext {
    }

    /** The chosen hand cards are revealed, and the permanent {@code entry} puts enters amplified by them (CR 702.38a). */
    record AmplifyReveal(BattlefieldEntryRequest entry) implements CardChoiceContext {
    }

    /**
     * The chosen ones of {@code cards}, revealed cards {@code ownerId} searched for that are in no zone meanwhile, are
     * put into {@code ownerId}'s hand and the others are shuffled into their library.
     */
    record HandRestIntoLibrary(UUID ownerId, List<Card> cards) implements CardChoiceContext {

        public HandRestIntoLibrary {
            cards = List.copyOf(cards);
        }
    }

    /**
     * Of {@code lands}, revealed cards the deciding player searched for that are in no zone meanwhile, the chosen ones
     * are put onto the battlefield tapped: first one under the control of {@code opponentId}, unless that is
     * {@code null}, then up to two under the deciding player's. The rest go to their hand and they shuffle.
     *
     * @param opponentLand the land chosen for the opponent, {@code null} while that one is being chosen
     */
    record DistributeFoundLands(UUID opponentId, Card opponentLand, List<Card> lands) implements CardChoiceContext {

        public DistributeFoundLands {
            lands = List.copyOf(lands);
        }
    }

    /** The chosen cards form the first pile of the exiled cards being separated, and the others the second. */
    record SeparateIntoPiles() implements CardChoiceContext {
    }

    /** The chosen cards of the deciding player's hand go on their library where {@code placement} says. */
    record PutOnLibrary(HandToLibraryPlacement placement) implements CardChoiceContext {
    }

    /**
     * Players in turn may each put cards from their hands onto the battlefield, as {@code effect} says: together once
     * every player has chosen, or each as it is chosen when {@code effect} repeats or starts with its controller.
     *
     * @param remainingPlayerIds players still to be asked after the deciding player, in order
     * @param chosenCardIds      cards chosen so far that wait to be put together
     * @param cardName           name of the source card, for the log
     * @param cardPutThisRound   whether a card was put during the current round of a repeating effect
     * @param startingPlayerId   the player each round starts with, or {@code null} for the active player
     */
    record EachPlayerMayPut(List<UUID> remainingPlayerIds, List<UUID> chosenCardIds,
                            EachPlayerMayPutCardFromHandToBattlefieldEffect effect, String cardName,
                            boolean cardPutThisRound, UUID startingPlayerId) implements CardChoiceContext {

        public EachPlayerMayPut {
            remainingPlayerIds = List.copyOf(remainingPlayerIds);
            chosenCardIds = List.copyOf(chosenCardIds);
        }

        /** Whether each card is put onto the battlefield as it is chosen. */
        public boolean putsAtOnce() {
            return effect.repeatUntilNoOne() || startingPlayerId != null;
        }
    }

    /**
     * {@code chooserId} puts the chosen card of {@code pool}, exiled cards players take turns to choose from, onto the
     * battlefield tapped under their control; the next player in {@code playerOrder} chooses after them.
     */
    record AuctionPick(UUID chooserId, List<Card> pool, List<UUID> playerOrder) implements CardChoiceContext {

        public AuctionPick {
            pool = List.copyOf(pool);
            playerOrder = List.copyOf(playerOrder);
        }
    }

    /**
     * The chosen creature card is exiled and becomes the back face of {@code enteringPermanentId}, which
     * {@code controllerId} controls and which then goes on entering with the other values.
     */
    record ExileAsBackFace(UUID enteringPermanentId, UUID controllerId, Card card, UUID targetId,
                           boolean wasCastFromHand, int etbMode, int xValue, boolean kicked, List<UUID> targetIds)
            implements CardChoiceContext {

        public ExileAsBackFace {
            targetIds = List.copyOf(targetIds);
        }
    }

    /**
     * The chosen cards of {@code ownerId}'s hand, graveyard and library are exiled together and added to the resolving
     * step's exile.
     *
     * @param cardNames         the names that were searched for, for the log; {@code null} when the choice is no search
     *                          for names
     * @param sourcePermanentId the permanent the cards are exiled with, or {@code null}
     * @param followUp          what resolves next, or {@code null}
     * @param alwaysFoundIds    offered cards that are exiled whether chosen or not (CR 701.23b)
     * @param searchedZones     what is searched: the searcher is shown every card there and no other (CR 701.23a)
     * @param shufflesLibrary   whether {@code ownerId} shuffles afterwards, which doesn't depend on what was searched
     */
    record ExileFoundCards(UUID ownerId, String cardNames, UUID sourcePermanentId, CardEffect followUp,
                           List<UUID> alwaysFoundIds, SearchedZones searchedZones, boolean shufflesLibrary)
            implements CardChoiceContext {

        public ExileFoundCards {
            alwaysFoundIds = List.copyOf(alwaysFoundIds);
        }

        /**
         * What a search looks at (CR 701.23a).
         *
         * @param zones           the zones searched, among the hand, the graveyard and the library
         * @param libraryTopCards how many cards from the top of a searched library are searched: fewer than all
         *                        when "that player searches the top four cards of that library instead"
         */
        public record SearchedZones(Set<Zone> zones, int libraryTopCards) {

            /** Nothing is shown but the cards that can be chosen. */
            public static final SearchedZones NONE = new SearchedZones(Set.of(), 0);

            public SearchedZones {
                zones = Set.copyOf(zones);
            }
        }
    }
}
