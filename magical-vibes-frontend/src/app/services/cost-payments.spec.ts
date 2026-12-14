import { addCostObjects, nameCostObjects, paymentOf, PaysCosts } from './cost-payments';

describe('nameCostObjects', () => {
  it('adds a payment of the cost naming the objects', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'SACRIFICE', 'permanentIds', ['goblin']);

    expect(message.costPayments).toEqual([{ costId: 'SACRIFICE', permanentIds: ['goblin'] }]);
  });

  it('keeps every cost in a payment of its own', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'GRAVEYARD_EXILE', 'graveyardCardIndices', [0, 3]);
    nameCostObjects(message, 'DISCARD', 'handCardIndices', [2]);
    nameCostObjects(message, 'ADDITIONAL_COST_SACRIFICE', 'permanentIds', ['bear']);

    expect(message.costPayments).toEqual([
      { costId: 'GRAVEYARD_EXILE', graveyardCardIndices: [0, 3] },
      { costId: 'DISCARD', handCardIndices: [2] },
      { costId: 'ADDITIONAL_COST_SACRIFICE', permanentIds: ['bear'] },
    ]);
  });

  it('puts the objects of one cost of different kinds into one payment', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'KICKER', 'permanentIds', ['land']);
    nameCostObjects(message, 'KICKER', 'handCardIndices', [1]);
    nameCostObjects(message, 'KICKER', 'graveyardCardIndices', [4]);

    expect(message.costPayments).toEqual(
      [{ costId: 'KICKER', permanentIds: ['land'], handCardIndices: [1], graveyardCardIndices: [4] }]);
  });

  it('replaces what the slot named before', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'DISCARDS', 'handCardIndices', [1, 2]);
    nameCostObjects(message, 'DISCARDS', 'handCardIndices', [5]);

    expect(paymentOf(message, 'DISCARDS')).toEqual({ costId: 'DISCARDS', handCardIndices: [5] });
  });

  it('keeps a cost named with no object, as a plot or warp cast names its alternative cost', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'ALTERNATIVE_COST', 'permanentIds', []);

    expect(message.costPayments).toEqual([{ costId: 'ALTERNATIVE_COST', permanentIds: [] }]);
  });

  it('names nothing for null and adds no payments', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'SACRIFICE', 'permanentIds', null);
    nameCostObjects(message, 'DISCARD', 'handCardIndices', undefined);

    expect('costPayments' in message).toBe(false);
  });

  it('clears a slot named null and drops a payment and a list left empty', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, 'BEHOLD', 'permanentIds', ['elf']);
    nameCostObjects(message, 'BEHOLD', 'handCardIndices', [0]);

    nameCostObjects(message, 'BEHOLD', 'permanentIds', null);
    expect(message.costPayments).toEqual([{ costId: 'BEHOLD', handCardIndices: [0] }]);

    nameCostObjects(message, 'BEHOLD', 'handCardIndices', null);
    expect('costPayments' in message).toBe(false);
  });

  it('does not share the list it was given', () => {
    const message: PaysCosts = {};
    const indices = [1];

    nameCostObjects(message, 'DISCARDS', 'handCardIndices', indices);
    indices.push(2);

    expect(paymentOf(message, 'DISCARDS')?.handCardIndices).toEqual([1]);
  });
});

describe('addCostObjects', () => {
  it('adds the objects after those the slot names', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, 'DISCARDS', 'handCardIndices', [1]);

    addCostObjects(message, 'DISCARDS', 'handCardIndices', [3, 4]);

    expect(message.costPayments).toEqual([{ costId: 'DISCARDS', handCardIndices: [1, 3, 4] }]);
  });

  it('adds a payment when the cost names none yet', () => {
    const message: PaysCosts = {};

    addCostObjects(message, 'GRAVEYARD_EXILE', 'graveyardCardIndices', [2]);

    expect(message.costPayments).toEqual([{ costId: 'GRAVEYARD_EXILE', graveyardCardIndices: [2] }]);
  });
});

describe('paymentOf', () => {
  it('finds no payment for a cost the message does not name', () => {
    expect(paymentOf({ costPayments: [{ costId: 'TAP', permanentIds: ['x'] }] }, 'SACRIFICE')).toBeUndefined();
    expect(paymentOf({}, 'SACRIFICE')).toBeUndefined();
  });
});
