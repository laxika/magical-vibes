import {
  addCostObjects, announceCost, CostAction, CostKey, CostKeyGroup, nameCostObjects, partFor, partsOf, paymentOf, PaysCosts,
  permissionParts, sameCost, spreadCostObjects, Takes
} from './cost-payments';
import type { CostPartView } from './websocket.service';

describe('nameCostObjects', () => {
  it('adds a payment of the cost naming the objects', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'IMPOSED_SACRIFICE', 'permanentIds', ['goblin']);

    expect(message.costPayments).toEqual([{ costId: 'IMPOSED_SACRIFICE', permanentIds: ['goblin'] }]);
  });

  it('keeps every cost in a payment of its own', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, { group: 'ADDITIONAL', part: 0 }, 'graveyardCardIndices', [0, 3]);
    nameCostObjects(message, 'SPLICE', 'handCardIndices', [2]);
    nameCostObjects(message, 'CONSPIRE', 'permanentIds', ['bear']);

    expect(message.costPayments).toEqual([
      { costId: { group: 'ADDITIONAL', part: 0 }, graveyardCardIndices: [0, 3] },
      { costId: 'SPLICE', handCardIndices: [2] },
      { costId: 'CONSPIRE', permanentIds: ['bear'] },
    ]);
  });

  it('puts the objects of one cost of different kinds into one payment', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'SPLICE', 'permanentIds', ['elf']);
    nameCostObjects(message, 'SPLICE', 'handCardIndices', [1]);

    expect(message.costPayments).toEqual([{ costId: 'SPLICE', permanentIds: ['elf'], handCardIndices: [1] }]);
  });

  it('replaces what the slot named before', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'SPLICE', 'handCardIndices', [1, 2]);
    nameCostObjects(message, 'SPLICE', 'handCardIndices', [5]);

    expect(paymentOf(message, 'SPLICE')).toEqual({ costId: 'SPLICE', handCardIndices: [5] });
  });

  it('keeps a cost named with no object', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'SPLICE', 'handCardIndices', []);

    expect(message.costPayments).toEqual([{ costId: 'SPLICE', handCardIndices: [] }]);
  });

  it('spreads objects collected at once over the parts taking their kind, each its count, any number the rest', () => {
    const part = (index: number, count: number, permanents: Takes, handCards: Takes = 'NONE'): CostPartView =>
      ({ key: { group: 'ALTERNATIVE', part: index }, label: '', action: 'SACRIFICE', count, permanents, handCards,
        graveyardCards: 'NONE' });
    const message: PaysCosts = {};

    spreadCostObjects(message, [part(0, 1, 'ONE'), part(1, 0, 'NONE', 'ONE'), part(2, 2, 'ANY'), part(3, 0, 'ANY')],
      'permanentIds', ['a', 'b', 'c', 'd', 'e']);

    expect(message.costPayments).toEqual([
      { costId: { group: 'ALTERNATIVE', part: 0 }, permanentIds: ['a'] },
      { costId: { group: 'ALTERNATIVE', part: 2 }, permanentIds: ['b', 'c'] },
      { costId: { group: 'ALTERNATIVE', part: 3 }, permanentIds: ['d', 'e'] }]);
  });

  it('names nothing for null and adds no payments', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'IMPOSED_SACRIFICE', 'permanentIds', null);
    nameCostObjects(message, 'SPLICE', 'handCardIndices', undefined);

    expect('costPayments' in message).toBe(false);
  });

  it('clears a slot named null and drops a payment and a list left empty', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, 'SPLICE', 'permanentIds', ['elf']);
    nameCostObjects(message, 'SPLICE', 'handCardIndices', [0]);

    nameCostObjects(message, 'SPLICE', 'permanentIds', null);
    expect(message.costPayments).toEqual([{ costId: 'SPLICE', handCardIndices: [0] }]);

    nameCostObjects(message, 'SPLICE', 'handCardIndices', null);
    expect('costPayments' in message).toBe(false);
  });

  it('does not share the list it was given', () => {
    const message: PaysCosts = {};
    const indices = [1];

    nameCostObjects(message, 'SPLICE', 'handCardIndices', indices);
    indices.push(2);

    expect(paymentOf(message, 'SPLICE')?.handCardIndices).toEqual([1]);
  });
});

describe('addCostObjects', () => {
  it('adds the objects after those the slot names', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, 'SPLICE', 'handCardIndices', [1]);

    addCostObjects(message, 'SPLICE', 'handCardIndices', [3, 4]);

    expect(message.costPayments).toEqual([{ costId: 'SPLICE', handCardIndices: [1, 3, 4] }]);
  });

  it('adds a payment when the cost names none yet', () => {
    const message: PaysCosts = {};

    addCostObjects(message, { group: 'ADDITIONAL', part: 1 }, 'graveyardCardIndices', [2]);

    expect(message.costPayments).toEqual([{ costId: { group: 'ADDITIONAL', part: 1 }, graveyardCardIndices: [2] }]);
  });
});

describe('announceCost', () => {
  const lifeSide: CostKey = { group: 'ADDITIONAL', part: 0, alternative: 1 };

  it('adds a payment of the key naming nothing', () => {
    const message: PaysCosts = {};

    announceCost(message, lifeSide);

    expect(message.costPayments).toEqual([{ costId: lifeSide }]);
  });

  it('keeps the objects a payment of the key names already', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, lifeSide, 'permanentIds', ['bears']);

    announceCost(message, { group: 'ADDITIONAL', part: 0, alternative: 1 });

    expect(message.costPayments).toEqual([{ costId: lifeSide, permanentIds: ['bears'] }]);
  });
});

describe('paymentOf', () => {
  it('finds no payment for a cost the message does not name', () => {
    expect(paymentOf({ costPayments: [{ costId: 'CONSPIRE', permanentIds: ['x'] }] }, 'CASUALTY')).toBeUndefined();
    expect(paymentOf({}, 'CASUALTY')).toBeUndefined();
  });
});

describe('keyed cost payments', () => {
  const kicker: CostKey = { group: 'KICKER', part: 0, alternative: -1 };
  const discardSide: CostKey = { group: 'ADDITIONAL', part: 0, alternative: 1 };

  it('names objects under the key it is given, beside payments named by id', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, 'IMPOSED_SACRIFICE', 'permanentIds', ['goblin']);
    nameCostObjects(message, kicker, 'permanentIds', ['land']);

    expect(message.costPayments).toEqual([
      { costId: 'IMPOSED_SACRIFICE', permanentIds: ['goblin'] },
      { costId: kicker, permanentIds: ['land'] },
    ]);
  });

  it('finds a payment by an equal key, not only the same object', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, kicker, 'permanentIds', ['land']);

    addCostObjects(message, { group: 'KICKER', part: 0, alternative: -1 }, 'handCardIndices', [2]);

    expect(paymentOf(message, { group: 'KICKER', part: 0 }))
      .toEqual({ costId: kicker, permanentIds: ['land'], handCardIndices: [2] });
    expect(message.costPayments?.length).toBe(1);
  });

  it('keeps the payments of different parts and sides apart', () => {
    const message: PaysCosts = {};

    nameCostObjects(message, discardSide, 'handCardIndices', [1]);
    nameCostObjects(message, { group: 'ADDITIONAL', part: 0, alternative: 0 }, 'permanentIds', ['bear']);
    nameCostObjects(message, { group: 'ADDITIONAL', part: 1 }, 'permanentIds', ['elf']);

    expect(message.costPayments?.length).toBe(3);
    expect(paymentOf(message, discardSide)).toEqual({ costId: discardSide, handCardIndices: [1] });
  });

  it('drops a keyed payment cleared of its objects', () => {
    const message: PaysCosts = {};
    nameCostObjects(message, kicker, 'permanentIds', ['land']);

    nameCostObjects(message, { group: 'KICKER', part: 0 }, 'permanentIds', null);

    expect('costPayments' in message).toBe(false);
  });
});

describe('sameCost', () => {
  it('matches ids by name and keys by group, part and side, a missing side being -1', () => {
    expect(sameCost('SPLICE', 'SPLICE')).toBe(true);
    expect(sameCost('SPLICE', 'CONSPIRE')).toBe(false);
    expect(sameCost({ group: 'SPLICE', part: 1 }, { group: 'SPLICE', part: 1, alternative: -1 })).toBe(true);
    expect(sameCost({ group: 'SPLICE', part: 1 }, { group: 'SPLICE', part: 2 })).toBe(false);
    expect(sameCost({ group: 'SPLICE', part: 1 }, { group: 'CONSPIRE', part: 1 })).toBe(false);
    expect(sameCost({ group: 'ADDITIONAL', part: 0, alternative: 0 }, { group: 'ADDITIONAL', part: 0 })).toBe(false);
    expect(sameCost('IMPOSED_SACRIFICE', { group: 'KICKER', part: 0 })).toBe(false);
  });
});

describe('permission parts', () => {
  const part = (index: number, action: CostAction, group: CostKeyGroup = 'PERMISSION'): CostPartView =>
    ({ key: { group, part: index, alternative: -1 }, label: action, action, count: 1, permanents: 'ONE',
      handCards: 'NONE', graveyardCards: 'NONE' });

  it('keeps only the parts under a PERMISSION key', () => {
    const parts = [part(0, 'SACRIFICE'), part(1, 'REMOVE_COUNTERS'), part(0, 'SACRIFICE', 'KICKER')];

    expect(permissionParts(parts)).toEqual(parts.slice(0, 2));
    expect(permissionParts(undefined)).toEqual([]);
  });

  it('keeps only the parts of one group', () => {
    const kicker = part(0, 'SACRIFICE', 'KICKER');
    const buyback = part(0, 'DISCARD', 'BUYBACK');
    const parts = [part(0, 'SACRIFICE'), kicker, buyback, part(0, 'DISCARD', 'REPEATED')];

    expect(partsOf(parts, 'KICKER')).toEqual([kicker]);
    expect(partsOf(parts, 'BUYBACK')).toEqual([buyback]);
    expect(partsOf(null, 'REPEATED')).toEqual([]);
  });

  it('finds the one part that does an action, and none when no part or several parts do it', () => {
    const counters = part(1, 'REMOVE_COUNTERS');
    const parts = [part(0, 'SACRIFICE'), counters, part(2, 'SACRIFICE')];

    expect(partFor(parts, 'REMOVE_COUNTERS')).toBe(counters);
    expect(partFor(parts, 'DISCARD')).toBeUndefined();
    expect(partFor(parts, 'SACRIFICE')).toBeUndefined();
  });
});
