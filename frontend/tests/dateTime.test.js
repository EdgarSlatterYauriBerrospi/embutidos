import test from 'node:test'
import assert from 'node:assert/strict'
import { formatLocalDate, formatLocalDateTime, formatRelativeTime } from '../src/utils/dateTime.js'
import { buildDashboardData } from '../src/utils/dashboardData.js'
import { defaultReportDates } from '../src/utils/reportDefinitions.js'
import { buildReportSummary } from '../src/utils/reportSummary.js'
import { daysUntilExpiration, localDatePlusDays } from '../src/utils/expirationRules.js'
import { batchStatus } from '../src/utils/stockRules.js'

const before = '2027-01-01T04:59:59.999999Z'
const midnight = '2027-01-01T05:00:00Z'
const now = new Date(midnight)

test('Lima timestamps use an explicit AM/PM clock and honor offsets once', () => {
  assert.equal(formatLocalDateTime(before), '31/12/2026 11:59 PM')
  assert.equal(formatLocalDateTime(midnight), '01/01/2027 12:00 AM')
  assert.equal(formatLocalDateTime('2027-01-01T00:00:00-05:00'), formatLocalDateTime(midnight))
  assert.equal(formatLocalDateTime('2027-01-01T17:00:00'), '01/01/2027 12:00 PM')
  assert.equal(formatRelativeTime('2027-01-01T04:55:00Z', now), 'Hace 5 minutos')
})

test('entry and expiration days are calendar values regardless of browser zone', () => {
  assert.equal(formatLocalDate('2028-02-29'), '29/02/2028')
  assert.equal(formatLocalDate('2027-02-29'), 'Fecha no disponible')
  assert.equal(daysUntilExpiration('2027-01-01', new Date(before)), 1)
  assert.equal(localDatePlusDays(1, new Date(before)), '2027-01-01')
  assert.equal(batchStatus({ active: true, quantity: 2, expirationDate: '2026-12-31' }, now).label, 'Vencido')
})

test('today, rolling week and monthly totals use the same Lima boundary', () => {
  const data = buildDashboardData({ sales: [{ saleDate: before, total: 3 }, { saleDate: midnight, total: 6 }] }, null, now)
  assert.equal(data.summary.todaySales, 6)
  assert.equal(data.summary.monthSales, 6)
  assert.deepEqual(data.dailySales.slice(-2).map(day => day.total), [3, 6])
  assert.equal(data.dailySales.at(-1).day, '01/01/2027')
})

test('report ranges include the entire Lima business day and preserve expiration dates', () => {
  assert.deepEqual(defaultReportDates(new Date(before)), { fromDate: '2026-12-01', toDate: '2026-12-31' })
  const filters = defaultReportDates(now)
  for (const [report, field] of [['sales', 'saleDate'], ['purchases', 'purchaseDate'], ['stock-movements', 'movementDate']]) {
    const records = [before, midnight, '2027-01-02T04:59:59Z', '2027-01-02T05:00:00Z']
      .map(value => ({ [field]: value, total: 1, quantity: 1 }))
    assert.deepEqual(buildReportSummary(report, records, filters, now).map(item => item.value), [2, 2])
  }
  const batches = [{ expirationDate: '2027-01-01', active: true, quantity: 1 }]
  assert.equal(buildReportSummary('expirations', batches, filters, now)[0].value, 1)
})
