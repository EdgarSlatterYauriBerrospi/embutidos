import { useEffect, useState } from 'react'
import SaleCard from './SaleCard.jsx'
import { createEmployeeSaleSequence } from '../../utils/saleRules.js'
import { getAllProducts } from '../../services/productService.js'

function indexById(items) {
  return new Map(items.map(item => [String(item.id), item]))
}

export default function SaleList({ sales, user }) {
  const [products, setProducts] = useState(new Map())
  const employeeSequence = user?.role === 'EMPLOYEE'
    ? createEmployeeSaleSequence(sales, user.userId)
    : null
  const needsCatalog = sales.some(sale => sale.lines?.length)

  useEffect(() => {
    let active = true
    if (needsCatalog) {
      getAllProducts().then(items => {
        if (active) setProducts(indexById(items))
      }).catch(() => { /* Product previews are optional. */ })
    }
    return () => { active = false }
  }, [needsCatalog])

  return <ul className="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
    {sales.map(sale => <li key={sale.id}>
      <SaleCard sale={sale} user={user} employeeNumber={employeeSequence?.get(String(sale.id))}
        products={products} />
    </li>)}
  </ul>
}
