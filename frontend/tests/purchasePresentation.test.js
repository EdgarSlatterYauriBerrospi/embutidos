import test from 'node:test'
import assert from 'node:assert/strict'
import { purchasePreview, purchaseTotal, validatePurchase, toPurchaseRequest } from '../src/utils/purchaseRules.js'
import { registeredByLabel } from '../src/utils/saleFormatters.js'
import { buildDashboardData } from '../src/utils/dashboardData.js'

const box = { productId: 3, presentation: 'BOX', quantity: '3', unitsPerPackage: '8',
  unitCost: '40', entryDate: '2026-10-01', expirationDate: '2026-10-31' }
const request = { supplierId: 1, userId: 2, lines: [box] }

test('preview and payload retain the quoted price and variable presentation', () => {
  assert.deepEqual(purchasePreview(box), { units: 24, unitCost: 5 })
  for (const unitsPerPackage of [6, 8, 12, 17]) {
    assert.equal(purchasePreview({ ...box, unitsPerPackage }).units, 3 * unitsPerPackage)
  }
  const pack = { ...box, presentation: 'PACKAGE', productId: 4, unitsPerPackage: 6, unitCost: '0.29' }
  const lines = [box, pack, { ...box, presentation: 'UNIT', quantity: '1', unitCost: '0.10' }]
  assert.equal(purchaseTotal(lines), 120.97)
  assert.equal(validatePurchase({ ...request, lines }), '')
  assert.deepEqual(toPurchaseRequest(request).lines[0], { ...box, unitsPerPackage: 8, quantity: 3 })
  assert.equal(purchasePreview(lines[2]).units, 1)
})

test('invalid counts, dates and costs block submission', () => {
  for (const change of [{ quantity: '0' }, { quantity: '1.5' }, { unitsPerPackage: '' },
    { unitsPerPackage: '1.1' }, { unitsPerPackage: '2147483647' }, { unitCost: '-1' },
    { unitCost: '0' }, { unitCost: '0.001' }, { expirationDate: '2026-09-30' }]) {
    assert.ok(validatePurchase({ ...request, lines: [{ ...box, ...change }] }))
  }
})

test('historical sales use the associated name across views', () => {
  const admin = { userId: 1, role: 'ADMIN', name: 'Ana' }
  const sale = { id: 4, userId: 2, registeredByName: 'José Díaz', saleDate: '2026-12-01T17:00:00Z' }
  assert.equal(buildDashboardData({ sales: [sale] }, admin).recentSales[0].registeredBy, 'José Díaz')
  assert.equal(registeredByLabel(sale, admin), 'José Díaz')
  assert.equal(registeredByLabel({ userId: 1 }, admin), 'Ana')
  assert.equal(registeredByLabel({ userId: 2 }, admin), 'Usuario no disponible')
})
