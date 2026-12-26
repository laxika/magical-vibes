package com.github.laxika.magicalvibes.networking.message;

import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.CastInProgressView;
import com.github.laxika.magicalvibes.networking.model.InteractionShape;
import com.github.laxika.magicalvibes.networking.model.MessageType;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * The single server-to-client prompt for every pending interaction. The {@link InteractionShape}
 * tells the client which input UI to show and which {@link InteractionAnswerRequest} payload to
 * answer with; the remaining fields carry the shape's data and presentation extras (unused
 * fields are null). Built via the per-shape static factories. {@code cast} names the cast a prompt asks a question of
 * ({@link #withCast}), sent only to its caster, or is null for a prompt that asks none.
 */
public record InteractionPromptMessage(
        MessageType type,
        InteractionShape shape,
        String prompt,
        List<Integer> cardIndices,
        List<CardView> cards,
        List<UUID> cardIds,
        List<UUID> permanentIds,
        List<UUID> playerIds,
        List<String> options,
        Integer maxCount,
        Boolean declinable,
        Boolean canPay,
        String manaCost,
        String cardName,
        Boolean allGraveyards,
        Boolean searchable,
        List<String> disabledOptions,
        Integer minCount,
        Boolean manaPayment,
        List<Integer> scrycastCardIndices,
        CastInProgressView cast) {

    private static InteractionPromptMessage of(InteractionShape shape, String prompt,
                                               List<Integer> cardIndices, List<CardView> cards,
                                               List<UUID> cardIds, List<UUID> permanentIds,
                                               List<UUID> playerIds, List<String> options,
                                               Integer maxCount, Boolean declinable, Boolean canPay,
                                               String manaCost, String cardName,
                                               Boolean allGraveyards, Boolean searchable) {
        return new InteractionPromptMessage(MessageType.INTERACTION_PROMPT, shape, prompt,
                cardIndices, cards, cardIds, permanentIds, playerIds, options, maxCount,
                declinable, canPay, manaCost, cardName, allGraveyards, searchable, null, null, null,
                null, null);
    }

    private static InteractionPromptMessage of(InteractionShape shape, String prompt,
                                               List<Integer> cardIndices, List<CardView> cards,
                                               List<UUID> cardIds, List<UUID> permanentIds,
                                               List<UUID> playerIds, List<String> options,
                                               Integer maxCount, Boolean declinable, Boolean canPay,
                                               String manaCost, String cardName,
                                               Boolean allGraveyards, Boolean searchable,
                                               Integer minCount, Boolean manaPayment) {
        return of(shape, prompt, cardIndices, cards, cardIds, permanentIds, playerIds, options,
                maxCount, declinable, canPay, manaCost, cardName, allGraveyards, searchable,
                minCount, manaPayment, null);
    }

    private static InteractionPromptMessage of(InteractionShape shape, String prompt,
                                               List<Integer> cardIndices, List<CardView> cards,
                                               List<UUID> cardIds, List<UUID> permanentIds,
                                               List<UUID> playerIds, List<String> options,
                                               Integer maxCount, Boolean declinable, Boolean canPay,
                                               String manaCost, String cardName,
                                               Boolean allGraveyards, Boolean searchable,
                                               Integer minCount, Boolean manaPayment,
                                               List<Integer> scrycastCardIndices) {
        return new InteractionPromptMessage(MessageType.INTERACTION_PROMPT, shape, prompt,
                cardIndices, cards, cardIds, permanentIds, playerIds, options, maxCount,
                declinable, canPay, manaCost, cardName, allGraveyards, searchable, null,
                minCount, manaPayment, scrycastCardIndices, null);
    }

    /** Pick one card from the player's own hand by index. */
    public static InteractionPromptMessage cardIndexPick(List<Integer> cardIndices, String prompt,
                                                         boolean declinable) {
        return of(InteractionShape.CARD_INDEX_PICK, prompt, cardIndices, null, null, null, null,
                null, null, declinable, null, null, null, null, null);
    }

    /** Pick one of the presented cards (a revealed hand) by index into {@code cards}. */
    public static InteractionPromptMessage cardIndexPick(List<CardView> cards,
                                                         List<Integer> validIndices, String prompt,
                                                         boolean declinable) {
        return of(InteractionShape.CARD_INDEX_PICK, prompt, validIndices, cards, null, null, null,
                null, null, declinable, null, null, null, null, null);
    }

    public static InteractionPromptMessage graveyardIndexPick(List<Integer> cardIndices,
                                                              String prompt, boolean allGraveyards) {
        return of(InteractionShape.GRAVEYARD_INDEX_PICK, prompt, cardIndices, null, null, null,
                null, null, null, null, null, null, null, allGraveyards, null);
    }

    /**
     * Pick one card out of a cross-graveyard pool. {@code cardIndices} index into {@code pool},
     * which is sent so the client shows exactly the cards the indices address.
     */
    public static InteractionPromptMessage graveyardPoolIndexPick(List<Integer> cardIndices,
                                                                  List<CardView> pool,
                                                                  String prompt) {
        return of(InteractionShape.GRAVEYARD_INDEX_PICK, prompt, cardIndices, pool, null, null,
                null, null, null, null, null, null, null, true, null);
    }

    /**
     * Pick one of the first {@code selectable} of {@code cards}, by index. The others are cards the player looks at but
     * can't choose; {@code cardIndices} names the selectable ones only when there are such others.
     */
    public static InteractionPromptMessage libraryIndexPick(List<CardView> cards, int selectable, String prompt,
                                                            boolean canFailToFind) {
        return of(InteractionShape.LIBRARY_INDEX_PICK, prompt,
                selectable == cards.size() ? null : IntStream.range(0, selectable).boxed().toList(), cards, null, null, null,
                null, null, canFailToFind, null, null, null, null, null);
    }

    /**
     * A pick of one permanent, player or card. {@code cards} are the views of the choices among
     * {@code permanentIds} that are cards in a graveyard or in exile, which the board doesn't show; left out when
     * there are none.
     */
    public static InteractionPromptMessage permanentPick(List<UUID> permanentIds, List<CardView> cards,
                                                         List<UUID> playerIds, String prompt) {
        return of(InteractionShape.PERMANENT_PICK, prompt, null, cards.isEmpty() ? null : cards, null, permanentIds,
                playerIds, null, null, null, null, null, null, null, null);
    }

    public static InteractionPromptMessage multiCardPick(List<UUID> cardIds, List<CardView> cards,
                                                         int maxCount, String prompt) {
        return of(InteractionShape.MULTI_CARD_PICK, prompt, null, cards, cardIds, null, null,
                null, maxCount, null, null, null, null, null, null);
    }

    public static InteractionPromptMessage multiCardPick(List<UUID> cardIds, List<CardView> cards,
                                                         int minCount, int maxCount, String prompt) {
        return of(InteractionShape.MULTI_CARD_PICK, prompt, null, cards, cardIds, null, null,
                null, maxCount, null, null, null, null, null, null, minCount, null);
    }

    /** This card pick with the bounds its answer is checked against; a minimum of none is left out. */
    public InteractionPromptMessage withPickBounds(int min, int max) {
        return new InteractionPromptMessage(type, shape, prompt, cardIndices, cards, cardIds, permanentIds, playerIds,
                options, max, declinable, canPay, manaCost, cardName, allGraveyards, searchable, disabledOptions,
                min == 0 && minCount == null ? null : Integer.valueOf(min), manaPayment, scrycastCardIndices, cast);
    }

    /** This prompt offering the card ids {@code ids} in place of its {@link #cardIds()}. */
    public InteractionPromptMessage withCardIds(List<UUID> ids) {
        return new InteractionPromptMessage(type, shape, prompt, cardIndices, cards, ids, permanentIds, playerIds,
                options, maxCount, declinable, canPay, manaCost, cardName, allGraveyards, searchable, disabledOptions,
                minCount, manaPayment, scrycastCardIndices, cast);
    }

    /** This prompt naming {@code inProgress} as the cast it asks a question of. */
    public InteractionPromptMessage withCast(CastInProgressView inProgress) {
        return new InteractionPromptMessage(type, shape, prompt, cardIndices, cards, cardIds, permanentIds, playerIds,
                options, maxCount, declinable, canPay, manaCost, cardName, allGraveyards, searchable, disabledOptions,
                minCount, manaPayment, scrycastCardIndices, inProgress);
    }

    public static InteractionPromptMessage multiPermanentPick(List<UUID> permanentIds, int maxCount,
                                                              String prompt) {
        return multiPermanentPick(permanentIds, null, maxCount, prompt);
    }

    public static InteractionPromptMessage multiPermanentPick(List<UUID> permanentIds,
                                                              List<UUID> playerIds, int maxCount,
                                                              String prompt) {
        return of(InteractionShape.MULTI_PERMANENT_PICK, prompt, null, null, null, permanentIds,
                playerIds, null, maxCount, null, null, null, null, null, null);
    }

    public static InteractionPromptMessage multiPermanentPick(List<UUID> permanentIds,
                                                              List<UUID> playerIds,
                                                              List<UUID> cardIds,
                                                              List<CardView> cards,
                                                              int maxCount, String prompt) {
        return of(InteractionShape.MULTI_PERMANENT_PICK, prompt, null, cards, cardIds,
                permanentIds, playerIds, null, maxCount, null, null, null, null, null, null);
    }

    public static InteractionPromptMessage listPick(List<String> options, String prompt,
                                                    boolean searchable) {
        return listPick(options, prompt, searchable, null);
    }

    /**
     * @param disabledOptions options to grey out. Presentation only: the client blocks the click,
     *                        but the engine still accepts any of {@code options} as an answer.
     */
    public static InteractionPromptMessage listPick(List<String> options, String prompt,
                                                    boolean searchable, List<String> disabledOptions) {
        return new InteractionPromptMessage(MessageType.INTERACTION_PROMPT, InteractionShape.LIST_PICK,
                prompt, null, null, null, null, null, options, null, null, null, null, null, null,
                searchable, disabledOptions == null || disabledOptions.isEmpty() ? null : List.copyOf(disabledOptions),
                null, null, null, null);
    }

    /** This list pick with options that pay mana ("Pay {2}"), for which mana abilities may be activated (CR 605.3a). */
    public InteractionPromptMessage payingMana() {
        return new InteractionPromptMessage(type, shape, prompt, cardIndices, cards, cardIds, permanentIds, playerIds,
                options, maxCount, declinable, canPay, manaCost, cardName, allGraveyards, searchable, disabledOptions,
                minCount, true, scrycastCardIndices, cast);
    }

    public static InteractionPromptMessage acceptDecline(String prompt, boolean canPay,
                                                         String manaCost) {
        return of(InteractionShape.ACCEPT_DECLINE, prompt, null, null, null, null, null, null,
                null, null, canPay, manaCost, null, null, null);
    }

    public static InteractionPromptMessage numberPick(String prompt, int maxValue, String cardName) {
        return numberPick(prompt, 0, maxValue, cardName, false);
    }

    public static InteractionPromptMessage numberPick(String prompt, int minValue, int maxValue,
                                                      String cardName, boolean manaPayment) {
        return of(InteractionShape.NUMBER_PICK, prompt, null, null, null, null, null, null,
                maxValue, null, null, null, cardName, null, null, minValue, manaPayment);
    }

    public static InteractionPromptMessage scryOrder(List<CardView> cards, String prompt) {
        return scryOrder(cards, prompt, false);
    }

    /**
     * Scry / surveil order prompt. {@code toGraveyard} (carried in the {@code allGraveyards}
     * field) tells the client the reject pile is the graveyard (surveil) rather than the bottom
     * of the library (scry), so it can label the second pile accordingly.
     */
    public static InteractionPromptMessage scryOrder(List<CardView> cards, String prompt,
                                                     boolean toGraveyard) {
        return scryOrder(cards, prompt, toGraveyard, null);
    }

    /** Scry order prompt with the indices of cards that may be cast via Scrycast. */
    public static InteractionPromptMessage scryOrder(List<CardView> cards, String prompt,
                                                     boolean toGraveyard,
                                                     List<Integer> scrycastCardIndices) {
        return of(InteractionShape.SCRY_ORDER, prompt, null, cards, null, null, null, null,
                null, null, null, null, null, toGraveyard ? Boolean.TRUE : null, null,
                null, null, scrycastCardIndices);
    }

    public static InteractionPromptMessage cardOrder(List<CardView> cards, String prompt) {
        return of(InteractionShape.CARD_ORDER, prompt, null, cards, null, null, null, null,
                null, null, null, null, null, null, null);
    }

    /**
     * Put each presented card into one of the destinations named in {@code destinations} (the {@code options} field),
     * one card to each, as many destinations as cards.
     */
    public static InteractionPromptMessage cardDistribution(List<CardView> cards, List<String> destinations,
                                                            String prompt) {
        return of(InteractionShape.CARD_DISTRIBUTION, prompt, null, cards, null, null, null, destinations,
                null, null, null, null, null, null, null);
    }
}
