import test from 'node:test'
import assert from 'node:assert/strict'
import { notificationDestination, notificationGroups, notificationTitle } from '../src/utils/notificationFormatters.js'

test('history follows Lima midnight across a year boundary', () => {
  const rows = ['2027-01-01T05:00:00Z', '2027-01-01T04:59:59Z', '2026-12-30T06:00:00Z']
    .map(createdAt => ({ createdAt }))
  assert.deepEqual(notificationGroups(rows, new Date('2027-01-01T05:10:00Z')), [
    ['Hoy', [rows[0]]], ['Ayer', [rows[1]]], ['Anteriores', [rows[2]]],
  ])
})

test('sale amounts are formatted in soles without inventing missing amounts', () => {
  assert.match(notificationTitle({ type: 'SALE_REGISTERED', amount: 32 }), /^Venta registrada · S\/\s32.00$/)
  assert.equal(notificationTitle({ type: 'SALE_CANCELLED' }), 'Venta anulada')
})

test('destinations allow only matching event routes and preserve batch anchors', () => {
  for (const [type, targetPath] of [
    ['SALE_REGISTERED', '/sales/12'], ['SALE_CANCELLED', '/sales/12'],
    ['LOW_STOCK', '/stock/7'], ['EXPIRED_BATCH', '/stock/7#batch-2'],
    ['EXPIRING_BATCH', '/stock/7#batch-2'],
  ]) assert.equal(notificationDestination({ type, targetPath }, 'EMPLOYEE'), targetPath)
  for (const [type, targetPath] of [
    ['PURCHASE_REGISTERED', '/purchases/9'], ['EMPLOYEE_REGISTERED', '/users/8/edit'],
  ]) {
    assert.equal(notificationDestination({ type, targetPath }, 'ADMIN'), targetPath)
    assert.equal(notificationDestination({ type, targetPath }, 'EMPLOYEE'), '/notifications')
  }
  for (const targetPath of ['//other.example', '/users/2/edit', null]) {
    assert.equal(notificationDestination({ type: 'LOW_STOCK', targetPath }, 'ADMIN'), '/notifications')
  }
})
